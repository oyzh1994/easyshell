package cn.oyzh.easyshell.dameng.generator.table;

import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.easyshell.dameng.ShellDamengHelper;
import cn.oyzh.easyshell.dameng.object.DamengIndex;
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
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * 达梦建表SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengTableCreateSqlGenerator extends DBSqlGenerator {
    public DamengTableCreateSqlGenerator( ) {
        super(DBDialect.DAMENG);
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
        DamengTable table = (DamengTable) param.getTable();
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
        // 达梦表空间
        if (table.hasTableSpace()) {
            this.sqlBuilder.append(" STORAGE (ON ").append(table.getTableSpace()).append("),");
            this.changeFlag = true;
        }
        // 删除最后一个字符
        if (this.changeFlag) {
            StringUtil.deleteLast(this.sqlBuilder, ",");
            this.changeFlag = false;
        }
        this.sqlBuilder.append(";");
        // 表触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
        // 达梦表注释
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
        for (DBTrigger trigger : triggers) {
            StringBuilder builder = new StringBuilder();
            if (trigger.getDefinition() == null) {
                continue;
            }
            // 旧实现：String body = trigger.getDefinition().trim();
            // 替换为规范化提取：definition 若已是完整 CREATE TRIGGER DDL（克隆/历史脏数据），
            // 直接包装会生成 BEGIN CREATE OR REPLACE TRIGGER ... END 双重嵌套，达梦报语法错误。
            String body = ShellDamengHelper.normalizeTriggerBody(trigger.getDefinition()).trim();
            if (!body.endsWith(";")) {
                body = body + ";";
            }
            builder.append("CREATE OR REPLACE TRIGGER ")
                    .append(DBUtil.wrap(trigger.getName(), this.getDialect()))
                    .append(" ")
                    .append(trigger.getPolicy())
                    .append(" ON ")
                    .append(DBUtil.wrap(param.tableName(), this.getDialect()))
                    .append(" FOR EACH ROW BEGIN ")
                    .append(body).append(" END;");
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

            if (column.isGenerated()) {
                builder.append(" GENERATED ALWAYS AS (")
                        .append(column.getGeneratedExpression())
                        .append(") VIRTUAL");
                builder.append(column.isNullable() ? " NULL" : " NOT NULL");
            } else {
                // 达梦自增列使用 IDENTITY
                boolean isIdentity = column.supportAutoIncrement() && column.isAutoIncrement();

                // 默认值（达梦自增列不能有DEFAULT约束）
                if (!isIdentity && column.getDefaultValueFix() != null) {
                    builder.append(" DEFAULT ").append(column.getDefaultValueFix());
                }

                // 可为null
                if (column.isNullable()) {
                    builder.append(" NULL");
                } else {
                    builder.append(" NOT NULL");
                }

                // 达梦自增列使用 IDENTITY
                if (isIdentity) {
                    if (column.isIdentityAutoIncrementType()) {
                        builder.append(" IDENTITY(1, 1)");
                    } else {
                        builder.append(" ").append(column.getAutoIncrementType());
                    }
                }
            }

            // 达梦列注释使用独立COMMENT ON COLUMN语句，ALTER TABLE中跳过
            if (StringUtil.isNotBlank(column.getComment())) {
                String commentSql = """
                        COMMENT ON COLUMN "$1"."$2"."$3" IS $4;
                        """;
                commentSql = commentSql.replace("$1", column.getSchema());
                commentSql = commentSql.replace("$2", column.getTableName());
                commentSql = commentSql.replace("$3", column.getName());
                commentSql = commentSql.replace("$4", DBUtil.wrapData(column.getComment(), this.getDialect()).toString());
                this.sqlList.add(commentSql);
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

        // 与改表路径一致：SPATIAL 索引必须落在空间列上，避免建表语句生成后数据库才拒绝
        for (DBIndex index : indexes) {
            if (!DBObjectList.isCreated(index) && !DBObjectList.isChanged(index)) {
                continue;
            }
            String spatialError = ShellIndexHelper.invalidDamengSpatialIndexMessage(
                    index, param.getColumns());
            if (spatialError != null) {
                throw new ShellException(spatialError);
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
                // 真库实测达梦不允许 CREATE UNIQUE BITMAP/CLUSTER INDEX。唯一性与这些方法
                // 互斥时保留唯一约束、降级方法前缀（uniqueMethodPrefix 自带尾部空格，
                // 避免 CREATE SPATIAL  INDEX 双空格）。能力判定统一收在 ShellIndexHelper。
                String methodPrefix = ShellIndexHelper.uniqueMethodPrefix(
                        this.getDialect(), index.getMethod(), index.isUnique());
                if (StringUtil.isNotBlank(methodPrefix)) {
                    builder.append(methodPrefix);
                }
                builder.append("INDEX ")
                        .append(DBUtil.wrap(index.getName(), this.getDialect()))
                        .append(" ON ").append(tableFullName)
                        .append(" (");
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
            builder.append(")")
                    .append(" ON DELETE ").append(foreignKey.getDeletePolicy())
                    .append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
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
        return new DamengTableCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条建表SQL
     *
     * @param param 建表参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(DBTableCreateParam<?> param) {
        return new DamengTableCreateSqlGenerator().generateSingle(param);
    }
}
