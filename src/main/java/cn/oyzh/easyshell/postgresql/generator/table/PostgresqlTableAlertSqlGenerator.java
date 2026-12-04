package cn.oyzh.easyshell.postgresql.generator.table;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBTriggers;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlHelper;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.postgresql.table.PostgresqlTable;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.util.postgresql.ShellPostgresqlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * PostgreSQL表结构修改SQL生成器，根据表变更参数生成对应的 ALTER TABLE 等语句
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class PostgresqlTableAlertSqlGenerator extends DBSqlGenerator {

    /**
     * 执行SQL生成，依次处理主键、字段、索引、外键、检查、触发器、表空间和表注释的变更
     *
     * @param param 表修改参数
     */
    private void _generate(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        PostgresqlTable table = (PostgresqlTable) param.getTable();
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.POSTGRESQL);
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
        // 修改表空间
        if (table.hasTableSpace()) {
            StringBuilder builder = new StringBuilder();
            builder.append("ALTER TABLE ")
                    .append(fullName)
                    .append(" SET TABLESPACE ")
                    .append(DBUtil.wrap(table.getTableSpace(), DBDialect.POSTGRESQL)).append(";");
            this.sqlList.add(builder.toString());
        }
        // 修改表注释
        if (table.hasComment()) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(fullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(table.getComment(), DBDialect.POSTGRESQL)).append(";");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 触发器处理
     *
     * @param param 表修改参数
     */
    protected void triggerHandle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        DBTriggers<? extends DBTrigger> triggers = param.getTriggers();
        String schema = param.getSchema();
        String tableFullName = DBUtil.wrap(schema, param.tableName(), DBDialect.POSTGRESQL);
        // 删除、变更的语句先执行，否则可能异常
        for (DBTrigger trigger : triggers) {
            if (DBObjectList.isDeleted(trigger) || DBObjectList.isChanged(trigger)) {
                String triggerName = StringUtil.isBlank(trigger.originalName()) ? trigger.getName() : trigger.originalName();
                if (StringUtil.isNotBlank(triggerName)) {
                    String functionFullName = DBUtil.wrap(schema, param.tableName() + "_" + triggerName + "_fn", DBDialect.POSTGRESQL);
                    // 先删除触发器，再删除触发器函数
                    StringBuilder builder = new StringBuilder();
                    builder.append("DROP TRIGGER ")
                            .append(DBUtil.wrap(triggerName, DBDialect.POSTGRESQL))
                            .append(" ON ")
                            .append(tableFullName)
                            .append(";");
                    this.sqlList.add(builder.toString());
                    builder = new StringBuilder();
                    builder.append("DROP FUNCTION IF EXISTS ")
                            .append(functionFullName)
                            .append("();");
                    this.sqlList.add(builder.toString());
                }
            }
            if (DBObjectList.isChanged(trigger) || DBObjectList.isCreated(trigger)) {
                // PostgreSQL触发器必须有名称和触发器函数体
                if (StringUtil.isBlank(trigger.getName()) || StringUtil.isBlank(trigger.getDefinition())) {
                    continue;
                }
                String functionName = param.tableName() + "_" + trigger.getName() + "_fn";
                String functionFullName = DBUtil.wrap(schema, functionName, DBDialect.POSTGRESQL);
                String body = ShellPostgresqlHelper.normalizeTriggerBody(trigger.getDefinition(), trigger.getPolicy());
                if (body == null) {
                    continue;
                }
                // PostgreSQL触发器函数
                StringBuilder builder = new StringBuilder();
                builder.append("CREATE OR REPLACE FUNCTION ")
                        .append(functionFullName)
                        .append("() RETURNS trigger LANGUAGE plpgsql AS $$\n")
                        .append(body)
                        .append("\n$$;");
                this.sqlList.add(builder.toString());
                // PostgreSQL触发器
                String[] policy = this.parseTriggerPolicy(trigger.getPolicy());
                builder = new StringBuilder();
                builder.append("CREATE TRIGGER ")
                        .append(DBUtil.wrap(trigger.getName(), DBDialect.POSTGRESQL))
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
    }

    /**
     * 字段处理
     *
     * @param param 表修改参数
     */
    protected void columnHandle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        StringBuilder builder;
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.POSTGRESQL);

        // 字段重命名，PostgreSQL每列一条语句
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && column.isNameChanged()) {
                builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" RENAME COLUMN ")
                        .append(DBUtil.wrap(column.originalName(), DBDialect.POSTGRESQL))
                        .append(" TO ")
                        .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 删除字段，PostgreSQL不支持在一条语句中混合其他列操作
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isDeleted(column)) {
                builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" DROP COLUMN ")
                        .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增字段，PostgreSQL每列一条语句
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isCreated(column)) {
                builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" ADD COLUMN ")
                        .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL));
                this.appendColumnType(builder, column, true);
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 修改字段
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column)) {
                String targetSerialType = ((PostgresqlColumn) column).getSerialType();
                boolean isSerial = targetSerialType != null;
                boolean isIdentity = column.isAutoIncrement() && !isSerial;
                boolean autoIncrementChanged = column.isAutoIncrementChanged() || column.isAutoIncrementTypeChanged();
                // 删除原有IDENTITY
                if (param.isExistAutoIncrement() && ((PostgresqlColumn) column).wasAutoIncrement() && !((PostgresqlColumn) column).wasSerialAutoIncrement()
                        && autoIncrementChanged) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL))
                            .append(" DROP IDENTITY IF EXISTS;");
                    this.sqlList.add(builder.toString());
                }
                // SERIAL只是伪类型，ALTER COLUMN TYPE必须使用其物理整型
                String originalSerialType = ((PostgresqlColumn) column).getSerialTypeOriginal();
                String originalPhysicalType = ShellPostgresqlColumnUtil.serialBaseType(
                        originalSerialType == null ? column.getTypeOriginal() : originalSerialType);
                String targetPhysicalType = ShellPostgresqlColumnUtil.serialBaseType(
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
                            .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL))
                            .append(" TYPE");
                    this.appendColumnTypeOnly(builder, column, false, targetPhysicalType);
                    builder.append(";");
                    this.sqlList.add(builder.toString());
                }
                // 切换自增模式时清理旧的IDENTITY或序列默认值
                boolean dropDefault = column.isDefaultValueChanged()
                        || (((PostgresqlColumn) column).wasAutoIncrement() && !(isSerial && ((PostgresqlColumn) column).wasSerialAutoIncrement()))
                        || (isIdentity && column.getDefaultValue() != null);
                if (dropDefault) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL));
                    Object defaultValue = isSerial ? null : column.getDefaultValueFix();
                    if (!isIdentity && !isSerial && defaultValue != null) {
                        builder.append(" SET DEFAULT ").append(defaultValue);
                    } else {
                        builder.append(" DROP DEFAULT");
                    }
                    builder.append(";");
                    this.sqlList.add(builder.toString());
                }
                // 修改非空约束：仅在可空属性真正变化时生成语句
                if (column.isNullableChanged()) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL));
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
                            .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL))
                            .append(" ADD ").append(this.identityClause(column)).append(";");
                    this.sqlList.add(builder.toString());
                }
                // 新增或切换SERIAL
                if (isSerial && (autoIncrementChanged || physicalTypeChanged)) {
                    this.serialHandle(param.getSchema(), param.tableName(), column, targetPhysicalType);
                }
            }
        }

        // 注释
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) || DBObjectList.isCreated(column)) {
                if (column.hasComment() && (column.isCommentChanged() || DBObjectList.isCreated(column))) {
                    StringBuilder commentBuilder = new StringBuilder();
                    commentBuilder.append("COMMENT ON COLUMN ")
                            .append(DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.POSTGRESQL))
                            .append(".")
                            .append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL))
                            .append(" IS ")
                            .append(DBUtil.wrapData(column.getComment(), DBDialect.POSTGRESQL))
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
    protected void primaryKeyHandle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        int len;
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.POSTGRESQL);

        // 删除主键，使用原主键名称
        if (param.isExistPrimaryKey()) {
            for (String primaryKey : param.getPrimaryKeys()) {
                if (StringUtil.isBlank(primaryKey)) {
                    continue;
                }
                builder = new StringBuilder();
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" DROP CONSTRAINT ");
                builder.append(DBUtil.wrap(primaryKey, DBDialect.POSTGRESQL));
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
            builder.append(DBUtil.wrap(column.getName(), DBDialect.POSTGRESQL));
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
    protected void indexHandle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        DBIndexs<? extends DBIndex> indexes = param.getIndexes();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.POSTGRESQL);

        // 删除索引
        for (DBIndex index : indexes) {
            // 索引删除用独立DROP INDEX语句，PostgreSQL支持模式限定索引名
            if (DBObjectList.isDeleted(index) || DBObjectList.isChanged(index)) {
                String indexName = StringUtil.isBlank(index.originalName()) ? index.getName() : index.originalName();
                if (StringUtil.isNotBlank(indexName)) {
                    StringBuilder builder = new StringBuilder("DROP INDEX ");
                    builder.append(DBUtil.wrap(param.getSchema(), indexName, DBDialect.POSTGRESQL))
                            .append(";");
                    this.sqlList.add(builder.toString());
                }
            }
        }

        // 新增、编辑索引
        for (DBIndex index : indexes) {
            // 索引新增用独立CREATE INDEX语句
            if (DBObjectList.isCreated(index) || DBObjectList.isChanged(index)) {
                StringBuilder builder = new StringBuilder("CREATE ");
                // PostgreSQL仅支持 UNIQUE 前缀，FULLTEXT/SPATIAL 等类型忽略
                if (index.isUnique()) {
                    builder.append("UNIQUE ");
                }
                builder.append("INDEX ")
                        .append(DBUtil.wrap(index.getName(), DBDialect.POSTGRESQL))
                        .append(" ON ").append(tableFullName);
                // PostgreSQL索引方法（BTREE/HASH/GIN/GIST/BRIN/SPGIST）
                if (StringUtil.isNotBlank(index.methodName())) {
                    builder.append(" USING ").append(index.methodName());
                }
                builder.append(" (");
                for (DBIndexColumn column : index.getColumns()) {
                    builder.append(DBUtil.wrap(column.getColumnName(), DBDialect.POSTGRESQL));
                    builder.append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(");");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 外键处理
     *
     * @param param 表修改参数
     */
    protected void foreignKeyHandle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.POSTGRESQL);

        // 删除外键
        for (DBForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isDeleted(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                String fkName = foreignKey.originalName();
                // 名称为null是临时数据
                if (StringUtil.isNotBlank(fkName)) {
                    StringUtil.clear(builder);
                    builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                    builder.append(" DROP CONSTRAINT ")
                            .append(DBUtil.wrap(foreignKey.originalName(), DBDialect.POSTGRESQL))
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
                        .append(DBUtil.wrap(foreignKey.getName(), DBDialect.POSTGRESQL))
                        .append(" FOREIGN KEY (");
                for (String column : foreignKey.getColumns()) {
                    builder.append(DBUtil.wrap(column, DBDialect.POSTGRESQL)).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")")
                        .append(" REFERENCES ")
                        .append(DBUtil.wrap(foreignKey.getReferencedDatabase(), foreignKey.getReferencedTable(), DBDialect.POSTGRESQL))
                        .append(" (");
                for (String column : foreignKey.getReferencedColumns()) {
                    builder.append(DBUtil.wrap(column, DBDialect.POSTGRESQL)).append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")");
                // PostgreSQL 支持 ON UPDATE / ON DELETE 策略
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
    protected void checkHandle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.POSTGRESQL);
        DBChecks<? extends DBCheck> checks = param.getChecks();

        // 删除检查
        for (DBCheck check : checks) {
            if (DBObjectList.isDeleted(check) || DBObjectList.isChanged(check)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append("DROP CONSTRAINT ")
                        .append(DBUtil.wrap(check.originalName(), DBDialect.POSTGRESQL))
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
                        .append(DBUtil.wrap(check.getName(), DBDialect.POSTGRESQL))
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
        String serialType = ((PostgresqlColumn) column).getSerialType();
        boolean isSerial = serialType != null;
        boolean isIdentity = column.supportAutoIncrement() && column.isAutoIncrement()
                && !isSerial;
        if (!isIdentity && !isSerial && column.getDefaultValueFix() != null) {
            builder.append(" DEFAULT ").append(column.getDefaultValueFix());
        }
        if (column.isNullable()) {
            builder.append(" NULL");
        } else {
            builder.append(" NOT NULL");
        }
        if (isIdentity && created) {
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
        String serialType = allowSerial ? ((PostgresqlColumn) column).getSerialType() : null;
        String type = allowSerial
                ? (serialType == null ? column.getType() : serialType)
                : (physicalType == null ? ShellPostgresqlColumnUtil.serialBaseType(column.getType()) : physicalType);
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
        this.sqlList.addAll(ShellPostgresqlUtil.buildSerialColumnSql(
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
        String upper = events.toUpperCase();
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

    /**
     * 生成表修改SQL列表
     *
     * @param param 表修改参数
     * @return SQL列表
     */
    public List<String> generate(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条表修改SQL
     *
     * @param param 表修改参数
     * @return 单条SQL
     */
    public String generateSingle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成表修改SQL列表
     *
     * @param param 表修改参数
     * @return SQL列表
     */
    public static List<String> generateSql(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        return new PostgresqlTableAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条表修改SQL
     *
     * @param param 表修改参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        return new PostgresqlTableAlertSqlGenerator().generateSingle(param);
    }

}
