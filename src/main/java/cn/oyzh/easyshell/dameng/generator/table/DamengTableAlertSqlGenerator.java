package cn.oyzh.easyshell.dameng.generator.table;

import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.dameng.object.DamengColumn;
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
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * 达梦表结构修改SQL生成器，根据表变更参数生成对应的 ALTER TABLE 等语句
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengTableAlertSqlGenerator extends DBSqlGenerator {
    public DamengTableAlertSqlGenerator( ) {
        super(DBDialect.DAMENG);
    }


    /**
     * 执行SQL生成，依次处理主键、字段、索引、外键、检查、触发器、表空间和表注释的变更
     *
     * @param param 表修改参数
     */
    private void _generate(DBTableAlertParam<?> param) {
        DamengTable table = (DamengTable) param.getTable();
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        // 修改字段
        if (param.columnChanged()) {
            this.columnHandle(param);
        }
        // 主键变更，应在修改字段后
        if (param.primaryKeyChanged()) {
            this.primaryKeyHandle(param);
        }
        // 设置自增，达梦要求自增列必须已经是主键的一部分，故必须在主键变更后执行
        if (param.columnChanged()) {
            this.autoIncrementHandle(param);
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
                    .append(" MOVE TABLESPACE ")
                    .append(table.getTableSpace()).append(";");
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
        // 删除、变更的语句先执行，否则可能异常
        for (DBTrigger trigger : triggers) {
            if (DBObjectList.isDeleted(trigger) || DBObjectList.isChanged(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("DROP TRIGGER ")
                        .append(DBUtil.wrap(trigger.originalName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
            if (DBObjectList.isChanged(trigger) || DBObjectList.isCreated(trigger)) {
                StringBuilder builder = new StringBuilder();
                String body = trigger.getDefinition().trim();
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
                        .append(body)
                        .append(" END;");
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
        int len;
        StringBuilder builder = new StringBuilder();
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());

        // 字段重命名
        builder.append("ALTER TABLE ")
                .append(fullName)
                .append(" ");
        len = builder.length();
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && column.isNameChanged()) {
                // 达梦 RENAME COLUMN 只支持 old TO new，不含类型信息
                builder.append(" RENAME COLUMN ")
                        .append(DBUtil.wrap(column.originalName(), this.getDialect()))
                        .append(" TO ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()))
                        .append(",\n");
            }
        }
        // 删除最后一个字符
        StringUtil.deleteLast(builder, ",");
        StringUtil.deleteLast(builder, "\n");
        if (len != builder.length()) {
            builder.append(";");
            this.sqlList.add(builder.toString());
        }

        // 删除字段
        StringUtil.clear(builder);
        builder.append("ALTER TABLE ")
                .append(fullName)
                .append(" ");
        len = builder.length();
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isDeleted(column)) {
                builder.append(" DROP COLUMN ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()))
                        .append(",\n");
            }
        }
        // 删除最后一个字符
        StringUtil.deleteLast(builder, ",");
        StringUtil.deleteLast(builder, "\n");
        if (len != builder.length()) {
            builder.append(";");
            this.sqlList.add(builder.toString());
        }

        // 新增字段
        StringUtil.clear(builder);
        builder.append("ALTER TABLE ")
                .append(fullName)
                .append(" ");
        builder.append(" ADD COLUMN (\n");
        len = builder.length();
        for (DBColumn column : param.getColumns()) {
            if (((DamengColumn) column).requiresGeneratedColumnRebuild()) {
                StringBuilder drop = new StringBuilder("ALTER TABLE ")
                        .append(fullName)
                        .append(" DROP COLUMN ")
                        .append(DBUtil.wrap(StringUtil.blankToDefault(
                                column.originalName(), column.getName()), this.getDialect()))
                        .append(";");
                this.sqlList.add(drop.toString());
            }
        }
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isCreated(column) || ((DamengColumn) column).requiresGeneratedColumnRebuild()) {
                builder.append("\t");
                builder.append(DBUtil.wrap(column.getName(), this.getDialect()));
                this.appendColumnType(builder, column, true);
                builder.append(",\n");
            }
        }
        // 删除最后一个字符
        StringUtil.deleteLast(builder, ",");
        if (len != builder.length()) {
            builder.append(");");
            this.sqlList.add(builder.toString());
        }

        // 修改字段
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && !((DamengColumn) column).requiresGeneratedColumnRebuild()) {
                StringUtil.clear(builder);
                if (param.isExistAutoIncrement()) {
                    boolean dropIdentity = false;
                    if (column.isAutoIncrement()) {
                        dropIdentity = true;
                    } else if (column.isAutoIncrement() && column.isAutoIncrementTypeChanged()) {
                        dropIdentity = true;
                    } else if (column.isAutoIncrementChanged() && !column.isAutoIncrement()) {
                        dropIdentity = true;
                    }
                    String identity;
                    if (!column.isAutoIncrementTypeChanged()) {
                        identity = column.getAutoIncrementType();
                    } else {
                        identity = column.getAutoIncrementTypeOriginal();
                    }
                    if (dropIdentity) {
                        builder.append("ALTER TABLE ")
                                .append(fullName)
                                .append(" DROP ")
                                .append(identity)
                                .append(";");
                        this.sqlList.add(builder.toString());
                    }
                }
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" MODIFY ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()));
                this.appendColumnType(builder, column, false);
                builder.append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 注释
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) || DBObjectList.isCreated(column)) {
                if (column.hasComment() && column.isCommentChanged()) {
                    String commentSql = """
                            COMMENT ON COLUMN "$1"."$2"."$3" IS $4;
                            """;
                    commentSql = commentSql.replace("$1", param.getSchema());
                    commentSql = commentSql.replace("$2", param.tableName());
                    commentSql = commentSql.replace("$3", column.getName());
                    commentSql = commentSql.replace("$4", DBUtil.wrapData(column.getComment(), this.getDialect()).toString());
                    this.sqlList.add(commentSql);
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

        // 删除主键
        if (param.isExistPrimaryKey()) {
            for (String primaryKey : param.getPrimaryKeys()) {
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append(" DROP CONSTRAINT ");
                builder.append(DBUtil.wrap(primaryKey, this.getDialect()));
                builder.append(" CASCADE;");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增主键
        StringUtil.clear(builder);
        builder.append("ALTER TABLE ").append(tableFullName).append(" ");
        builder.append(" ADD PRIMARY KEY (");
        len = builder.length();
        for (DBColumn column : param.primaryKeys()) {
            builder.append(DBUtil.wrap(column.getName(), this.getDialect()));
            if (column.supportKeySize()) {
                if (column.getPrimaryKeySize() != null) {
                    builder.append("(").append(column.getPrimaryKeySize()).append(")");
                } else if (column.getSize() != null) {
                    builder.append("(").append(Math.min(column.getSize(), 100)).append(")");
                } else {
                    builder.append("(").append(100).append(")");
                }
            }
            builder.append(",");
        }
        StringUtil.deleteLast(builder, ",");
        if (len != builder.length()) {
            builder.append(");");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 自增列处理。
     *
     * <p>达梦要求自增列必须是主键约束的一部分，因此把变更列的自增语句
     * 统一放到主键变更之后生成，避免先 {@code ADD COLUMN ... AUTO_INCREMENT}
     * 后 {@code ADD PRIMARY KEY} 导致的
     * "AUTO_INCREMENT列必须为主键约束的一部分" 错误。</p>
     *
     * @param param 表修改参数
     */
    protected void autoIncrementHandle(DBTableAlertParam<?> param) {
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column)
                    && !((DamengColumn) column).requiresGeneratedColumnRebuild()
                    && column.isAutoIncrement()) {
                StringBuilder builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(fullName)
                        .append(" ADD COLUMN ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()));
                if (column.isIdentityAutoIncrementType()) {
                    builder.append(" IDENTITY(1, 1);");
                } else {
                    builder.append(" ").append(column.getAutoIncrementType()).append(";");
                }
                this.sqlList.add(builder.toString());
            }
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
            // 索引删除用独立DROP INDEX语句（达梦不支持 ALTER TABLE DROP INDEX）
            if (DBObjectList.isDeleted(index) || DBObjectList.isChanged(index)) {
                StringBuilder builder = new StringBuilder("DROP INDEX ");
                builder.append(DBUtil.wrap(index.originalName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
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
                if (StringUtil.isNotBlank(((DamengIndex) index).methodPrefix())) {
                    builder.append(((DamengIndex) index).methodPrefix()).append(" ");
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
                builder.append(")")
                        .append(" ON DELETE ").append(foreignKey.getDeletePolicy())
                        .append(" ON UPDATE ").append(foreignKey.getUpdatePolicy());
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
        if (column.isGenerated()) {
            builder.append(" GENERATED ALWAYS AS (")
                    .append(column.getGeneratedExpression())
                    .append(") VIRTUAL");
            builder.append(column.isNullable() ? " NULL" : " NOT NULL");
        } else {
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
                if (column.isIdentityAutoIncrementType()) {
                    builder.append(" IDENTITY(1, 1)");
                } else {
                    builder.append(" ").append(column.getAutoIncrementType());
                }
            }
        }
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
        return new DamengTableAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条表修改SQL
     *
     * @param param 表修改参数
     * @return 单条SQL
     */
    public static String generateSqlSingle(DBTableAlertParam<?> param) {
        return new DamengTableAlertSqlGenerator().generateSingle(param);
    }

}
