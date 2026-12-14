package cn.oyzh.easyshell.dameng.generator.table;

import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.dameng.ShellDamengHelper;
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
import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.util.dameng.ShellDamengUtil;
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
        // 仅真正删除时 DROP。变更场景不再先 DROP：
        // CREATE OR REPLACE TRIGGER 本身即可覆盖同名触发器，且达梦 DDL 隐式提交无法回滚——
        // 若先 DROP 后 CREATE 失败，旧触发器会永久丢失（真机已验证）。
        // 改名场景则「先建新名 → 成功后 DROP 旧名」，避免新触发器建失败时旧的先被删。
        for (DBTrigger trigger : triggers) {
            if (DBObjectList.isDeleted(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("DROP TRIGGER ")
                        .append(DBUtil.wrap(trigger.originalName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
            if (DBObjectList.isChanged(trigger) || DBObjectList.isCreated(trigger)) {
                StringBuilder builder = new StringBuilder();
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
                        .append(body)
                        .append(" END;");
                this.sqlList.add(builder.toString());
                // 改名：新触发器建成后才 DROP 旧名（同名变更无需，CREATE OR REPLACE 已覆盖）
                if (DBObjectList.isChanged(trigger) && trigger.isNameChanged()
                        && StringUtil.isNotBlank(trigger.originalName())) {
                    StringUtil.clear(builder);
                    builder.append("DROP TRIGGER ")
                            .append(DBUtil.wrap(trigger.originalName(), this.getDialect()))
                            .append(";");
                    this.sqlList.add(builder.toString());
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
        int len;
        StringBuilder builder = new StringBuilder();
        String fullName = DBUtil.wrap(param.getSchema(), param.tableName(), this.getDialect());

        // 字段重命名：达梦一条 ALTER TABLE 只接受一个 RENAME COLUMN 子句，
        // 多列逗号拼接（RENAME ... TO ..., RENAME ... TO ...）会报 [-2007] 语法错误，
        // 因此每列单独生成一条语句（与其他方言一致）。
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isChanged(column) && column.isNameChanged()) {
                StringUtil.clear(builder);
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

        // 删除字段：达梦同样不支持多列逗号拼接的 DROP COLUMN，每列单独一条语句。
        // 改名后立即删除时库中仍是原名，必须按 originalName 删除，未保存的新名不得进入 DDL。
        for (DBColumn column : param.getColumns()) {
            if (DBObjectList.isDeleted(column)) {
                String dropName = StringUtil.blankToDefault(column.originalName(), column.getName());
                this.sqlList.add("ALTER TABLE " + fullName + " DROP COLUMN "
                        + DBUtil.wrap(dropName, this.getDialect()) + ";");
            }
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
                // 生成列重建发生在上面的 RENAME COLUMN 之后：若同批次改名，
                // 库中已是新名，必须按 getName() 删除；用 originalName 会报无效列名。
                // 未改名时 getName()==originalName()，行为不变。
                StringBuilder drop = new StringBuilder("ALTER TABLE ")
                        .append(fullName)
                        .append(" DROP COLUMN ")
                        .append(DBUtil.wrap(column.getName(), this.getDialect()))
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
                // 数值↔日期时间跨族变更：达梦在有数据行时不允许直接 MODIFY（-6119），
                // 也不允许 CAST（-6120），只能先 MODIFY 成 VARCHAR 中转，再改成目标类型。
                // 字符↔任意类型在达梦都允许，故该中转在无数据/全 NULL 时同样安全。
                if (((DamengColumn) column).requiresTemporalTypeBridge()) {
                    StringUtil.clear(builder);
                    builder.append("ALTER TABLE ")
                            .append(fullName)
                            .append(" MODIFY ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()))
                            .append(" VARCHAR(255);");
                    this.sqlList.add(builder.toString());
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

        // 达梦 SPATIAL 索引只能建在空间列上。必须在生成任何 DROP INDEX 之前校验：
        // 设计页把普通列的方法改成 SPATIAL 后，若先 DROP 再让数据库拒绝 CREATE，
        // DDL 隐式提交会让旧索引永久丢失。提前抛错可保证保存前状态原样保留。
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

        // 删除索引：仅用户明确删除时才 DROP。
        for (DBIndex index : indexes) {
            // 索引删除用独立DROP INDEX语句（达梦不支持 ALTER TABLE DROP INDEX）
            if (DBObjectList.isDeleted(index)) {
                StringBuilder builder = new StringBuilder("DROP INDEX ");
                builder.append(DBUtil.wrap(index.originalName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增索引：CREATE INDEX
        for (DBIndex index : indexes) {
            if (DBObjectList.isCreated(index)) {
                this.sqlList.add(this.indexCreateSql(index, tableFullName, false));
            }
        }

        // 修改索引：纯改名用 ALTER INDEX ... RENAME TO 原地修改，避免同列列表重复；
        // 其余定义变更继续用 CREATE OR REPLACE INDEX 原子替换，避免 DDL 隐式提交下先删后建丢旧索引。
        // 改名且定义同时变化时，仍是新名 REPLACE 建成后再 DROP 旧名。
        for (DBIndex index : indexes) {
            if (DBObjectList.isChanged(index)) {
                if (this.isPureIndexRename(index)) {
                    this.sqlList.add(this.indexRenameSql(index, param.getSchema()));
                } else {
                    this.sqlList.add(this.indexCreateSql(index, tableFullName, true));
                    if (index.isNameChanged() && StringUtil.isNotBlank(index.originalName())) {
                        StringBuilder drop = new StringBuilder("DROP INDEX ");
                        drop.append(DBUtil.wrap(index.originalName(), this.getDialect())).append(";");
                        this.sqlList.add(drop.toString());
                    }
                }
            }
        }
    }

    /**
     * 是否仅修改索引名称。达梦禁止同一列列表存在多个索引，纯改名必须走 ALTER INDEX RENAME，
     * 不能通过 CREATE OR REPLACE 新名再 DROP 旧名实现。
     *
     * @param index 索引
     * @return 是否仅改名
     */
    private boolean isPureIndexRename(DBIndex index) {
        if (!index.isNameChanged()
                || !StringUtil.isNotBlank(index.originalName())
                || !StringUtil.isNotBlank(index.getName())
                || ShellDamengUtil.isSystemGeneratedIndexName(index.originalName())) {
            return false;
        }
        return !index.isColumnsChanged()
                && !index.isUniqueChanged()
                && !index.isTypeChanged()
                && !index.isMethodChanged()
                && !index.isSeqIndexChanged()
                && !index.isCommentChanged()
                && !index.isDefinitionChanged()
                && !index.isCreateDefinitionChanged()
                && !index.isWhereChanged();
    }

    /**
     * 构造达梦索引改名语句。新名称不带模式名，沿用当前模式。
     *
     * @param index  索引
     * @param schema 模式名
     * @return 改名语句
     */
    private String indexRenameSql(DBIndex index, String schema) {
        return "ALTER INDEX "
                + DBUtil.wrap(schema, index.originalName(), this.getDialect())
                + " RENAME TO "
                + DBUtil.wrap(index.getName(), this.getDialect())
                + ";";
    }

    /**
     * 构造索引的 CREATE（或 CREATE OR REPLACE）语句
     *
     * @param index        索引
     * @param tableFullName 表全名
     * @param replace       是否为 OR REPLACE（修改场景）
     */
    private String indexCreateSql(DBIndex index, String tableFullName, boolean replace) {
        StringBuilder builder = new StringBuilder("CREATE ");
        if (replace) {
            builder.append("OR REPLACE ");
        }
        if (index.isUnique()) {
            builder.append("UNIQUE ");
        }
        // 真库实测达梦不允许 CREATE UNIQUE BITMAP/CLUSTER INDEX。唯一性与这些方法
        // 互斥时保留唯一约束、降级方法前缀（与方法前缀自带尾部空格一致）。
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

        // 真正删除：直接 DROP（用户明确删除，无「失败需保留旧对象」的诉求）
        for (DBForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isDeleted(foreignKey)) {
                String fkName = foreignKey.originalName();
                if (StringUtil.isNotBlank(fkName)) {
                    StringUtil.clear(builder);
                    builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                    builder.append(" DROP CONSTRAINT ")
                            .append(DBUtil.wrap(fkName, this.getDialect()))
                            .append(";");
                    this.sqlList.add(builder.toString());
                }
            }
        }

        // 新增：直接 ADD
        for (DBForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isCreated(foreignKey)) {
                this.sqlList.add(this.foreignKeyAddSql(tableFullName, foreignKey.getName(), foreignKey));
            }
        }

        // 修改：采用「临时名 ADD（数据校验）→ DROP 旧 → RENAME 临时名→目标名」，
        // 让数据校验发生在 DROP 之前，失败时旧外键完好。达梦 DDL 隐式提交、rollback
        // 无法回滚已执行的 DROP，若沿用「先 DROP 旧 → ADD 新」，一旦新外键因数据不满足
        // （如引用列变更遇孤立值）而建失败，旧外键永久丢失（真机验证）。
        //
        // 达梦同列外键唯一：用临时名 ADD 时若 FK 列与原外键相同，会自动移除原外键
        // （真机验证），此时无需也不能再 DROP 旧名；若 FK 列不同则两者共存，需显式 DROP 旧名。
        for (DBForeignKey foreignKey : foreignKeys) {
            if (DBObjectList.isChanged(foreignKey)) {
                String oldName = foreignKey.originalName();
                String tempName = this.tempForeignKeyName(foreignKey.getName());
                StringUtil.clear(builder);
                // 1) 临时名 ADD：数据校验发生在此步，失败则旧外键完好
                builder.append(this.foreignKeyAddSql(tableFullName, tempName, foreignKey));
                this.sqlList.add(builder.toString());
                boolean sameColumns = !foreignKey.isColumnsChanged()
                        && !foreignKey.isReferencedColumnsChanged()
                        && !foreignKey.isReferencedTableChanged();
                // 2) 不同列：临时名与原外键共存，需 DROP 旧名；同列：ADD 已自动移除旧名，跳过
                if (!sameColumns && StringUtil.isNotBlank(oldName)) {
                    StringUtil.clear(builder);
                    builder.append("ALTER TABLE ").append(tableFullName).append(" ")
                            .append(" DROP CONSTRAINT ")
                            .append(DBUtil.wrap(oldName, this.getDialect())).append(";");
                    this.sqlList.add(builder.toString());
                }
                // 3) RENAME 临时名为目标名（临时名一定存在）
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ")
                        .append(" RENAME CONSTRAINT ")
                        .append(DBUtil.wrap(tempName, this.getDialect()))
                        .append(" TO ").append(DBUtil.wrap(foreignKey.getName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 生成修改外键时用于「先建后删」校验的临时约束名，加固定后缀避免与目标名/其他约束重名。
     */
    private String tempForeignKeyName(String name) {
        return name + "__EASYSHELL_VERIFY";
    }

    /**
     * 构造外键的 ADD 语句
     */
    private String foreignKeyAddSql(String tableFullName, String name, DBForeignKey foreignKey) {
        StringBuilder builder = new StringBuilder();
        builder.append("ALTER TABLE ").append(tableFullName).append(" ");
        builder.append(" ADD CONSTRAINT ")
                .append(DBUtil.wrap(name, this.getDialect()))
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
        builder.append(";");
        return builder.toString();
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

        // 删除检查：用户明确删除，直接 DROP（不存在「旧约束被误删」的问题）
        for (DBCheck check : checks) {
            if (DBObjectList.isDeleted(check)) {
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ");
                builder.append("DROP CONSTRAINT ")
                        .append(DBUtil.wrap(check.originalName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
            }
        }

        // 新增检查：无旧约束，直接 ADD
        for (DBCheck check : checks) {
            if (DBObjectList.isCreated(check)) {
                this.sqlList.add(this.checkAddSql(tableFullName, check.getName(), check.getClause()));
            }
        }

        // 修改检查：采用「先建后删」避免检查丢失。
        // 达梦 DDL 隐式提交，rollback 无法回滚已执行的 DROP；若沿用「先 DROP 旧 → ADD 新」，
        // 一旦已有数据不满足新条件，ADD 抛「违反CHECK约束」，旧约束已被永久删除（检查丢失）。
        // 核心：让数据校验（ADD）发生在 DROP 之前，失败时旧约束完好。
        for (DBCheck check : checks) {
            if (DBObjectList.isChanged(check)) {
                String addName;
                boolean renameNeeded = false;
                if (check.isNameChanged()) {
                    // 改名：新旧名不同，直接用新名 ADD（校验数据）→ DROP 旧名，无需 RENAME
                    addName = check.getName();
                } else {
                    // 同名改条件：新名与旧名相同，无法直接 ADD，先用临时名 ADD；
                    // DROP 旧约束后再 RENAME 临时名为目标名（达梦支持 RENAME CONSTRAINT）。
                    addName = this.tempCheckName(check.getName());
                    renameNeeded = true;
                }
                // 1) ADD：数据校验发生在此步，失败则旧约束完好
                this.sqlList.add(this.checkAddSql(tableFullName, addName, check.getClause()));
                // 2) DROP 旧约束
                StringUtil.clear(builder);
                builder.append("ALTER TABLE ").append(tableFullName).append(" ")
                        .append("DROP CONSTRAINT ")
                        .append(DBUtil.wrap(check.originalName(), this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
                // 3) 同名分支：RENAME 临时名为目标名
                if (renameNeeded) {
                    StringUtil.clear(builder);
                    builder.append("ALTER TABLE ").append(tableFullName).append(" ")
                            .append("RENAME CONSTRAINT ")
                            .append(DBUtil.wrap(addName, this.getDialect()))
                            .append(" TO ")
                            .append(DBUtil.wrap(check.getName(), this.getDialect()))
                            .append(";");
                    this.sqlList.add(builder.toString());
                }
            }
        }
    }

    /**
     * 构造检查约束的 ADD 语句
     */
    private String checkAddSql(String tableFullName, String name, String clause) {
        return "ALTER TABLE " + tableFullName + " ADD CONSTRAINT "
                + DBUtil.wrap(name, this.getDialect()) + " CHECK (" + clause + ");";
    }

    /**
     * 生成检查约束的临时名称，用于「先建后删」时先校验数据。
     * 加固定后缀避免与目标名或其他约束重名。
     */
    private String tempCheckName(String name) {
        return name + "__EASYSHELL_VERIFY";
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
