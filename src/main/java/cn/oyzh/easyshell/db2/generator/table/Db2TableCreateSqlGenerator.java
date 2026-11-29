package cn.oyzh.easyshell.db2.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.check.Db2Check;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.foreignKey.Db2ForeignKey;
import cn.oyzh.easyshell.db2.index.Db2Index;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.table.Db2CreateTableParam;
import cn.oyzh.easyshell.db2.table.Db2Table;
import cn.oyzh.easyshell.db2.trigger.Db2Trigger;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBObjectList;
import cn.oyzh.fx.db.DBObjects;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Db2建表SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2TableCreateSqlGenerator extends DBSqlGenerator {

    /**
     * 变更标志位
     */
    private boolean changeFlag;

    /**
     * 当前数据库是否支持IDENTITY；11g自动降级为序列触发器。
     */
    private boolean identitySupported = true;

    /**
     * 执行SQL生成，依次处理字段、主键、索引、外键、检查、表空间、触发器和表注释
     *
     * @param param 建表参数
     */
    private void _generate(Db2CreateTableParam param) {
        String schema = param.schema();
        Db2Table table = param.getTable();
        String tableName = param.tableName();
        String fullName = DBUtil.wrap(schema, tableName, DBDialect.DB2);
        this.sqlBuilder.append("CREATE TABLE ")
                .append(DBUtil.wrap(schema, tableName, DBDialect.DB2))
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
        // Db2表空间
        if (table.hasTableSpace()) {
            this.sqlBuilder.append(" TABLESPACE ")
                    .append(DBUtil.wrap(table.getTableSpace(), DBDialect.DB2));
        }
        this.sqlBuilder.append(";");
        this.autoIncrementHandle(param);
        // 表触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
        // Db2表注释
        if (StringUtil.isNotBlank(table.getComment())) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2))
                    .append(" IS ")
                    .append(DBUtil.wrapData(table.getComment(), DBDialect.DB2)).append(";");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 追加表触发器定义SQL
     *
     * @param param 建表参数
     */
    protected void triggerHandle(Db2CreateTableParam param) {
        DBObjects<Db2Trigger> triggers = param.getTriggers();
        for (Db2Trigger trigger : triggers) {
            if (trigger.getDefinition() == null) {
                continue;
            }
            // DB2 LUW 不支持 CREATE OR REPLACE TRIGGER，只能先 DROP 再 CREATE
            if (StringUtil.isNotBlank(trigger.originalName())) {
                this.sqlList.add("DROP TRIGGER "
                        + DBUtil.wrap(param.getSchema(), trigger.originalName(), DBDialect.DB2) + ";");
            }
            this.sqlList.add(ShellDb2Helper.buildTriggerDdl(param.getSchema(), trigger.getName(),
                    trigger.getPolicy(), param.tableName(), trigger.getDefinition()));
        }
    }

    /**
     * 追加字段定义，并生成列注释SQL
     *
     * @param builder SQL构建器
     * @param param   建表参数
     */
    protected void columnHandle(StringBuilder builder, Db2CreateTableParam param) {
        for (Db2Column column : param.getColumns()) {
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2));
            builder.append(" ").append(column.getType());

            // 字段长度
            Integer size = column.getSize() != null
                    ? column.getSize()
                    : ShellDb2ColumnUtil.requiredSize(column.getType());
            if (column.supportSize() && size != null) {
                builder.append("(").append(size);
                // 小数位
                if (column.supportDigits() && column.getDigits() != null) {
                    builder.append(",").append(column.getDigits());
                }
                builder.append(")");
            } else if (column.supportValue() && column.getValue() != null) {
                builder.append("(").append(column.getValue()).append(")");
            }

            if (column.isGenerated()) {
                if (!column.supportGenerated()) {
                    throw new IllegalArgumentException(
                            "Db2 column type does not support virtual columns: " + column.getName());
                }
                String expression = StringUtil.blankToDefault(
                        column.getGeneratedExpression(), "").trim();
                if (StringUtil.isBlank(expression)) {
                    throw new IllegalArgumentException(
                            "Db2 virtual column expression is empty: " + column.getName());
                }
                // DB2 LUW 的生成列不使用 Oracle 的 VIRTUAL 关键字
                builder.append(" GENERATED ALWAYS AS (").append(expression).append(")");
            }

            boolean isIdentity = !column.isGenerated() && this.isIdentity(column);
            if (isIdentity) {
                // DB2 LUW 使用 GENERATED BY DEFAULT AS IDENTITY，没有 ON NULL 子句
                builder.append(" GENERATED BY DEFAULT AS IDENTITY");
            }

            // 默认值（Db2自增列由IDENTITY或序列触发器维护）
            if (!column.isGenerated() && !column.isAutoIncrement()
                    && column.getDefaultValueFix() != null) {
                builder.append(" DEFAULT ").append(column.getDefaultValueFix());
            }

            // 可为null
            if (isIdentity) {
                // IDENTITY列由Db2强制为NOT NULL。
            } else if (column.isNullable()) {
                builder.append(" NULL");
            } else {
                builder.append(" NOT NULL");
            }

            // Db2列注释使用独立COMMENT ON COLUMN语句，ALTER TABLE中跳过
            if (StringUtil.isNotBlank(column.getComment())) {
                String commentSql = "COMMENT ON COLUMN "
                        + DBUtil.wrap(column.getSchema(), column.getTableName(), DBDialect.DB2)
                        + "." + DBUtil.wrap(column.getName(), DBDialect.DB2)
                        + " IS " + DBUtil.wrapData(column.getComment(), DBDialect.DB2) + ";";
                this.sqlList.add(commentSql);
            }
            builder.append(",\n");
            this.changeFlag = true;
        }
    }

    /**
     * 自增列处理。
     * <p>
     * DB2 LUW 自 9.7 起原生支持 IDENTITY 列，建表时已在列定义中直接写出
     * GENERATED BY DEFAULT AS IDENTITY，无需再用“序列 + 触发器”模拟自增，
     * 因此本方法不再生成额外语句。
     *
     * @param param 建表参数
     */
    protected void autoIncrementHandle(Db2CreateTableParam param) {
        // DB2 LUW 原生支持 IDENTITY，无需额外DDL
        // 原Oracle实现：通过序列+触发器模拟自增，DB2 不需要
        //        for (Db2Column column : param.getColumns()) {
        //            if (!column.isAutoIncrement() || this.isIdentity(column)) {
        //                continue;
        //            }
        //            String sequenceName = autoIncrementObjectName(param.tableName(), column.getName(), "SEQ");
        //            String triggerName = autoIncrementObjectName(param.tableName(), column.getName(), "TRG");
        //            ...
        //        }
    }

    /**
     * 生成兼容 DB2 LUW 128 字符标识符限制的对象名称。
     */
    public static String autoIncrementObjectName(String tableName, String columnName, String suffix) {
        String raw = tableName + "_" + columnName;
        String normalized = raw.toUpperCase().replaceAll("[^A-Z0-9_$#]", "_");
        int maxBaseLength = 128 - suffix.length() - 1;
        return normalized.substring(0, Math.min(normalized.length(), maxBaseLength)) + "_" + suffix;
    }

    /**
     * 追加主键定义
     *
     * @param builder SQL构建器
     * @param param   建表参数
     */
    protected void primaryKeyHandle(StringBuilder builder, Db2CreateTableParam param) {
        builder.append(" PRIMARY KEY (");
        for (Db2Column column : param.primaryKeys()) {
            builder.append(DBUtil.wrap(column.getName(), DBDialect.DB2))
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
    protected void indexHandle(Db2CreateTableParam param) {
        DBObjects<Db2Index> indexes = param.getIndexes();
        String tableFullName = DBUtil.wrap(param.getSchema(), param.tableName(), DBDialect.DB2);

        // 新增、编辑索引
        for (Db2Index index : indexes) {
            // 索引新增用独立CREATE INDEX语句
            if (DBObjectList.isCreated(index) || DBObjectList.isChanged(index)) {
                StringBuilder builder = new StringBuilder("CREATE ");
                builder.append(indexTypePrefix(index));
                builder.append("INDEX ")
                        .append(DBUtil.wrap(param.getSchema(), index.getName(), DBDialect.DB2))
                        .append(" ON ").append(tableFullName)
                        .append(" (");
                for (Db2Index.IndexColumn column : index.getColumns()) {
                    builder.append(DBUtil.wrap(column.getColumnName(), DBDialect.DB2));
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
    protected void foreignKeyHandle(StringBuilder builder, Db2CreateTableParam param) {
        DBObjects<Db2ForeignKey> foreignKeys = param.getForeignKeys();
        for (Db2ForeignKey foreignKey : foreignKeys) {
            builder.append(" CONSTRAINT ")
                    .append(DBUtil.wrap(foreignKey.getName(), DBDialect.DB2))
                    .append(" FOREIGN KEY (");
            for (String column : foreignKey.getColumns()) {
                builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(",");
            }
            StringUtil.deleteLast(builder, ",");
            builder.append(")")
                    .append(" REFERENCES ")
                    .append(DBUtil.wrap(foreignKey.getReferencedDatabase(), foreignKey.getReferencedTable(), DBDialect.DB2))
                    .append(" (");
            for (String column : foreignKey.getReferencedColumns()) {
                builder.append(DBUtil.wrap(column, DBDialect.DB2)).append(",");
            }
            StringUtil.deleteLast(builder, ",");
            builder.append(")")
                    .append(deletePolicy(foreignKey.getDeletePolicy()));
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
    protected void checkHandle(StringBuilder builder, Db2CreateTableParam table) {
        DBObjects<Db2Check> checks = table.getChecks();
        for (Db2Check check : checks) {
            builder.append(" CONSTRAINT ")
                    .append(DBUtil.wrap(check.getName(), DBDialect.DB2))
                    .append(" CHECK (")
                    .append(check.getClause())
                    .append(")");
            // 拼接,
            builder.append(",\n");
            this.changeFlag = true;
        }
    }

    /**
     * 转换Db2支持的外键删除策略。
     */
    protected static String deletePolicy(String policy) {
        if (StringUtil.isBlank(policy) || StringUtil.equalsAnyIgnoreCase(policy, "NO ACTION", "RESTRICT")) {
            return "";
        }
        return " ON DELETE " + policy;
    }

    /**
     * 生成 DB2 索引类型前缀。
     * <p>
     * DB2 LUW 没有 BITMAP 索引，只有普通索引（可加 CLUSTER 聚簇属性），
     * 因此这里仅输出 UNIQUE / CLUSTER 前缀。
     */
    protected static String indexTypePrefix(Db2Index index) {
        StringBuilder prefix = new StringBuilder();
        if (index.isUnique()) {
            prefix.append("UNIQUE ");
        }
        // DB2 的聚簇索引
        if (StringUtil.equalsAnyIgnoreCase(index.methodName(), "CLUS", "CLUSTER", "CLUSTERED")) {
            prefix.append("CLUSTER ");
        }
        return prefix.toString();
    }

    /**
     * 生成建表SQL列表
     *
     * @param param 建表参数
     * @return SQL列表
     */
    public List<String> generate(Db2CreateTableParam param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 按数据库能力生成建表SQL列表。
     *
     * @param param             建表参数
     * @param identitySupported 是否支持IDENTITY
     * @return SQL列表
     */
    public List<String> generate(Db2CreateTableParam param, boolean identitySupported) {
        this.identitySupported = identitySupported;
        return this.generate(param);
    }

    /**
     * 生成单条建表SQL
     *
     * @param param 建表参数
     * @return 单条SQL
     */
    public String generateSingle(Db2CreateTableParam param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成建表SQL列表
     *
     * @param param 建表参数
     * @return SQL列表
     */
    public static List<String> generateSql(Db2CreateTableParam param) {
        return new Db2TableCreateSqlGenerator().generate(param);
    }

    /**
     * 按数据库能力生成建表SQL列表。
     *
     * @param param             建表参数
     * @param identitySupported 是否支持IDENTITY
     * @return SQL列表
     */
    public static List<String> generateSql(Db2CreateTableParam param, boolean identitySupported) {
        return new Db2TableCreateSqlGenerator().generate(param, identitySupported);
    }

    /**
     * 生成单条建表SQL
     *
     * @param param 建表参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(Db2CreateTableParam param) {
        return new Db2TableCreateSqlGenerator().generateSingle(param);
    }

    private boolean isIdentity(Db2Column column) {
        return this.identitySupported && column.isAutoIncrement() && column.isIdentityAutoIncrementType();
    }
}
