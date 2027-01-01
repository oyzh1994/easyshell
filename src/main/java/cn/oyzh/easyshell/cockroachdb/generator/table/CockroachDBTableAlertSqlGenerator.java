package cn.oyzh.easyshell.cockroachdb.generator.table;

import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBHelper;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTable;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBTrigger;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBColumnUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;
import java.util.Locale;

/**
 * CockroachDB表结构修改SQL生成器，根据表变更参数生成对应的 ALTER TABLE 等语句
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    public CockroachDBTableAlertSqlGenerator( ) {
        super(DBDialect.COCKROACHDB);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        CockroachDBTable table = (CockroachDBTable) param.getTable();
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        // 修改字段
        if (param.columnChanged()) {
            this.columnHandle(param);
        }
        // 主键变更，应在修改字段后
        if (param.primaryKeyChanged()) {
            this.primaryKeyHandle(param);
        }
        // 修改索引
        if (param.hasIndex()) {
            this.indexHandle(param);
        }
        // 修改外键
        if (param.hasForeignKey()) {
            this.foreignKeyHandle(param);
        }
        // 修改检查
        if (param.hasCheck()) {
            this.checkHandle(param);
        }
        // 修改触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
        // 修改表空间（仅变更时生成，未变更的加载值不产生 DDL）
        if (table.isTableSpaceChanged()) {
            StringBuilder builder = new StringBuilder();
            builder.append("ALTER TABLE ")
                    .append(fullName)
                    .append(" SET TABLESPACE ")
                    .append(DBUtil.wrap(table.getTableSpace(), this.getDialect())).append(";");
            this.sqlList.add(builder.toString());
        }
        // 修改表注释（仅变更时生成，未变更的加载值不产生 DDL）
        if (table.isCommentChanged()) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(fullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(table.getComment(), this.getDialect())).append(";");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 触发器处理
     *
     * @param param 表修改参数
     */
    protected void triggerHandle(DBTableAlertParam<?> param) {
        DBTriggers<? extends DBTrigger> triggers = param.getTriggers();
        String schema = param.getSchema();
        String tableFullName = DBUtil.wrap(schema, param.tableName(), this.getDialect());
        // 删除、变更的语句先执行，否则可能异常
        for (DBTrigger trigger : triggers) {
            if (ShellTriggerHelper.isDropRequired(trigger)) {
                String triggerName = StringUtil.isBlank(trigger.originalName()) ? trigger.getName() : trigger.originalName();
                if (StringUtil.isNotBlank(triggerName)) {
                    String functionFullName = DBUtil.wrap(schema, param.tableName() + "_" + triggerName + "_fn", this.getDialect());
                    // 回读的外部触发器可能使用自定义函数名：按真实函数名条件清理，避免旧函数残留，
                    // 同时不误删多个触发器共用的函数
                    String customFunctionName = null;
                    if (trigger instanceof CockroachDBTrigger cockroachdb
                            && StringUtil.isNotBlank(cockroachdb.getFunctionDefinition())) {
                        customFunctionName = ShellCockroachDBHelper.parseFunctionName(cockroachdb.getFunctionDefinition());
                    }
                    // 先删除触发器，再删除触发器函数
                    StringBuilder builder = new StringBuilder();
                    builder.append("DROP TRIGGER ")
                            .append(DBUtil.wrap(triggerName, this.getDialect()))
                            .append(" ON ")
                            .append(tableFullName)
                            .append(";");
                    this.sqlList.add(builder.toString());
                    if (StringUtil.isNotBlank(customFunctionName)) {
                        this.sqlList.add(ShellCockroachDBHelper.dropFunctionIfUnusedSql(customFunctionName));
                    } else {
                        builder = new StringBuilder();
                        builder.append("DROP FUNCTION IF EXISTS ")
                                .append(functionFullName)
                                .append("();");
                        this.sqlList.add(builder.toString());
                    }
                }
            }
            if (ShellTriggerHelper.isCreateRequired(trigger)) {
                // CockroachDB触发器必须有名称和触发器函数体
                if (StringUtil.isBlank(trigger.getName()) || StringUtil.isBlank(trigger.getDefinition())) {
                    continue;
                }
                String functionName = param.tableName() + "_" + trigger.getName() + "_fn";
                String functionFullName = DBUtil.wrap(schema, functionName, this.getDialect());
                String body = ShellCockroachDBHelper.normalizeTriggerBody(trigger.getDefinition(), trigger.getPolicy());
                if (body == null) {
                    continue;
                }
                // CockroachDB触发器函数
                StringBuilder builder = new StringBuilder();
                builder.append("CREATE OR REPLACE FUNCTION ")
                        .append(functionFullName)
                        .append("() RETURNS trigger LANGUAGE plpgsql AS $$\n")
                        .append(body)
                        .append("\n$$;");
                this.sqlList.add(builder.toString());
                // CockroachDB触发器
                String[] policy = this.parseTriggerPolicy(trigger.getPolicy());
                builder = new StringBuilder();
                builder.append("CREATE TRIGGER ")
                        .append(DBUtil.wrap(trigger.getName(), this.getDialect()))
                        .append(" ")
                        .append(policy[0])
                        .append(" ")
                        .append(policy[1])
                        .append(" ON ")
                        .append(tableFullName)
                        .append(" FOR EACH ROW EXECUTE FUNCTION ")
                        .append(functionFullName)
                        .append("();");
                this.sqlList.add(builder.toString());
            }
        }
        for (DBTrigger trigger : triggers) {
            if (ShellTriggerHelper.shouldApplyEnabledSql(trigger)) {
                String sql = ShellTriggerHelper.enabledSql(this.getDialect(), schema, param.tableName(),
                        trigger.getName(), ShellTriggerHelper.isEnabled(trigger));
                if (StringUtil.isNotBlank(sql)) {
                    this.sqlList.add(sql);
                }
            }
        }
    }

    /**
     * 字段处理
     *
     * @param param 表修改参数
     */
    protected void columnHandle(DBTableAlertParam<?> param) {
        StringBuilder builder;
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());

        // 字段重命名，CockroachDB每列一条语句
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && column.isNameChanged()) {
                builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" RENAME COLUMN ")
                        .append(DBUtil.wrap(column.originalName(), this.getDialect()))
                        .append(" TO ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 删除字段，CockroachDB不支持在一条语句中混合其他列操作。
        // 同批次改名后立即删除时库中仍是原名，按 originalName 删除。
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isDeleted(column)) {
                String dropName = StringUtil.blankToDefault(column.originalName(), column.getName());
                builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" DROP COLUMN ")
                        .append(DBUtil.wrap(dropName, this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增字段，CockroachDB每列一条语句
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isCreated(column)) {
                builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" ADD COLUMN ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()));
                this.appendColumnType(builder, column, true);
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 修改字段
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column)) {
                CockroachDBColumn pgColumn = (CockroachDBColumn) column;
                // 普通列与生成列互转、生成列存储方式变更都无法原地完成，只能删除后按新定义重建
                if (pgColumn.requiresGeneratedColumnRebuild()) {
                    String columnName = DBUtil.wrap(column.getName(), this.getDialect());
                    // 删列和加列拆成独立语句，避免单条 ALTER 同时含删列与加列
                    this.sqlList.add("ALTER TABLE " + fullName + " DROP COLUMN " + columnName + ";");
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ADD COLUMN ")
                            .append(columnName);
                    this.appendColumnType(builder, column, true);
                    builder.append(";");
                    this.sqlList.add(builder.toString());
                    continue;
                }
                // 生成列表达式变更：SET EXPRESSION 原位修改，可保留索引与注释（CockroachDB 17 起支持）
                if (column.isGenerated() && column.isGeneratedExpressionChanged()) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" SET EXPRESSION AS (")
                            .append(column.getGeneratedExpression())
                            .append(");");
                    this.sqlList.add(builder.toString());
                }
                String targetSerialType = ((CockroachDBColumn) column).getSerialType();
                boolean isSerial = targetSerialType != null;
                boolean isIdentity = column.isAutoIncrement() && !isSerial;
                boolean autoIncrementChanged = column.isAutoIncrementChanged() || column.isAutoIncrementTypeChanged();
                // 删除原有IDENTITY
                if (param.isExistAutoIncrement() && ((CockroachDBColumn) column).wasAutoIncrement() && !((CockroachDBColumn) column).wasSerialAutoIncrement()
                        && autoIncrementChanged) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" DROP IDENTITY IF EXISTS;");
                    this.sqlList.add(builder.toString());
                }
                // SERIAL只是伪类型，ALTER COLUMN TYPE必须使用其物理整型
                String originalSerialType = ((CockroachDBColumn) column).getSerialTypeOriginal();
                String originalPhysicalType = ShellCockroachDBColumnUtil.serialBaseType(
                        originalSerialType == null ? column.getTypeOriginal() : originalSerialType);
                String targetPhysicalType = ShellCockroachDBColumnUtil.serialBaseType(
                        isSerial ? targetSerialType : column.getType());
                boolean physicalTypeChanged = !StringUtil.equalsIgnoreCase(originalPhysicalType, targetPhysicalType);
                boolean typeChanged = physicalTypeChanged
                        || column.isSizeChanged()
                        || column.isDigitsChanged();
                if (typeChanged) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" TYPE");
                    this.appendColumnTypeOnly(builder, column, false, targetPhysicalType);
                    builder.append(";");
                    this.sqlList.add(builder.toString());
                }
                // 切换自增模式时清理旧的序列默认值（生成列没有默认值）。
                // IDENTITY列不能执行DROP DEFAULT（CockroachDB报"is an identity column"），其默认值
                // 由上面的DROP IDENTITY一并移除；自增模式未变化时也不清理，
                // 否则仅修改注释也会生成DROP DEFAULT导致保存失败。
                boolean wasIdentity = ((CockroachDBColumn) column).wasAutoIncrement()
                        && !((CockroachDBColumn) column).wasSerialAutoIncrement();
                boolean wasSerial = ((CockroachDBColumn) column).wasSerialAutoIncrement();
                boolean serialUnchanged = wasSerial && isSerial;
                boolean defaultHandle = !column.isGenerated() && (column.isDefaultValueChanged()
                        || (autoIncrementChanged && !serialUnchanged
                        && (wasIdentity || wasSerial || isIdentity || isSerial)));
                if (defaultHandle) {
                    Object defaultValue = isSerial ? null : column.getDefaultValueFix();
                    String action = null;
                    if (!isIdentity && !isSerial && defaultValue != null) {
                        action = " SET DEFAULT " + defaultValue;
                    } else if (!wasIdentity) {
                        action = " DROP DEFAULT";
                    }
                    if (action != null) {
                        builder = new StringBuilder();
                        builder.append("ALTER TABLE ")
                                .append(fullName)
                                .append(" ALTER COLUMN ")
                                .append(DBUtil.wrap(column.getName(), this.getDialect()))
                                .append(action).append(";");
                        this.sqlList.add(builder.toString());
                    }
                }
                // 修改非空约束：仅在可空属性真正变化时生成语句
                if (column.isNullableChanged()) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()));
                    if (column.isNullable()) {
                        builder.append(" DROP NOT NULL;");
                    } else {
                        builder.append(" SET NOT NULL;");
                    }
                    this.sqlList.add(builder.toString());
                }
                // 新增IDENTITY
                if (isIdentity && autoIncrementChanged) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" ADD ").append(this.identityClause(column)).append(";");
                    this.sqlList.add(builder.toString());
                }
                // 新增或切换SERIAL
                if (isSerial && (autoIncrementChanged || physicalTypeChanged)) {
                    this.serialHandle(param.getSchema(), param.tableName(), column, targetPhysicalType);
                }
            }
        }

        // 注释（重建的生成列会丢掉原注释，需一并重建）
        for (DBColumn column : param.getColumns()) {
            boolean rebuilt = column instanceof CockroachDBColumn pg && pg.requiresGeneratedColumnRebuild();
            if (DBObjectList.isChanged(column) || DBObjectList.isCreated(column)) {
                if (column.hasComment() && (column.isCommentChanged() || DBObjectList.isCreated(column) || rebuilt)) {
                    StringBuilder commentBuilder = new StringBuilder();
                    commentBuilder.append("COMMENT ON COLUMN ")
                            .append(DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect()))
                            .append(".")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" IS ")
                            .append(DBUtil.wrapData(column.getComment(), this.getDialect()))
                            .append(";");
                    this.sqlList.add(commentBuilder.toString());
                }
            }
        }
    }

    /**
     * 主键处理
     *
     * @param param 表修改参数
     */
    protected void primaryKeyHandle(DBTableAlertParam<?> param) {
        int len;
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());

        // 删除主键，使用原主键名称
        if (param.isExistPrimaryKey()) {
            for (String primaryKey : param.getPrimaryKeys()) {
                if (StringUtil.isBlank(primaryKey)) {
                    continue;
                }
                builder = new StringBuilder();
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" DROP CONSTRAINT ");
                builder.append(DBUtil.wrap(primaryKey, this.getDialect()));
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增主键
        builder = new StringBuilder();
        builder.append("ALTER TABLE ").append(tableFullName).append(" ");
        builder.append(" ADD PRIMARY KEY (");
        len = builder.length();
        for (DBColumn column : param.primaryKeys()) {
            builder.append(DBUtil.wrap(column.getName(), this.getDialect()));
            builder.append(",");
        }
        StringUtil.deleteLast(builder, ",");
        if (len != builder.length()) {
            builder.append(");");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 索引处理
     *
     * @param param 表修改参数
     */
    protected void indexHandle(DBTableAlertParam<?> param) {
        DBIndexs<? extends DBIndex> indexes = param.getIndexes();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());

        // 删除索引
        for (DBIndex index : indexes) {
            // 索引删除用独立DROP INDEX语句，CockroachDB支持模式限定索引名
            if (DBObjectList.isDeleted(index) || DBObjectList.isChanged(index)) {
                String indexName = StringUtil.isBlank(index.originalName()) ? index.getName() : index.originalName();
                if (StringUtil.isNotBlank(indexName)) {
                    StringBuilder builder = new StringBuilder("DROP INDEX ");
                    builder.append(DBUtil.wrap(param.getSchema(), indexName, this.getDialect()))
                            .append(";");
                    this.sqlList.add(builder.toString());
                }
            }
        }

        // 新增、编辑索引
        for (DBIndex index : indexes) {
            // 索引新增用独立CREATE INDEX语句
            if (DBObjectList.isCreated(index) || DBObjectList.isChanged(index)) {
                boolean inverted = StringUtil.equalsIgnoreCase(index.methodName(), "INVERTED");
                StringBuilder builder = new StringBuilder(inverted ? "CREATE INVERTED " : "CREATE ");
                // CockroachDB仅支持 UNIQUE 前缀，FULLTEXT/SPATIAL 等类型忽略
                if (inverted) {
                    // 倒排索引语法为 CREATE INVERTED INDEX ...，不支持 USING 子句
                } else if (index.isUnique()) {
                    builder.append("UNIQUE ");
                }
                builder.append("INDEX ")
                        .append(DBUtil.wrap(index.getName(), this.getDialect()))
                        .append(" ON ").append(tableFullName);
                // CockroachDB 索引方法：默认 BTREE；倒排索引已由 CREATE INVERTED INDEX 表达
                // 真库实测只有默认 BTREE 支持唯一索引，其余方法配 UNIQUE 会被拒绝，互斥时降级为默认 btree。
                if (!inverted && StringUtil.isNotBlank(index.methodName())
                        && ShellIndexHelper.methodAllowed(this.getDialect(), index.methodName(), index.isUnique())) {
                    builder.append(" USING ").append(index.methodName());
                }
                builder.append(" (");
                for (DBIndexColumn column : index.getColumns()) {
                    builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
                    builder.append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")");
                String where = ShellIndexHelper.stripTerminator(index.getWhere());
                if (StringUtil.isNotBlank(where)) {
                    builder.append(" WHERE ").append(where);
                }
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 外键处理
     *
     * @param param 表修改参数
     */
    protected void foreignKeyHandle(DBTableAlertParam<?> param) {
        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());

        // 删除外键
        for (DBForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isDeleted(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                String fkName = foreignKey.originalName();
                // 名称为null是临时数据
                if (StringUtil.isNotBlank(fkName)) {
                    StringUtil.clear(builder);
                    builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                    builder.append(" DROP CONSTRAINT ")
                            .append(DBUtil.wrap(foreignKey.originalName(), this.getDialect()))
                            .append(";");
                    this.sqlList.add(builder.toString());
                }
            }
        }

        // 新增外键
        for (DBForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isCreated(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" ADD CONSTRAINT ")
                        .append(DBUtil.wrap(foreignKey.getName(), this.getDialect()))
                        .append(" FOREIGN KEY (");
                for (String column : foreignKey.getColumns()) {
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")")
                        .append(" REFERENCES ")
                        .append(DBUtil.wrap(foreignKey.getReferencedDatabase(), foreignKey.getReferencedTable(), this.getDialect()))
                        .append(" (");
                for (String column : foreignKey.getReferencedColumns()) {
                    builder.append(DBUtil.wrap(column, this.getDialect())).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")");
                // CockroachDB 支持 ON UPDATE / ON DELETE 策略
                if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())) {
                    builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
                }
                if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())) {
                    builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy());
                }
                // 拼接,
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 检查处理
     *
     * @param param 表修改参数
     */
    protected void checkHandle(DBTableAlertParam<?> param) {
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        DBChecks<? extends DBCheck> checks = param.getChecks();

        // 删除检查
        for (DBCheck check : checks) {
            if (DBObjectList.isDeleted(check) || DBObjectList.isChanged(check)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append("DROP CONSTRAINT ")
                        .append(DBUtil.wrap(check.originalName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增、编辑检查
        for (DBCheck check : checks) {
            if (DBObjectList.isCreated(check) || DBObjectList.isChanged(check)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" ADD CONSTRAINT ")
                        .append(DBUtil.wrap(check.getName(), this.getDialect()))
                        .append(" CHECK (")
                        .append(check.getClause())
                        .append(")");
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 追加列类型定义（类型、长度、默认值、NULL、IDENTITY等）
     *
     * @param builder SQL构建器
     * @param column  列
     * @param created 是否为新增列
     */
    private void appendColumnType(StringBuilder builder, DBColumn column, boolean created) {
        this.appendColumnTypeOnly(builder, column, true, null);
        String serialType = ((CockroachDBColumn) column).getSerialType();
        boolean isSerial = serialType != null;
        boolean isIdentity = column.supportAutoIncrement() && column.isAutoIncrement()
                && !isSerial;
        // 生成列：表达式替代默认值输出
        boolean generated = column.isGenerated() && StringUtil.isNotBlank(column.getGeneratedExpression());
        if (generated) {
            builder.append(" GENERATED ALWAYS AS (").append(column.getGeneratedExpression()).append(") ")
                    .append(StringUtil.blankToDefault(column.getGeneratedStorage(), CockroachDBColumn.STORAGE_STORED));
        } else if (!isIdentity && !isSerial && column.getDefaultValueFix() != null) {
            builder.append(" DEFAULT ").append(column.getDefaultValueFix());
        }
        if (column.isNullable()) {
            builder.append(" NULL");
        } else {
            builder.append(" NOT NULL");
        }
        if (isIdentity && created && !generated) {
            builder.append(" ").append(this.identityClause(column));
        }
    }

    /**
     * 追加列类型与长度定义
     *
     * @param builder SQL构建器
     * @param column           列
     * @param allowSerial      是否允许输出SERIAL伪类型
     * @param physicalType     物理类型覆盖值
     */
    private void appendColumnTypeOnly(StringBuilder builder, DBColumn column,
                                      boolean allowSerial, String physicalType) {
        String serialType = allowSerial ? ((CockroachDBColumn) column).getSerialType() : null;
        String type = allowSerial
                ? (serialType == null ? column.getType() : serialType)
                : (physicalType == null ? ShellCockroachDBColumnUtil.serialBaseType(column.getType()) : physicalType);
        builder.append(" ").append(type);
        if (column.supportSize() && column.getSize() != null) {
            builder.append("(").append(column.getSize());
            if (column.supportDigits() && column.getDigits() != null) {
                builder.append(",").append(column.getDigits());
            }
            builder.append(")");
        } else if (column.supportValue() && column.getValue() != null) {
            builder.append("(").append(column.getValue()).append(")");
        }
    }

    /**
     * 为列建立SERIAL兼容的序列和默认值
     *
     * @param schema       模式名称
     * @param tableName    表名称
     * @param column       字段
     * @param physicalType 物理整型
     */
    private void serialHandle(String schema, String tableName,
                              DBColumn column, String physicalType) {
        this.sqlList.addAll(ShellCockroachDBUtil.buildSerialColumnSql(
                schema, tableName, column.getName(), physicalType));
    }

    /**
     * 获取自增列定义
     *
     * @param column 字段
     * @return 自增列定义
     */
    private String identityClause(DBColumn column) {
        String autoIncrementType = column.getAutoIncrementType();
        if (StringUtil.isNotBlank(autoIncrementType) && StringUtil.containsIgnoreCase(autoIncrementType, "ALWAYS")) {
            return "GENERATED ALWAYS AS IDENTITY";
        }
        return "GENERATED BY DEFAULT AS IDENTITY";
    }

    /**
     * 解析触发器策略为触发时机与触发事件
     *
     * @param policy 触发器策略
     * @return 索引0为触发时机，索引1为触发事件
     */
    private String[] parseTriggerPolicy(String policy) {
        String timing = "BEFORE";
        String events = StringUtil.isBlank(policy) ? "INSERT" : policy.trim();
        String upper = events.toUpperCase(Locale.ROOT);
        if (upper.startsWith("INSTEAD OF ")) {
            timing = "INSTEAD OF";
            events = events.substring("INSTEAD OF ".length()).trim();
        } else if (upper.startsWith("BEFORE ")) {
            timing = "BEFORE";
            events = events.substring("BEFORE ".length()).trim();
        } else if (upper.startsWith("AFTER ")) {
            timing = "AFTER";
            events = events.substring("AFTER ".length()).trim();
        }
        if (StringUtil.isBlank(events)) {
            events = "INSERT";
        }
        return new String[]{timing, events};
    }
}
