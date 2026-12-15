package cn.oyzh.easyshell.sqlserver.generator.table;

import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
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
 * SqlServer建表SQL生成器
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class SqlServerTableCreateSqlGenerator extends DBSqlGenerator {
    public SqlServerTableCreateSqlGenerator( ) {
        super(DBDialect.SQLSERVER);
    }


    /**
     * 变更标志位
     */
    private boolean changeFlag;

    /**
     * 执行SQL生成，依次处理字段、主键、索引、外键、检查、表空间、触发器和表注释
     *
     * @param param 建表参数
     */
    private void _generate(DBTableCreateParam<?> param) {
        String schema = param.schema();
        SqlServerTable table = (SqlServerTable) param.getTable();
        String tableName = param.tableName();
        String fullName = DBUtil.wrap(schema, tableName, this.getDialect());
        this.sqlBuilder.append("CREATE TABLE ")
                .append(fullName)
                .append(" ( \n");
        // 字段
        if (param.hasColumns()) {
            this.columnHandle(this.sqlBuilder, param);
        }
        // 主键
        if (CollectionUtil.isNotEmpty(param.primaryKeys())) {
            this.primaryKeyHandle(this.sqlBuilder, param);
        }
        // 索引
        if (param.hasIndex()) {
            this.indexHandle(param);
        }
        // 外键
        if (param.hasForeignKey()) {
            this.foreignKeyHandle(this.sqlBuilder, param);
        }
        // 检查
        if (param.hasCheck()) {
            this.checkHandle(this.sqlBuilder, param);
        }
        // 删除最后一个字符
        if (this.changeFlag) {
            StringUtil.deleteLast(this.sqlBuilder, ",");
            this.changeFlag = false;
        }
        this.sqlBuilder.append("\n)");
        // SQL Server 文件组，位于建表语句末尾
        if (table.hasTableSpace()) {
            this.sqlBuilder.append(" ON ")
                    .append(DBUtil.wrap(table.getTableSpace(), this.getDialect()));
        }
        this.sqlBuilder.append(";");
        // 表触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
        // SQL Server 表注释
        if (StringUtil.isNotBlank(table.getComment())) {
            this.sqlList.add(this.commentSql(schema, tableName, null, table.getComment()));
        }
    }

    /**
     * 追加表触发器定义SQL
     *
     * @param param 建表参数
     */
    protected void triggerHandle(DBTableCreateParam<?> param) {
        DBTriggers<? extends DBTrigger> triggers = param.getTriggers();
        String schema = param.schema();
        String tableFullName = DBUtil.wrap(schema, param.tableName(), this.getDialect());
        for (DBTrigger trigger : triggers) {
            // SQL Server 触发器直接包含动作语句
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
                    .append(DBUtil.wrap(trigger.getName(), this.getDialect()))
                    .append(" ON ")
                    .append(tableFullName)
                    .append(" ")
                    .append(policy[0])
                    .append(" ")
                    .append(policy[1])
                    .append(" AS\n")
                    .append(body);
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 追加字段定义，并生成列注释SQL
     *
     * @param builder SQL构建器
     * @param param   建表参数
     */
    protected void columnHandle(StringBuilder builder, DBTableCreateParam<?> param) {
        for (DBColumn column : param.getColumns()) {
            // UI「新增后删除」的字段仍会随 deleteItems 传入，建表定义必须忽略它们
            if (column == null || column.isDeleted()) {
                continue;
            }
            builder.append(DBUtil.wrap(column.getName(), this.getDialect()));
            if (column.isGenerated()) {
                builder.append(" AS (")
                        .append(column.getGeneratedExpression())
                        .append(")");
                if (StringUtil.equalsIgnoreCase(column.getGeneratedStorage(), "PERSISTED")) {
                    builder.append(" PERSISTED");
                }
                if (StringUtil.isNotBlank(column.getComment())) {
                    this.sqlList.add(this.commentSql(
                            param.schema(), param.tableName(), column.getName(), column.getComment()));
                }
                builder.append(",\n");
                this.changeFlag = true;
                continue;
            }
            builder.append(" ").append(column.getType());

            // 字段长度
            if (column.supportSize() && column.getSize() != null) {
                builder.append("(").append(column.getSize());
                // 小数位
                if (column.supportDigits() && column.getDigits() != null) {
                    builder.append(",").append(column.getDigits());
                }
                builder.append(")");
            } else if (column.supportValue() && column.getValue() != null) {
                builder.append("(").append(column.getValue()).append(")");
            }

            // SQL Server 自增列使用 IDENTITY
            boolean isIdentity = column.supportAutoIncrement() && column.isAutoIncrement();

            // 默认值（SqlServer自增列不能有DEFAULT约束）
            if (!isIdentity && column.getDefaultValueFix() != null) {
                builder.append(" DEFAULT ").append(column.getDefaultValueFix());
            }

            // 自增定义必须位于 NULL 约束之前
            if (isIdentity) {
                builder.append(" ").append(this.identityClause(column));
            }

            // 可为null
            if (column.isNullable()) {
                builder.append(" NULL");
            } else {
                builder.append(" NOT NULL");
            }

            // SQL Server 列注释使用扩展属性
            if (StringUtil.isNotBlank(column.getComment())) {
                this.sqlList.add(this.commentSql(
                        param.schema(), param.tableName(), column.getName(), column.getComment()));
            }
            builder.append(",\n");
            this.changeFlag = true;
        }
    }

    /**
     * 追加主键定义
     *
     * @param builder SQL构建器
     * @param param   建表参数
     */
    protected void primaryKeyHandle(StringBuilder builder, DBTableCreateParam<?> param) {
        // SQL Server 一张表只允许一个聚集索引：若设计中存在聚集索引，主键必须显式 NONCLUSTERED，
        // 否则主键默认 CLUSTERED，与后续的 CREATE CLUSTERED INDEX 冲突。
        builder.append(" PRIMARY KEY");
        if (this.hasClusteredIndex(param)) {
            builder.append(" NONCLUSTERED");
        }
        builder.append(" (");
        for (DBColumn column : param.primaryKeys()) {
            builder.append(DBUtil.wrap(column.getName(), this.getDialect()))
                    .append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append("),\n");
        this.changeFlag = true;
    }

    /**
     * 参数中（含未删除的）是否存在聚集索引。
     * <p>
     * SQL Server 每张表只能有一个聚集索引，主键默认占用该位置。建表时若定义了
     * 聚集索引，主键必须声明为 NONCLUSTERED，否则 CREATE CLUSTERED INDEX 会报
     * 「Cannot create more than one clustered index」。覆盖 CLUSTERED 与
     * CLUSTERED COLUMNSTORE（同为聚集索引）。
     *
     * @param param 表创建参数
     * @return 是否存在聚集索引
     */
    private boolean hasClusteredIndex(DBTableCreateParam<?> param) {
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
     * 索引处理
     *
     * @param param 表创建参数
     */
    protected void indexHandle(DBTableCreateParam<?> param) {
        DBIndexs<? extends DBIndex> indexes = param.getIndexes();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());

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
     * 追加外键定义
     *
     * @param builder SQL构建器
     * @param param   建表参数
     */
    protected void foreignKeyHandle(StringBuilder builder, DBTableCreateParam<?> param) {
        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
        for (DBForeignKey foreignKey : foreignKeys) {
            builder.append(" CONSTRAINT ")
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
            // SqlServer 支持 ON UPDATE / ON DELETE 策略
            if (StringUtil.isNotBlank(foreignKey.getUpdatePolicy())) {
                builder.append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
            }
            if (StringUtil.isNotBlank(foreignKey.getDeletePolicy())) {
                builder.append(" ON DELETE ").append(foreignKey.getDeletePolicy());
            }
            // 拼接,
            builder.append(",");
            this.changeFlag = true;
        }
    }

    /**
     * 追加检查约束定义
     *
     * @param builder SQL构建器
     * @param table   建表参数
     */
    protected void checkHandle(StringBuilder builder, DBTableCreateParam<?> table) {
        DBChecks<? extends DBCheck> checks = table.getChecks();
        for (DBCheck check : checks) {
            builder.append(" CONSTRAINT ")
                    .append(DBUtil.wrap(check.getName(), this.getDialect()))
                    .append(" CHECK (")
                    .append(check.getClause())
                    .append(")");
            // 拼接,
            builder.append(",\n");
            this.changeFlag = true;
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
        String objectName = columnName == null
                ? DBUtil.wrap(schema, tableName, this.getDialect())
                : DBUtil.wrap(schema, tableName, this.getDialect())
                + "." + DBUtil.wrap(columnName, this.getDialect());
        return "EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value="
                + "N" + DBUtil.wrapString(String.valueOf(comment), this.getDialect())
                + ", @level0type=N'SCHEMA', @level0name="
                + "N" + DBUtil.wrapString(schema, this.getDialect())
                + ", @level1type=N'TABLE', @level1name="
                + "N" + DBUtil.wrapString(tableName, this.getDialect())
                + (columnName == null ? "" : ", @level2type=N'COLUMN', @level2name="
                + "N" + DBUtil.wrapString(columnName, this.getDialect()))
                + ";";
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
     * 生成建表SQL列表
     *
     * @param param 建表参数
     * @return SQL列表
     */
    public List<String> generate(DBTableCreateParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条建表SQL
     *
     * @param param 建表参数
     * @return 单条SQL
     */
    public String generateSingle(DBTableCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成建表SQL列表
     *
     * @param param 建表参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBTableCreateParam<?> param) {
        return new SqlServerTableCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条建表SQL
     *
     * @param param 建表参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(DBTableCreateParam<?> param) {
        return new SqlServerTableCreateSqlGenerator().generateSingle(param);
    }
}
