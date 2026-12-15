package cn.oyzh.easyshell.sqlserver.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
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
import cn.oyzh.easyshell.sqlserver.ShellSqlServerHelper;
import cn.oyzh.easyshell.sqlserver.object.SqlServerTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;
import java.util.Locale;

/**
 * SqlServer表结构修改SQL生成器，根据表变更参数生成对应的 ALTER TABLE 等语句
 *
 * @author oyzh
 * @since 2026-11-22
 */
public class SqlServerTableAlertSqlGenerator extends DBSqlGenerator {
    public SqlServerTableAlertSqlGenerator( ) {
        super(DBDialect.SQLSERVER);
    }


    /**
     * 执行SQL生成，依次处理主键、字段、索引、外键、检查、触发器、表空间和表注释的变更
     *
     * @param param 表修改参数
     */
    private void _generate(DBTableAlertParam<?> param) {
        SqlServerTable table = (SqlServerTable) param.getTable();
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        // SQL Server 每张表只允许一个聚集索引，且主键默认是 CLUSTERED。
        // 设计页允许把普通索引的“方式”设为 CLUSTERED，若不先把主键降为 NONCLUSTERED，
        // CREATE CLUSTERED INDEX 必然报「Cannot create more than one clustered index」。
        // 只有“新建/变更”的聚集索引才需要强制重建主键：已存在的聚集索引说明主键本来就已是非聚集。
        boolean newClusteredIndex = this.hasNewClusteredIndex(param);
        boolean rebuildPkForClustered = newClusteredIndex && this.hasExistPrimaryKey(param);
        // SQL Server不允许直接修改被主键引用的列，必须先移除主键，改列后再恢复
        boolean updatePrimaryKey = param.primaryKeyChanged()
                || this.primaryKeyColumnNeedsAlter(param)
                || rebuildPkForClustered;
        // 为聚集索引重建主键时，引用该主键的外键（含自引用外键）会阻塞 DROP CONSTRAINT，
        // 必须在删主键前统一删除、建好聚集索引后再按当前设计统一恢复。
        if (rebuildPkForClustered) {
            this.dropAllForeignKeys(param);
        }
        if (updatePrimaryKey) {
            this.dropPrimaryKey(param);
        }
        // 修改字段
        if (param.columnChanged()) {
            this.columnHandle(param);
        }
        // 主键变更，应在修改字段后
        if (updatePrimaryKey) {
            this.addPrimaryKey(param);
        }
        // 修改索引
        if (param.hasIndex()) {
            this.indexHandle(param);
        }
        // 因聚集索引重建主键时，外键已全部删除，这里按当前设计统一恢复（含新建/变更的外键）
        if (rebuildPkForClustered) {
            this.restoreAllForeignKeys(param);
        } else if (param.hasForeignKey()) {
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
        // 仅注释变更时生成，未变更的加载值不产生 DDL
        if (table.isCommentChanged()) {
            this.sqlList.add(this.commentSql(param.getSchema(), param.tableName(), null, table.getComment()));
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
            if (DBObjectList.isDeleted(trigger) || DBObjectList.isChanged(trigger)) {
                String triggerName = StringUtil.isBlank(trigger.originalName()) ? trigger.getName() : trigger.originalName();
                if (StringUtil.isNotBlank(triggerName)) {
                    this.sqlList.add("DROP TRIGGER IF EXISTS "
                            + DBUtil.wrap(schema, triggerName, this.getDialect()) + ";");
                }
            }
            if (DBObjectList.isChanged(trigger) || DBObjectList.isCreated(trigger)) {
                // SqlServer触发器必须有名称和触发器函数体
                if (StringUtil.isBlank(trigger.getName()) || StringUtil.isBlank(trigger.getDefinition())) {
                    continue;
                }
                String body = ShellSqlServerHelper.normalizeTriggerBody(trigger.getDefinition(), trigger.getPolicy());
                if (body == null) {
                    continue;
                }
                StringBuilder builder = new StringBuilder();
                String[] policy = this.parseTriggerPolicy(trigger.getPolicy());
                builder.append("CREATE OR ALTER TRIGGER ")
                        .append(DBUtil.wrap(schema, trigger.getName(), this.getDialect()))
                        .append(" ON ").append(tableFullName)
                        .append(" ").append(policy[0]).append(" ").append(policy[1])
                        .append(" AS\n").append(body);
                this.sqlList.add(builder.toString());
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

        // 字段重命名，SqlServer每列一条语句
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && column.isNameChanged()) {
                builder = new StringBuilder();
                builder.append("EXEC sp_rename ")
                        .append(DBUtil.wrapString(fullName + "." + DBUtil.wrap(
                                column.originalName(), this.getDialect()), this.getDialect()))
                        .append(", ")
                        .append(DBUtil.wrapString(column.getName(), this.getDialect()))
                        .append(", N'COLUMN';");
                this.sqlList.add(builder.toString());
            }
        }

        // 删除字段，SqlServer不支持在一条语句中混合其他列操作。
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

        // 修改字段
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column)) {
                if (((SqlServerColumn) column).requiresGeneratedColumnRebuild()) {
                    String originalColumn = StringUtil.blankToDefault(
                            column.originalName(), column.getName());
                    this.sqlList.add("ALTER TABLE " + fullName + " DROP COLUMN "
                            + DBUtil.wrap(originalColumn, this.getDialect()) + ";");
                    builder = new StringBuilder("ALTER TABLE ")
                            .append(fullName).append(" ADD ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()));
                    this.appendColumnType(builder, column, true);
                    builder.append(";");
                    this.sqlList.add(builder.toString());
                    continue;
                }
                boolean isIdentity = column.isAutoIncrement();
                boolean typeChanged = !StringUtil.equalsIgnoreCase(
                        column.getTypeOriginal(), column.getType())
                        || column.isSizeChanged()
                        || column.isDigitsChanged();
                if (typeChanged) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" ");
                    this.appendColumnTypeOnly(builder, column);
                    builder.append(column.isNullable() ? " NULL" : " NOT NULL");
                    builder.append(";");
                    this.sqlList.add(builder.toString());
                }
                boolean dropDefault = !isIdentity && column.isDefaultValueChanged();
                if (dropDefault) {
                    this.sqlList.add("DECLARE @DF SYSNAME; SELECT @DF = DC.NAME "
                            + "FROM SYS.DEFAULT_CONSTRAINTS DC JOIN SYS.COLUMNS C "
                            + "ON C.OBJECT_ID = DC.PARENT_OBJECT_ID AND C.COLUMN_ID = DC.PARENT_COLUMN_ID "
                            + "WHERE DC.PARENT_OBJECT_ID = OBJECT_ID(N'"
                            + fullName.replace("'", "''") + "') AND C.NAME = N'"
                            + column.getName().replace("'", "''") + "'; "
                            + "IF @DF IS NOT NULL EXEC('ALTER TABLE " + fullName.replace("'", "''")
                            + " DROP CONSTRAINT ' + QUOTENAME(@DF));");
                    Object defaultValue = column.getDefaultValueFix();
                    if (!isIdentity && defaultValue != null) {
                        this.sqlList.add("ALTER TABLE " + fullName + " ADD DEFAULT " + defaultValue
                                + " FOR " + DBUtil.wrap(column.getName(), this.getDialect()) + ";");
                    }
                }
                // 修改非空约束：仅在可空属性真正变化时生成语句
                if (column.isNullableChanged()) {
                    builder = new StringBuilder();
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" ALTER COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" ");
                    this.appendColumnTypeOnly(builder, column);
                    builder.append(column.isNullable() ? " NULL;" : " NOT NULL;");
                    this.sqlList.add(builder.toString());
                }
                // SQL Server不支持在ALTER COLUMN中追加IDENTITY，
                // 因此界面仅允许新列选择IDENTITY。
            }
        }

        // 新增字段放在既有字段修改之后，避免新增计算列依赖的列尚未完成类型变更
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isCreated(column)) {
                builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" ADD ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()));
                this.appendColumnType(builder, column, true);
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 注释
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) || DBObjectList.isCreated(column)) {
                if (column.hasComment() && (column.isCommentChanged() || DBObjectList.isCreated(column))) {
                    this.sqlList.add(this.commentSql(param.getSchema(), param.tableName(),
                            column.getName(), column.getComment()));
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
        this.dropPrimaryKey(param);
        this.addPrimaryKey(param);
    }

    /**
     * 参数中是否存在新建或变更的聚集索引。
     * <p>
     * SQL Server 每张表只能有一个聚集索引，主键默认占用该位置。只有新建/变更的
     * 聚集索引才需要把主键改成 NONCLUSTERED；未变更的聚集索引说明主键本来就不是聚集。
     * 覆盖 {@code CLUSTERED} 及 {@code CLUSTERED COLUMNSTORE}（同为聚集索引）。
     *
     * @param param 表修改参数
     * @return 是否存在新建/变更的聚集索引
     */
    private boolean hasNewClusteredIndex(DBTableAlertParam<?> param) {
        if (!param.hasIndex()) {
            return false;
        }
        for (DBIndex index : param.getIndexes()) {
            if (DBObjectList.isDeleted(index)) {
                continue;
            }
            if (!DBObjectList.isCreated(index) && !DBObjectList.isChanged(index)) {
                continue;
            }
            String method = index.getMethod();
            if (method != null && method.toUpperCase(Locale.ROOT).startsWith("CLUSTERED")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 参数中（含未变更的）是否存在聚集索引。
     *
     * @param param 表修改参数
     * @return 是否存在聚集索引
     */
    private boolean hasClusteredIndex(DBTableAlertParam<?> param) {
        if (!param.hasIndex()) {
            return false;
        }
        for (DBIndex index : param.getIndexes()) {
            if (DBObjectList.isDeleted(index)) {
                continue;
            }
            String method = index.getMethod();
            if (method != null && method.toUpperCase(Locale.ROOT).startsWith("CLUSTERED")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 删除主键约束
     *
     * @param param 表修改参数
     */
    private void dropPrimaryKey(DBTableAlertParam<?> param) {
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        // 删除主键，使用原主键名称
        if (this.hasExistPrimaryKey(param)) {
            for (String primaryKey : param.getPrimaryKeys()) {
                if (StringUtil.isBlank(primaryKey)) {
                    continue;
                }
                this.sqlList.add("ALTER TABLE " + tableFullName + " DROP CONSTRAINT "
                        + DBUtil.wrap(primaryKey, this.getDialect()) + ";");
            }
        }
    }

    /**
     * 新增主键约束
     *
     * @param param 表修改参数
     */
    private void addPrimaryKey(DBTableAlertParam<?> param) {
        int len;
        StringBuilder builder = new StringBuilder();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        String primaryKeyName = this.hasExistPrimaryKey(param)
                ? param.getPrimaryKeys().stream()
                        .filter(StringUtil::isNotBlank)
                        .findFirst()
                        .orElse(null)
                : null;
        // 新增主键
        builder.append("ALTER TABLE ").append(tableFullName).append(" ");
        builder.append(" ADD ");
        if (StringUtil.isNotBlank(primaryKeyName)) {
            builder.append("CONSTRAINT ")
                    .append(DBUtil.wrap(primaryKeyName, this.getDialect()))
                    .append(" ");
        }
        // SQL Server 一张表只允许一个聚集索引：若设计中存在聚集索引，主键必须显式 NONCLUSTERED，
        // 否则主键默认 CLUSTERED，与 CREATE CLUSTERED INDEX 冲突。
        builder.append("PRIMARY KEY");
        if (this.hasClusteredIndex(param)) {
            builder.append(" NONCLUSTERED");
        }
        builder.append(" (");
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
     * 判断是否需要先移除主键才能修改其字段定义
     *
     * @param param 表修改参数
     * @return 是否需要重建主键
     */
    private boolean primaryKeyColumnNeedsAlter(DBTableAlertParam<?> param) {
        if (!this.hasExistPrimaryKey(param)) {
            return false;
        }
        for (DBColumn column : param.primaryKeys()) {
            if (DBObjectList.isChanged(column) && (((SqlServerColumn) column).requiresGeneratedColumnRebuild()
                    || !StringUtil.equalsIgnoreCase(column.getTypeOriginal(), column.getType())
                    || column.isSizeChanged()
                    || column.isDigitsChanged()
                    || column.isNullableChanged())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断表是否已有主键
     * <p>
     * {@code existPrimaryKey} 由界面显式置位，部分调用方只传原主键名列表，
     * 两者任一成立即视为存在主键，避免漏掉「先删主键再改列」的前置步骤。
     *
     * @param param 表修改参数
     * @return 是否已有主键
     */
    private boolean hasExistPrimaryKey(DBTableAlertParam<?> param) {
        return param.isExistPrimaryKey()
                || (CollectionUtil.isNotEmpty(param.getPrimaryKeys()));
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
            // 索引删除用独立DROP INDEX语句，SqlServer支持模式限定索引名
            if (DBObjectList.isDeleted(index) || DBObjectList.isChanged(index)) {
                String indexName = StringUtil.isBlank(index.originalName()) ? index.getName() : index.originalName();
                if (StringUtil.isNotBlank(indexName)) {
                    StringBuilder builder = new StringBuilder("DROP INDEX ");
                    builder.append(DBUtil.wrap(indexName, this.getDialect()))
                            .append(" ON ").append(tableFullName)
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
                if (index.isUnique()) {
                    builder.append("UNIQUE ");
                }
                // 真库实测 SQLServer 列存储索引（COLUMNSTORE 系列）不能唯一。
                // 唯一性与方法互斥时保留唯一约束、降级方法前缀为默认非聚集唯一索引。
                if (StringUtil.isNotBlank(index.getMethod())
                        && ShellIndexHelper.methodAllowed(this.getDialect(), index.getMethod(), index.isUnique())) {
                    builder.append(index.getMethod()).append(" ");
                }
                builder.append("INDEX ")
                        .append(DBUtil.wrap(index.getName(), this.getDialect()))
                        .append(" ON ").append(tableFullName);
                builder.append(" (");
                for (DBIndexColumn column : index.getColumns()) {
                    builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
                    builder.append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(");");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 为重建聚集主键，删除表上全部现有外键。
     * <p>
     * SQL Server 中主键被外键引用时不允许 DROP CONSTRAINT（含自引用外键）。
     * 聚集索引切换需要重建主键，故先按原始外键名全部删除，随后由
     * {@link #restoreAllForeignKeys(DBTableAlertParam)} 按当前设计统一恢复。
     * 恢复失败时由客户端的事务回滚兜底，避免留下无外键的中间状态。
     *
     * @param param 表修改参数
     */
    private void dropAllForeignKeys(DBTableAlertParam<?> param) {
        if (!param.hasForeignKey()) {
            return;
        }
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        for (DBForeignKey foreignKey : param.getForeignKeys()) {
            // 只删除库里已存在的外键：新建外键无原始名，DROP 会失败
            String originalName = foreignKey.originalName();
            if (StringUtil.isBlank(originalName)) {
                continue;
            }
            this.sqlList.add("ALTER TABLE " + tableFullName + " DROP CONSTRAINT "
                    + DBUtil.wrap(originalName, this.getDialect()) + ";");
        }
    }

    /**
     * 重建聚集主键后，按当前设计恢复表上的全部外键。
     * <p>
     * 与 {@link #foreignKeyHandle(DBTableAlertParam)} 的“新增/变更”分支共用同一拼接逻辑，
     * 但不重复删除：被删除的外键不再恢复，其余（未变更、变更、新建）一律 ADD CONSTRAINT。
     *
     * @param param 表修改参数
     */
    private void restoreAllForeignKeys(DBTableAlertParam<?> param) {
        if (!param.hasForeignKey()) {
            return;
        }
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        for (DBForeignKey foreignKey : param.getForeignKeys()) {
            if (DBObjectList.isDeleted(foreignKey)) {
                continue;
            }
            this.sqlList.add(this.foreignKeyAddSql(param, foreignKey, tableFullName));
        }
    }

    /**
     * 拼接外键新增语句（ADD CONSTRAINT），供常规外键处理与聚集主键重建恢复共用。
     *
     * @param param         表修改参数
     * @param foreignKey    外键
     * @param tableFullName 限定的表名
     * @return 外键新增语句
     */
    private String foreignKeyAddSql(DBTableAlertParam<?> param, DBForeignKey foreignKey, String tableFullName) {
        StringBuilder builder = new StringBuilder();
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
        if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())) {
            builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
        }
        if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())) {
            builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy());
        }
        builder.append(";");
        return builder.toString();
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
        // 旧实现：内联拼接 ADD CONSTRAINT（见 foreignKeyAddSql）。已提取为公共方法，
        // 供聚集主键重建后的 restoreAllForeignKeys 复用，避免两处 SQL 漂移。
        for (DBForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isCreated(foreignKey) || DBObjectList.isChanged(foreignKey)) {
                this.sqlList.add(this.foreignKeyAddSql(param, foreignKey, tableFullName));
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
        if (column.isGenerated()) {
            builder.append(" AS (")
                    .append(column.getGeneratedExpression())
                    .append(")");
            if (StringUtil.equalsIgnoreCase(column.getGeneratedStorage(), "PERSISTED")) {
                builder.append(" PERSISTED");
            }
            return;
        }
        this.appendColumnTypeOnly(builder, column);
        boolean isIdentity = column.supportAutoIncrement() && column.isAutoIncrement();
        if (!isIdentity && column.getDefaultValueFix() != null) {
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
     */
    private void appendColumnTypeOnly(StringBuilder builder, DBColumn column) {
        builder.append(" ").append(column.getType());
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
     * 获取自增列定义
     *
     * @param column 字段
     * @return 自增列定义
     */
    private String identityClause(DBColumn column) {
        return "IDENTITY(1,1)";
    }

    /**
     * 获取commentSQL
     *
     * @param schema 参数
     * @param tableName 表名称
     * @param columnName 列名称
     * @param comment 参数
     * @return 结果字符串
     */
    private String commentSql(String schema, String tableName, String columnName, Object comment) {
        String sql = "IF EXISTS (SELECT 1 FROM SYS.EXTENDED_PROPERTIES WHERE NAME=N'MS_Description' "
                + "AND MAJOR_ID=OBJECT_ID(N'" + DBUtil.wrap(schema, tableName, this.getDialect())
                .replace("'", "''") + "')"
                + (columnName == null ? " AND MINOR_ID=0"
                : " AND MINOR_ID=COLUMNPROPERTY(OBJECT_ID(N'"
                + DBUtil.wrap(schema, tableName, this.getDialect()).replace("'", "''")
                + "'),N'" + columnName.replace("'", "''") + "','ColumnId')")
                + ") EXEC sys.sp_updateextendedproperty "
                + "@name=N'MS_Description', @value="
                + "N" + DBUtil.wrapString(String.valueOf(comment), this.getDialect())
                + ", @level0type=N'SCHEMA', @level0name="
                + "N" + DBUtil.wrapString(schema, this.getDialect())
                + ", @level1type=N'TABLE', @level1name="
                + "N" + DBUtil.wrapString(tableName, this.getDialect())
                + (columnName == null ? "" : ", @level2type=N'COLUMN', @level2name="
                + "N" + DBUtil.wrapString(columnName, this.getDialect()))
                + "; ELSE EXEC sys.sp_addextendedproperty "
                + "@name=N'MS_Description', @value="
                + "N" + DBUtil.wrapString(String.valueOf(comment), this.getDialect())
                + ", @level0type=N'SCHEMA', @level0name="
                + "N" + DBUtil.wrapString(schema, this.getDialect())
                + ", @level1type=N'TABLE', @level1name="
                + "N" + DBUtil.wrapString(tableName, this.getDialect())
                + (columnName == null ? "" : ", @level2type=N'COLUMN', @level2name="
                + "N" + DBUtil.wrapString(columnName, this.getDialect()))
                + ";";
        return sql;
    }

    /**
     * 解析触发器策略为触发时机与触发事件
     *
     * @param policy 触发器策略
     * @return 索引0为触发时机，索引1为触发事件
     */
    private String[] parseTriggerPolicy(String policy) {
        String timing = "AFTER";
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

    /**
     * 生成表修改SQL列表
     *
     * @param param 表修改参数
     * @return SQL列表
     */
    public List<String> generate(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条表修改SQL
     *
     * @param param 表修改参数
     * @return 单条SQL
     */
    public String generateSingle(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成表修改SQL列表
     *
     * @param param 表修改参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBTableAlertParam<?> param) {
        return new SqlServerTableAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条表修改SQL
     *
     * @param param 表修改参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(DBTableAlertParam<?> param) {
        return new SqlServerTableAlertSqlGenerator().generateSingle(param);
    }

}
