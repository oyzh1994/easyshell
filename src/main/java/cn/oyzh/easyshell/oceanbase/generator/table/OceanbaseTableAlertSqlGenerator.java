package cn.oyzh.easyshell.oceanbase.generator.table;

import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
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
import cn.oyzh.easyshell.oceanbase.object.OceanbaseTable;
import cn.oyzh.easyshell.db.ShellDdlHelper;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * OceanBase修改表SQL生成器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseTableAlertSqlGenerator extends DBTableAlertSqlGenerator {
    public OceanbaseTableAlertSqlGenerator( ) {
        super(DBDialect.OCEANBASE);
    }

    /**
     * 变更标志位
     */
    private boolean changeFlag;

    /**
     * 约束删除语句，必须在普通变更之前执行
     */
    private final List<String> constraintDropSqlList = new ArrayList<>();

    /**
     * 约束新增语句，必须在普通变更之后执行
     */
    private final List<String> constraintAddSqlList = new ArrayList<>();

    /**
     * 索引删除语句，必须在普通变更之前执行
     */
    private final List<String> indexDropSqlList = new ArrayList<>();

    /**
     * 索引新增语句，必须在普通变更之后执行
     */
    private final List<String> indexAddSqlList = new ArrayList<>();

    /**
     * 因索引重建而临时摘除的外键删除语句，必须先于索引删除执行。
     */
    private final List<String> dependencyFkDropSqlList = new ArrayList<>();

    /**
     * 索引重建完成后恢复的外键新增语句。
     */
    private final List<String> dependencyFkAddSqlList = new ArrayList<>();

    /**
     * 生成SQL片段
     *
     * @param param 修改表参数
     */
    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        this.sqlList.clear();
        this.constraintDropSqlList.clear();
        this.constraintAddSqlList.clear();
        this.indexDropSqlList.clear();
        this.indexAddSqlList.clear();
        this.dependencyFkDropSqlList.clear();
        this.dependencyFkAddSqlList.clear();
        this.sqlBuilder.setLength(0);
        String dbName = param.dbName();
        String tableName = param.tableName();
        OceanbaseTable table = (OceanbaseTable) param.getTable();
        // 外键删除：独立语句，先于主 ALTER 执行，并且先于被引用字段的变更
        if (param.hasForeignKey()) {
            this.foreignKeyDropHandle(param);
        }
        // OceanBase 单条 ALTER 只允许一个约束操作，也不能与字段/索引/表选项变更混用：
        // 约束变更统一拆成独立 ALTER，删除放主语句前、新增放主语句后。
        if (param.primaryKeyChanged()) {
            this.primaryKeyHandle(param);
        }
        if (param.hasForeignKey()) {
            this.foreignKeyHandle1(param);
        }
        if (param.hasCheck()) {
            this.checkHandle(param);
        }
        this.sqlBuilder.append("ALTER TABLE ")
                .append(DBUtil.wrap(dbName, tableName, this.getDialect()))
                .append("\n");
        // 表头长度，用于判断后续是否真的追加了变更子句
        int headerLength = this.sqlBuilder.length();
        // 字段
        if (param.columnChanged()) {
            this.columnHandle(this.sqlBuilder, param);
        }
        // 索引
        if (param.hasIndex()) {
            this.indexHandle(this.sqlBuilder, param);
        }
        // 表选项必须与前面的变更子句用逗号分隔：
        // 各子句都以 ",\n" 结尾，所以这里不能提前删掉末尾逗号，
        // 否则会拼出 `CHECK (...)\n COMMENT = 'x'` 这种缺逗号的非法语句。
        // 统一在表选项追加完成后再删除最后一个逗号。
        // 表选项仅在界面值相对数据库加载值发生变更时生成，未变更的加载值不产生 DDL
        // 表字符集
        if (table.isCharsetChanged() && StringUtil.isNotBlank(table.getCharset())) {
            this.sqlBuilder.append(" CHARACTER SET = ").append(table.getCharset()).append(",");
            this.changeFlag = true;
        }
        // 表排序
        if (table.isCollationChanged() && StringUtil.isNotBlank(table.getCollation())) {
            this.sqlBuilder.append(" COLLATE = ").append(table.getCollation()).append(",");
            this.changeFlag = true;
        }
        // 表引擎
        if (table.isEngineChanged() && StringUtil.isNotBlank(table.getEngine())) {
            this.sqlBuilder.append(" ENGINE = ").append(table.getEngine()).append(",");
            this.changeFlag = true;
        }
        // 表注释：界面清空注释会写成 null，SQL 中必须用空字符串才能清除注释
        if (table.isCommentChanged()) {
            String comment = table.getComment();
            this.sqlBuilder.append(" COMMENT = ")
                    .append(DBUtil.wrapData(comment == null ? "" : comment, this.getDialect()))
                    .append(",");
            this.changeFlag = true;
        }
        // 行格式
        if (table.isRowFormatChanged() && StringUtil.isNotBlank(table.getRowFormat())) {
            this.sqlBuilder.append(" ROW_FORMAT = ").append(table.getRowFormat()).append(",");
            this.changeFlag = true;
        }
        // 表自动递增：MySQL/OceanBase 不接受 AUTO_INCREMENT = null，
        // 清空输入框视为未变更，只有有效数字才生成 DDL
        if (table.isAutoIncrementChanged() && table.getAutoIncrement() != null) {
            this.sqlBuilder.append(" AUTO_INCREMENT = ").append(table.getAutoIncrement()).append(",");
            this.changeFlag = true;
        }
        // 删除最后一个字符
        if (this.changeFlag) {
            StringUtil.deleteLast(this.sqlBuilder, ",");
            this.changeFlag = false;
        }
        // 只有表头没有任何子句时不生成空 ALTER
        if (this.sqlBuilder.length() != headerLength) {
            this.sqlBuilder.append(";");
        } else {
            this.sqlBuilder.setLength(0);
        }
        // 外键删除 → 其他约束删除 → 索引删除 → 主语句 → 索引新增 → 外键恢复 → 约束新增
        this.sqlList.addAll(this.dependencyFkDropSqlList);
        this.sqlList.addAll(this.constraintDropSqlList);
        this.sqlList.addAll(this.indexDropSqlList);
        if (StringUtil.isNotEmpty(this.sqlBuilder)) {
            this.sqlList.add(this.sqlBuilder.toString().trim());
            this.sqlBuilder.setLength(0);
        }
        this.sqlList.addAll(this.indexAddSqlList);
        this.sqlList.addAll(this.dependencyFkAddSqlList);
        this.sqlList.addAll(this.constraintAddSqlList);
        // 表触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
    }

    /**
     * 触发器处理
     *
     * @param param 参数
     */
    protected void triggerHandle(DBTableAlertParam<?> param) {
        DBTriggers<? extends DBTrigger> triggers = param.getTriggers();
        // 删除、变更的语句先执行，否则可能异常
        for (DBTrigger trigger : triggers) {
            if (ShellTriggerHelper.isDropRequired(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("DROP TRIGGER ")
                        .append(DBUtil.wrap(trigger.originalName(), this.getDialect()))
                        .append(";\n");
                this.sqlList.add(builder.toString());
            }
        }
        for (DBTrigger trigger : triggers) {
            if (ShellTriggerHelper.isCreateRequired(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("CREATE TRIGGER ")
                        .append(DBUtil.wrap(trigger.getName(), this.getDialect()))
                        .append(" ")
                        .append(trigger.getPolicy())
                        .append(" ON ")
                        .append(DBUtil.wrap(param.tableName(), this.getDialect()))
                        .append(" FOR EACH ROW ")
                        .append(ShellTriggerHelper.normalizeDefinition(trigger, trigger.getDefinition()))
                        .append(";\n");
                this.sqlList.add(builder.toString());
            }
        }
    }

    /**
     * 字段处理
     *
     * @param builder 语句
     * @param param   参数
     */
    protected void columnHandle(StringBuilder builder, DBTableAlertParam<?> param) {
        // 删除语句先执行，否则可能异常。
        // 同批次改名后立即删除时库中仍是原名，按 originalName 删除；未保存的新名不得进入 DDL。
        for (DBColumn column : param.getColumns()) {
            // 删除字段
            if (DBObjectList.isDeleted(column)) {
                String dropName = StringUtil.blankToDefault(column.originalName(), column.getName());
                builder.append(" DROP COLUMN ")
                        .append(DBUtil.wrap(dropName, this.getDialect()))
                        .append(",\n");
                this.changeFlag = true;
            }
        }
        for (DBColumn column : param.getColumns()) {
            // 修改或者新增字段
            if (DBObjectList.isChanged(column) || DBObjectList.isCreated(column)) {
                if (((OceanbaseColumn) column).requiresGeneratedColumnRebuild()) {
                    builder.append(" DROP COLUMN ")
                            .append(DBUtil.wrap(StringUtil.blankToDefault(
                                    column.originalName(), column.getName()), this.getDialect()))
                            .append(",\n ADD COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()));
                } else if (column.isCreated()) {
                    builder.append(" ADD COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()));
                } else if (column.isNameChanged()) {
                    builder.append(" CHANGE COLUMN ")
                            .append(DBUtil.wrap(column.originalName(), this.getDialect()))
                            .append(" ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()));
                } else {
                    builder.append(" MODIFY COLUMN ")
                            .append(DBUtil.wrap(column.getName(), this.getDialect()));
                }
                // 字段类型
                builder.append(" ").append(column.getType());

                // 字段长度
                // 字符串/二进制类型必须带长度，否则会生成 `VARCHAR` 这种非法定义，
                // 与建表生成器保持一致：未填长度时回退推荐长度。
                Integer size = column.getSize();
                if (size == null && column.supportSize()
                        && (column.supportString() || column.supportBinary())) {
                    size = column.suggestSize();
                }
                if (column.supportSize() && size != null) {
                    builder.append("(").append(size);
                    // 小数位
                    if (column.supportDigits() && column.getDigits() != null) {
                        builder.append(",").append(column.getDigits());
                    }
                    builder.append(")");
                } else if (column.supportValue() && column.getValue() != null) {// 值
                    builder.append("(").append(column.getValue()).append(")");
                }

                // 无符号
                if (column.supportUnsigned() && column.isUnsigned()) {
                    builder.append(" UNSIGNED ");
                }

                // 填充零
                if (column.supportZeroFill() && column.isZeroFill()) {
                    builder.append(" ZEROFILL ");
                }

                // 字符集及排序
                if (column.supportCharset()) {
                    if (StringUtil.isNotBlank(column.getCharset())) {
                        builder.append(" CHARACTER SET ").append(column.getCharset());
                    }
                    if (StringUtil.isNotBlank(column.getCollation())) {
                        builder.append(" COLLATE ").append(column.getCollation());
                    }
                }

                if (column.isGenerated()) {
                    // 生成列
                    builder.append(" GENERATED ALWAYS AS (")
                            .append(column.getGeneratedExpression())
                            .append(") ")
                            .append(StringUtil.blankToDefault(column.getGeneratedStorage(), "VIRTUAL"));
                    if (!column.isNullable()) {
                        builder.append(" NOT NULL");
                    }
                } else {
                    // 默认值
                    if (column.supportDefaultValue() && column.getDefaultValueFix() != null) {
                        builder.append(" DEFAULT ").append((column.getDefaultValueFix()));
                    }

                    // 可为null
                    if (column.isNullable()) {
                        builder.append(" NULL");
                    } else {
                        builder.append(" NOT NULL");
                    }

                    // 根据时间戳更新
                    if (column.supportTimestamp() && column.isUpdateOnCurrentTimestamp()) {
                        builder.append(" ON UPDATE CURRENT_TIMESTAMP(0)");
                    }

                    // 自动递增
                    if (column.supportAutoIncrement() && column.isAutoIncrement()) {
                        builder.append(" AUTO_INCREMENT ");
                    }
                }

                // 注释
                if (column.hasComment()) {
                    builder.append(" COMMENT ").append(DBUtil.wrapData(column.getComment(), this.getDialect()));
                }
                this.columnPositionHandle(builder, param, column);
                builder.append(",\n");
                this.changeFlag = true;
            }
        }
        // // 删除最后一个字符
        // StringUtil.deleteLast(builder, ",");
    }

    /**
     * 保持字段原有位置。
     *
     * @param builder 语句
     * @param param   参数
     * @param column  字段
     */
    private void columnPositionHandle(StringBuilder builder, DBTableAlertParam<?> param, DBColumn column) {
        Integer position = column.getPosition();
        if (position == null) {
            return;
        }
        if (position == 0) {
            builder.append(" FIRST");
            return;
        }
        DBColumn previous = null;
        for (DBColumn candidate : param.getColumns()) {
            if (candidate == column || DBObjectList.isDeleted(candidate)
                    || candidate.getPosition() == null
                    || candidate.getPosition() >= position) {
                continue;
            }
            if (previous == null || candidate.getPosition() > previous.getPosition()) {
                previous = candidate;
            }
        }
        if (previous != null) {
            builder.append(" AFTER ").append(DBUtil.wrap(previous.getName(), this.getDialect()));
        }
    }

    /**
     * 主键处理
     *
     * @param builder 语句
     * @param param   参数
     */
    protected void primaryKeyHandle(DBTableAlertParam<?> param) {
        String table = DBUtil.wrap(param.dbName(), param.tableName(), this.getDialect());
        if (param.isExistPrimaryKey()) {
            this.constraintDropSqlList.add("ALTER TABLE " + table + "\n DROP PRIMARY KEY;");
        }
        List<? extends DBColumn> keyList = param.primaryKeys();
        if (!keyList.isEmpty()) {
            StringBuilder builder = new StringBuilder();
            builder.append("ALTER TABLE ").append(table).append("\n ADD PRIMARY KEY (");
            for (DBColumn column : keyList) {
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
            builder.append(") USING BTREE;");
            this.constraintAddSqlList.add(builder.toString());
        }
    }

    /**
     * 处理索引
     *
     * @param builder 语句
     * @param param   参数
     */
    protected void indexHandle(StringBuilder builder, DBTableAlertParam<?> param) {
        // OceanBase 不允许同一条 ALTER 中同时 DROP INDEX 和 ADD INDEX（高风险操作），
        // 因此索引删除与新增必须各自生成独立 ALTER，删除放主语句前、新增放主语句后。
        DBIndexs<? extends DBIndex> indexes = param.getIndexes();
        String table = DBUtil.wrap(param.dbName(), param.tableName(), this.getDialect());
        // 被外键用作本地列前缀的索引不能直接 DROP/CHANGE。外键本身未变更时，
        // 先临时摘除并在新索引建立后按原定义恢复。
        List<DBForeignKey> temporaryForeignKeys =
                ShellDdlHelper.foreignKeysBlockingIndexDrops(param.getForeignKeys(), indexes);
        for (DBForeignKey foreignKey : temporaryForeignKeys) {
            String fkName = StringUtil.blankToDefault(foreignKey.originalName(), foreignKey.getName());
            this.dependencyFkDropSqlList.add("ALTER TABLE " + table + "\n DROP FOREIGN KEY "
                    + DBUtil.wrap(fkName, this.getDialect()) + ";");
            this.dependencyFkAddSqlList.add(ShellDdlHelper.foreignKeyAddSql(
                    param.getSchema(), param.tableName(), foreignKey, this.getDialect(), true));
        }
        for (DBIndex index : indexes) {
            // 索引删除、变更：先按原名删除
            if (DBObjectList.isDeleted(index) || DBObjectList.isChanged(index)) {
                String dropName = StringUtil.blankToDefault(index.originalName(), index.getName());
                this.indexDropSqlList.add("ALTER TABLE " + table + "\n DROP INDEX "
                        + DBUtil.wrap(dropName, this.getDialect()) + ";");
            }
        }
        for (DBIndex index : indexes) {
            // 索引新增、变更：删除完成后再按新定义新增
            if (DBObjectList.isCreated(index) || DBObjectList.isChanged(index)) {
                StringBuilder sql = new StringBuilder();
                sql.append("ALTER TABLE ").append(table).append("\n ADD");
                // 类型名称
                if (index.isUnique()) {
                    sql.append(" UNIQUE");
                }
                if (index.typeName() != null) {
                    sql.append(" ").append(index.typeName());
                }
                sql.append(" INDEX ")
                        .append(DBUtil.wrap(index.getName(), this.getDialect()))
                        .append(" (");
                for (DBIndexColumn column : index.getColumns()) {
                    sql.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
                    if (column.getSubPart() != null && column.getSubPart() > 0) {
                        sql.append("(").append(column.getSubPart()).append(")");
                    }
                    sql.append(",");
                }
                StringUtil.deleteLast(sql, ",");
                sql.append(") ");
                // 方法名称
                if (index.methodName() != null) {
                    sql.append(" USING ").append(index.methodName());
                }
                if (index.getComment() != null) {
                    sql.append(" COMMENT ").append(DBUtil.wrapData(index.getComment(), this.getDialect()));
                }
                sql.append(";");
                this.indexAddSqlList.add(sql.toString());
            }
        }
    }

    /**
     * 添加外键
     *
     * @param builder 语句
     * @param param   参数
     */
    protected void foreignKeyHandle1(DBTableAlertParam<?> param) {
        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
        if (!foreignKeys.hasCreated() && !foreignKeys.hasChanged()) {
            return;
        }
        String table = DBUtil.wrap(param.dbName(), param.tableName(), this.getDialect());
        for (DBForeignKey foreignKey : foreignKeys.filterList(DBObjectList.TYPE_CHANGED, DBObjectList.TYPE_CREATED)) {
            StringBuilder builder = new StringBuilder();
            builder.append("ALTER TABLE ").append(table)
                    .append("\n ADD CONSTRAINT ")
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
                    .append(" ON DELETE ").append(ShellDdlHelper.normalizeForeignKeyAction(foreignKey.getDeletePolicy()))
                    .append(" ON UPDATE ").append(ShellDdlHelper.normalizeForeignKeyAction(foreignKey.getUpdatePolicy()))
                    .append(";");
            this.constraintAddSqlList.add(builder.toString());
        }
    }

    /**
     * 删除外键
     *
     * <p>生成独立的 ALTER 语句并直接放进 SQL 列表前部，主语句随后插到它们之后：
     * 同一条 ALTER 里 DROP 后 ADD 同名外键，OceanBase 解析阶段仍会报
     * Duplicate foreign key constraint name。</p>
     *
     * @param param 参数
     * @return 生成的删除语句数量，用于确定主语句在列表中的插入位置
     */
    protected int foreignKeyDropHandle(DBTableAlertParam<?> param) {
        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
        if (!foreignKeys.hasChanged() && !foreignKeys.hasDeleted()) {
            return 0;
        }
        int count = 0;
        for (DBForeignKey foreignKey : foreignKeys.filterList(DBObjectList.TYPE_DELETED, DBObjectList.TYPE_CHANGED)) {
            String fkName = foreignKey.originalName();
            // 名称为null是临时数据
            if (StringUtil.isNotBlank(fkName)) {
                StringBuilder builder = new StringBuilder();
                builder.append("ALTER TABLE ")
                        .append(DBUtil.wrap(param.dbName(), param.tableName(), this.getDialect()))
                        .append("\n DROP FOREIGN KEY ")
                        .append(DBUtil.wrap(fkName, this.getDialect()))
                        .append(";");
                this.sqlList.add(builder.toString());
                count++;
            }
        }
        return count;
    }

    /**
     * 删除外键（旧实现，独立语句追加到 SQL 列表尾部）
     *
     * <p>已被 {@link #foreignKeyDropHandle(DBTableAlertParam)} 取代。
     * 旧实现把删除语句追加到列表尾部，而主 ALTER 会被置顶，实际执行顺序变成
     * 先 ADD 后 DROP，同名外键必然报 Duplicate foreign key constraint name。</p>
     *
     * @param param 参数
     */
    //    protected void foreignKeyHandle2(DBTableAlertParam<?> param) {
    //        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
    //        if (!foreignKeys.hasChanged() && !foreignKeys.hasDeleted()) {
    //            return;
    //        }
    //        StringBuilder builder = new StringBuilder();
    //        builder.append("ALTER TABLE ")
    //                .append(DBUtil.wrap(param.dbName(), param.tableName(), this.getDialect()));
    //        builder.append("\n");
    //        for (DBForeignKey foreignKey : foreignKeys.filterList(DBObjectList.TYPE_DELETED, DBObjectList.TYPE_CHANGED)) {
    //            String fkName = foreignKey.originalName();
    //            // 名称为null是临时数据
    //            if (StringUtil.isNotBlank(fkName)) {
    //                builder.append(" DROP FOREIGN KEY ")
    //                        .append(DBUtil.wrap(foreignKey.originalName(), this.getDialect()))
    //                        .append(",\n");
    //            }
    //        }
    //        StringUtil.deleteLast(builder, ",");
    //        builder.append(";");
    //        this.sqlList.add(builder.toString());
    //    }

    /**
     * 检查约束处理
     *
     * @param builder 语句
     * @param param   修改表参数
     */
    protected void checkHandle(DBTableAlertParam<?> param) {
        DBChecks<? extends DBCheck> checks = param.getChecks();
        String table = DBUtil.wrap(param.dbName(), param.tableName(), this.getDialect());
        for (DBCheck check : checks) {
            if (DBObjectList.isDeleted(check) || DBObjectList.isChanged(check)) {
                String dropName = StringUtil.blankToDefault(check.originalName(), check.getName());
                this.constraintDropSqlList.add("ALTER TABLE " + table + "\n DROP CONSTRAINT "
                        + DBUtil.wrap(dropName, this.getDialect()) + ";");
            }
        }
        for (DBCheck check : checks) {
            if (DBObjectList.isCreated(check) || DBObjectList.isChanged(check)) {
                this.constraintAddSqlList.add("ALTER TABLE " + table + "\n ADD CONSTRAINT "
                        + DBUtil.wrap(check.getName(), this.getDialect())
                        + " CHECK (" + check.getClause() + ");");
            }
        }
    }
}
