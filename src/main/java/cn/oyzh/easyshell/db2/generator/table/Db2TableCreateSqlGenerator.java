package cn.oyzh.easyshell.db2.generator.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.object.Db2Table;
import cn.oyzh.easyshell.util.db2.ShellDb2ColumnUtil;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Db2建表SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2TableCreateSqlGenerator extends DBSqlGenerator {
    public Db2TableCreateSqlGenerator( ) {
        super(DBDialect.DB2);
    }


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
    private void _generate(DBTableCreateParam<?> param) {
        String schema = param.schema();
        Db2Table table = (Db2Table) param.getTable();
        String tableName = param.tableName();
        String fullName = DBUtil.wrap(schema, tableName, this.getDialect());
        this.sqlBuilder.append("CREATE TABLE ")
                .append(DBUtil.wrap(schema, tableName, this.getDialect()))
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
            this.sqlBuilder.append(" IN ")
                    .append(DBUtil.wrap(table.getTableSpace(), this.getDialect()));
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
                    .append(DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect()))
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
        for (DBTrigger trigger : triggers) {
            if (trigger.getDefinition() == null) {
                continue;
            }
            // 新建表上不存在旧触发器，直接创建；改表时才需要 DROP 后 CREATE。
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
    protected void columnHandle(StringBuilder builder, DBTableCreateParam<?> param) {
        for (DBColumn column : param.getColumns()) {
            // UI「新增后删除」的字段仍会随 deleteItems 传入，建表定义必须忽略它们
            if (column == null || column.isDeleted()) {
                continue;
            }
            builder.append(DBUtil.wrap(column.getName(), this.getDialect()));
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
                builder.append(" GENERATED ALWAYS AS (")
                        .append(this.normalizeGeneratedExpression(expression, param))
                        .append(")");
            }

            boolean isIdentity = !column.isGenerated() && this.isIdentity(column);
            if (isIdentity) {
                // DB2 LUW 使用 GENERATED BY DEFAULT AS IDENTITY，没有 ON NULL 子句
                builder.append(" GENERATED BY DEFAULT AS IDENTITY");
            }

            // 可为null
            if (column.isGenerated()) {
                // DB2 生成列不能再追加 NULL/NOT NULL。
            } else if (isIdentity) {
                // IDENTITY列由Db2强制为NOT NULL。
            } else if (column.isNullable()) {
                builder.append(" NULL");
            } else {
                builder.append(" NOT NULL");
            }
            // 默认值（Db2自增列由IDENTITY或序列触发器维护）
            if (!column.isGenerated() && !column.isAutoIncrement()
                    && column.getDefaultValueFix() != null) {
                builder.append(" DEFAULT ").append(column.getDefaultValueFix());
            }

            // Db2列注释使用独立COMMENT ON COLUMN语句，ALTER TABLE中跳过
            if (StringUtil.isNotBlank(column.getComment())) {
                String commentSql = "COMMENT ON COLUMN "
                        + DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect())
                        + "." + DBUtil.wrap(column.getName(), this.getDialect())
                        + " IS " + DBUtil.wrapData(column.getComment(), this.getDialect()) + ";";
                this.sqlList.add(commentSql);
            }
            builder.append(",\n");
            this.changeFlag = true;
        }
    }

    /**
     * 为生成列表达式中匹配当前表字段的未引用标识符补双引号。
     * 表设计器允许输入 {@code concat(a,b)}，但字段实际创建为 {@code "a"}、
     * {@code "b"}；不补引号时 DB2 会按大写 A、B 查找并报 SQLCODE=-205。
     *
     * @param expression 参数
     * @param param 参数
     */
    private String normalizeGeneratedExpression(String expression, DBTableCreateParam<?> param) {
        StringBuilder result = new StringBuilder(expression.length() + 16);
        int index = 0;
        while (index < expression.length()) {
            char current = expression.charAt(index);
            if (current == '\'' || current == '"') {
                char quote = current;
                result.append(current);
                index++;
                while (index < expression.length()) {
                    char value = expression.charAt(index++);
                    result.append(value);
                    if (value == quote) {
                        if (index < expression.length() && expression.charAt(index) == quote) {
                            result.append(expression.charAt(index++));
                        } else {
                            break;
                        }
                    }
                }
                continue;
            }
            if (Character.isLetter(current) || current == '_') {
                int start = index++;
                while (index < expression.length()) {
                    char value = expression.charAt(index);
                    if (!Character.isLetterOrDigit(value)
                            && value != '_' && value != '$' && value != '#') {
                        break;
                    }
                    index++;
                }
                String word = expression.substring(start, index);
                DBColumn column = param.getColumns().column(word);
                result.append(column == null ? word
                        : DBUtil.wrap(column.getName(), this.getDialect()));
                continue;
            }
            result.append(current);
            index++;
        }
        return result.toString();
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
    protected void autoIncrementHandle(DBTableCreateParam<?> param) {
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

//    /**
//     * 生成兼容 DB2 LUW 128 字符标识符限制的对象名称。
//     */
//    public static String autoIncrementObjectName(String tableName, String columnName, String suffix) {
//        String raw = tableName + "_" + columnName;
//        String normalized = raw.toUpperCase().replaceAll("[^A-Z0-9_$#]", "_");
//        int maxBaseLength = 128 - suffix.length() - 1;
//        return normalized.substring(0, Math.min(normalized.length(), maxBaseLength)) + "_" + suffix;
//    }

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
                builder.append(indexTypePrefix(index));
                builder.append("INDEX ")
                        .append(DBUtil.wrap(param.getSchema(), index.getName(), this.getDialect()))
                        .append(" ON ").append(tableFullName)
                        .append(" (");
                for (DBIndexColumn column : index.getColumns()) {
                    builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
                    builder.append(",");
                }
                StringUtil.deleteLast(builder, ",");
                builder.append(")");
                // CLUSTER 是列列表之后的索引选项，不能放在 CREATE 与 INDEX 之间（SQLCODE=-104）
                builder.append(indexTypeSuffix(index));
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
        DBForeignKeys<? extends DBForeignKey > foreignKeys = param.getForeignKeys();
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
            builder.append(")")
                    .append(deletePolicy(foreignKey.getDeletePolicy()))
                    .append(updatePolicy(foreignKey.getUpdatePolicy()));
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
     * 转换Db2支持的外键删除策略。
     * <p>
     * DB2 LUW 把 {@code RESTRICT} 与 {@code NO ACTION} 视为不同的删除规则
     * （catalog 中分别为 R / A，探针已确认），因此 RESTRICT 必须显式输出，
     * 不能并入默认的 NO ACTION 而省略，否则回读会丢失为 NO ACTION。
     * DB2 不支持 SET DEFAULT。</p>
     *
     * @param policy 参数
     */
    protected static String deletePolicy(String policy) {
        if (StringUtil.isBlank(policy) || StringUtil.equalsIgnoreCase(policy, "NO ACTION")) {
            return "";
        }
        return " ON DELETE " + policy;
    }

    /**
     * 转换Db2支持的外键更新策略。
     * <p>
     * DB2 LUW 的 ON UPDATE 仅支持 RESTRICT / NO ACTION（catalog 分别为 R / A，探针已确认），
     * RESTRICT 必须显式输出，NO ACTION 为默认值可省略。</p>
     *
     * @param policy 参数
     */
    protected static String updatePolicy(String policy) {
        if (StringUtil.isBlank(policy) || StringUtil.equalsIgnoreCase(policy, "NO ACTION")) {
            return "";
        }
        return " ON UPDATE " + policy;
    }

    /**
     * 生成 DB2 索引类型前缀。
     * <p>
     * DB2 LUW 没有 BITMAP 索引，只有普通索引（可加 CLUSTER 聚簇属性），
     * 因此这里仅输出 UNIQUE 前缀；聚簇属性由 {@link #indexTypeSuffix(DBIndex)}
     * 在列列表之后输出。
     *
     * @param index 索引
     */
    protected static String indexTypePrefix(DBIndex index) {
        StringBuilder prefix = new StringBuilder();
        if (index.isUnique()) {
            prefix.append("UNIQUE ");
        }
        // 【已取代】CLUSTER 不能作为 CREATE 前缀：DB2 聚簇索引语法为
        // CREATE [UNIQUE] INDEX ... (cols) CLUSTER，CLUSTER 是列列表之后的索引选项。
        // 旧实现在此拼出 CREATE CLUSTER INDEX，DB2 报 SQLCODE=-104（SQLSTATE=42601）。
        // if (StringUtil.equalsAnyIgnoreCase(index.methodName(), "CLUS", "CLUSTER", "CLUSTERED")) {
        //     prefix.append("CLUSTER ");
        // }
        return prefix.toString();
    }

    /**
     * 生成 DB2 聚簇索引后缀。
     * <p>
     * DB2 LUW 的聚簇索引语法为 {@code CREATE [UNIQUE] INDEX ... (cols) CLUSTER}，
     * CLUSTER 必须置于列列表之后。置于 CREATE 与 INDEX 之间会报
     * SQLCODE=-104, SQLSTATE=42601（SQLERRMC=INDEX;CREATE CLUSTER ;JOIN）。
     *
     * @param index 索引
     * @return 聚簇后缀（含前导空格）；非聚簇索引返回空串
     */
    public static String indexTypeSuffix(DBIndex index) {
        if (StringUtil.equalsAnyIgnoreCase(index.methodName(), "CLUS", "CLUSTER", "CLUSTERED")) {
            return " CLUSTER";
        }
        return "";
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
        return new Db2TableCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条建表SQL
     *
     * @param param 建表参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(DBTableCreateParam<?> param) {
        return new Db2TableCreateSqlGenerator().generateSingle(param);
    }

    /**
     * 判断是否为Identity
     *
     * @param column 列
     * @return 是否满足条件
     */
    private boolean isIdentity(DBColumn column) {
        // 表设计器可能仍带有旧版默认值 SEQUENCE_TRIGGER。DB2 LUW 支持原生
        // IDENTITY，因此所有新建自增列都落为 IDENTITY，避免生成空的预览和 DDL。
        return this.identitySupported && column.isAutoIncrement();
    }
}
