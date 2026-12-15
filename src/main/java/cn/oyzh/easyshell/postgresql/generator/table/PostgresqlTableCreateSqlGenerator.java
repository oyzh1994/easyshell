package cn.oyzh.easyshell.postgresql.generator.table;

import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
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
import cn.oyzh.easyshell.postgresql.ShellPostgresqlHelper;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;
import java.util.Locale;

/**
 * PostgreSQL建表SQL生成器
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class PostgresqlTableCreateSqlGenerator extends DBSqlGenerator {

    public PostgresqlTableCreateSqlGenerator( ) {
        super(DBDialect.POSTGRESQL);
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
        PostgresqlTable table = (PostgresqlTable) param.getTable();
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
        // PostgreSQL表空间，位于建表语句末尾
        if (table.hasTableSpace()) {
            this.sqlBuilder.append(" TABLESPACE ")
                    .append(DBUtil.wrap(table.getTableSpace(), this.getDialect()));
        }
        this.sqlBuilder.append(";");
        // 表触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
        // PostgreSQL表注释
        if (StringUtil.isNotBlank(table.getComment())) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(fullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(table.getComment(), this.getDialect())).append(";");
            this.sqlList.add(builder.toString());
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
            // PostgreSQL触发器必须有名称和触发器函数体
            if (StringUtil.isBlank(trigger.getName()) || StringUtil.isBlank(trigger.getDefinition())) {
                continue;
            }
            String functionName = param.tableName() + "_" + trigger.getName() + "_fn";
            String functionFullName = DBUtil.wrap(schema, functionName, this.getDialect());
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
            String serialType = ((PostgresqlColumn) column).getSerialType();
            builder.append(DBUtil.wrap(column.getName(), this.getDialect()));
            builder.append(" ").append(serialType == null ? column.getType() : serialType);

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

            // PostgreSQL自增列使用 IDENTITY（SERIAL 系列类型本身即自增，不能再叠加 IDENTITY）
            boolean isIdentity = column.supportAutoIncrement() && column.isAutoIncrement()
                    && serialType == null;
            // 生成列：表达式与普通列默认值互斥，必须输出 GENERATED ALWAYS AS (...) STORED/VIRTUAL
            boolean generated = column.isGenerated() && StringUtil.isNotBlank(column.getGeneratedExpression());

            // 默认值（PostgreSQL自增列与生成列都不能有DEFAULT约束）
            if (!generated && !isIdentity && serialType == null && column.getDefaultValueFix() != null) {
                builder.append(" DEFAULT ").append(column.getDefaultValueFix());
            }

            // 生成列定义
            if (generated) {
                builder.append(" GENERATED ALWAYS AS (").append(column.getGeneratedExpression()).append(") ")
                        .append(StringUtil.blankToDefault(column.getGeneratedStorage(), PostgresqlColumn.STORAGE_STORED));
            }

            // 可为null
            if (column.isNullable()) {
                builder.append(" NULL");
            } else {
                builder.append(" NOT NULL");
            }

            // SERIAL系列已在类型定义中体现，其余自增列使用GENERATED ... AS IDENTITY
            if (isIdentity && !generated) {
                builder.append(" ").append(this.identityClause(column));
            }

            // PostgreSQL列注释使用独立COMMENT ON COLUMN语句
            if (StringUtil.isNotBlank(column.getComment())) {
                StringBuilder commentBuilder = new StringBuilder();
                commentBuilder.append("COMMENT ON COLUMN ")
                        .append(DBUtil.wrap(param.schema(), param.tableName(), this.getDialect()))
                        .append(".")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()))
                        .append(" IS ")
                        .append(DBUtil.wrapData(column.getComment(), this.getDialect()))
                        .append(";");
                this.sqlList.add(commentBuilder.toString());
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
        builder.append(" PRIMARY KEY (");
        for (DBColumn column : param.primaryKeys()) {
            builder.append(DBUtil.wrap(column.getName(), this.getDialect()))
                    .append(",");
        }
        StringUtil.deleteLast(builder, ",");
        builder.append("),\n");
        this.changeFlag = true;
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
                // PostgreSQL仅支持 UNIQUE 前缀，FULLTEXT/SPATIAL 等类型忽略
                if (index.isUnique()) {
                    builder.append("UNIQUE ");
                }
                builder.append("INDEX ")
                        .append(DBUtil.wrap(index.getName(), this.getDialect()))
                        .append(" ON ").append(tableFullName);
                // PostgreSQL索引方法（BTREE/HASH/GIN/GIST/BRIN/SPGIST）。
                // 真库实测只有 BTREE 支持唯一索引，其余方法配 UNIQUE 会被拒绝。
                // 唯一性与方法互斥时保留唯一约束、降级 USING 后缀为默认 btree。
                if (StringUtil.isNotBlank(index.methodName())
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
            // PostgreSQL 支持 ON UPDATE / ON DELETE 策略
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
        return new PostgresqlTableCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条建表SQL
     *
     * @param param 建表参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(DBTableCreateParam<?> param) {
        return new PostgresqlTableCreateSqlGenerator().generateSingle(param);
    }
}
