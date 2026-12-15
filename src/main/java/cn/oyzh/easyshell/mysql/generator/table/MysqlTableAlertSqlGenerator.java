package cn.oyzh.easyshell.mysql.generator.table;

import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.easyshell.mysql.object.MysqlColumn;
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
import cn.oyzh.easyshell.mysql.object.MysqlTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * MySQL修改表SQL生成器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlTableAlertSqlGenerator extends DBSqlGenerator {

    public MysqlTableAlertSqlGenerator( ) {
        super(DBDialect.MYSQL);
    }

    /**
     * 变更标志位
     */
    private boolean changeFlag;

    /**
     * 生成SQL片段
     *
     * @param param 修改表参数
     */
    private void _generate(DBTableAlertParam<?> param) {
        this.sqlList.clear();
        this.sqlBuilder.setLength(0);
        String dbName = param.dbName();
        String tableName = param.tableName();
        MysqlTable table = (MysqlTable) param.getTable();
        // 外键删除：独立语句，先于主 ALTER 执行，并且先于被引用字段的变更
        int foreignKeyDropCount = 0;
        if (param.hasForeignKey()) {
            foreignKeyDropCount = this.foreignKeyDropHandle(param);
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
        // 主键
        if (param.primaryKeyChanged()) {
            this.primaryKeyHandle(this.sqlBuilder, param);
        }
        // 索引
        if (param.hasIndex()) {
            this.indexHandle(this.sqlBuilder, param);
        }
        // 外键
        if (param.hasForeignKey()) {
            this.foreignKeyHandle1(this.sqlBuilder, param);
        }
        // 检查
        if (param.hasCheck()) {
            this.checkHandle(this.sqlBuilder, param);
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
        // 表自动递增：MySQL/MariaDB 不接受 AUTO_INCREMENT = null，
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
        // 只有表头没有任何子句时不生成空 ALTER：
        // 删除外键等场景已经完全由独立语句表达，这里再发一条空语句会直接语法错误。
        if (this.sqlBuilder.length() == headerLength) {
            this.sqlBuilder.setLength(0);
        } else {
            this.sqlBuilder.append(";");
        }
        // 表触发器
        if (param.hasTrigger()) {
            this.triggerHandle(param);
        }
        // 主语句插到外键删除语句之后、触发器语句之前：
        // sqlList 的顺序就是执行顺序，避免同名外键先加后删。
        if (StringUtil.isNotEmpty(this.sqlBuilder)) {
            this.sqlList.add(foreignKeyDropCount, this.sqlBuilder.toString().trim());
            this.sqlBuilder.setLength(0);
        }
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改表参数
     * @return SQL列表
     */
    public List<String> generate(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public String generateSingle(DBTableAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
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
            if (DBObjectList.isDeleted(trigger) || DBObjectList.isChanged(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("DROP TRIGGER ")
                        .append(DBUtil.wrap(trigger.originalName(), this.getDialect()))
                        .append(";\n");
                this.sqlList.add(builder.toString());
            }
        }
        for (DBTrigger trigger : triggers) {
            if (DBObjectList.isChanged(trigger) || DBObjectList.isCreated(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("CREATE TRIGGER ")
                        .append(DBUtil.wrap(trigger.getName(), this.getDialect()))
                        .append(" ")
                        .append(trigger.getPolicy())
                        .append(" ON ")
                        .append(DBUtil.wrap(param.tableName(), this.getDialect()))
                        .append(" FOR EACH ROW ")
                        .append(trigger.getDefinition())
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
                if (((MysqlColumn) column).requiresGeneratedColumnRebuild()) {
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
                // 字符串/二进制类型必须带长度，否则会生成 `VARCHAR` 这种非法定义
                // （MySQL 报 syntax error near 'NULL COMMENT ...'），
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
    protected void primaryKeyHandle(StringBuilder builder, DBTableAlertParam<?> param) {
        // if (!builder.toString().endsWith(",")) {
        //     builder.append(",");
        // }
        if (param.isExistPrimaryKey()) {
            builder.append(" DROP PRIMARY KEY,\n");
            this.changeFlag = true;
        }
        List<? extends DBColumn> keyList = param.primaryKeys();
        if (!keyList.isEmpty()) {
            builder.append(" ADD PRIMARY KEY (");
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
            // 删除最后一个字符
            StringUtil.deleteLast(builder, ",");
            builder.append(") USING BTREE,\n");
            this.changeFlag = true;
        }
        // // 删除最后一个字符
        // StringUtil.deleteLast(builder, ",");
    }

    /**
     * 处理索引
     *
     * @param builder 语句
     * @param param   参数
     */
    protected void indexHandle(StringBuilder builder, DBTableAlertParam<?> param) {
        // if(!builder.toString().endsWith(",")){
        //     builder.append(",");
        // }
        DBIndexs<? extends DBIndex> indexes = param.getIndexes();
        // 删除、变更的语句先执行，否则可能异常
        for (DBIndex index : indexes) {
            // 索引删除、变更
            if (DBObjectList.isDeleted(index) || DBObjectList.isChanged(index)) {
                builder.append("DROP INDEX ")
                        .append(DBUtil.wrap(index.originalName(), this.getDialect()))
                        .append(",\n");
                this.changeFlag = true;
            }
        }
        for (DBIndex index : indexes) {
            // 索引新增、变更
            if (DBObjectList.isCreated(index) || DBObjectList.isChanged(index)) {
                // 新增索引
                builder.append(" ADD");
                // 类型名称
                if (index.isUnique()) {
                    builder.append(" UNIQUE");
                }
                if (index.typeName() != null) {
                    builder.append(" ").append(index.typeName());
                }
                builder.append(" INDEX ")
                        .append(DBUtil.wrap(index.getName(), this.getDialect()))
                        .append(" (");
                for (DBIndexColumn column : index.getColumns()) {
                    builder.append(DBUtil.wrap(column.getColumnName(), this.getDialect()));
                    if (column.getSubPart() != null && column.getSubPart() > 0) {
                        builder.append("(").append(column.getSubPart()).append(")");
                    }
                    builder.append(",");
                }
                // 删除最后一个字符
                StringUtil.deleteLast(builder, ",");
                builder.append(") ");
                // 方法名称
                if (index.methodName() != null) {
                    builder.append(" USING ").append(index.methodName());
                }
                if (index.getComment() != null) {
                    builder.append(" COMMENT ").append(DBUtil.wrapData(index.getComment(), this.getDialect()));
                }
                // 拼接,
                builder.append(",\n");
                this.changeFlag = true;
            }
        }
        // // 删除最后一个字符
        // if (builder.toString().endsWith(",")) {
        //     builder.deleteCharAt(builder.length() - 1);
        // }
    }

    /**
     * 添加外键
     *
     * @param builder 语句
     * @param param   参数
     */
    protected void foreignKeyHandle1(StringBuilder builder, DBTableAlertParam<?> param) {
        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
        if (!foreignKeys.hasCreated() && !foreignKeys.hasChanged()) {
            return;
        }
        // if(!builder.toString().endsWith(",")){
        //     builder.append(",");
        // }
        for (DBForeignKey foreignKey : foreignKeys.filterList(DBObjectList.TYPE_CHANGED, DBObjectList.TYPE_CREATED)) {
            // 新增外键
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
            builder.append(",\n");
            this.changeFlag = true;
        }
        // StringUtil.deleteLast(builder, ",");
    }

    /**
     * 删除外键
     *
     * <p>生成独立的 ALTER 语句并直接放进 SQL 列表前部，主语句随后插到它们之后：
     * 同一条 ALTER 里 DROP 后 ADD 同名外键，MySQL 解析阶段仍会报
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
    protected void checkHandle(StringBuilder builder, DBTableAlertParam<?> param) {
        // if (!builder.toString().endsWith(",")) {
        //     builder.append(",");
        // }
        DBChecks<? extends DBCheck> checks = param.getChecks();
        // 删除、变更语句先执行，否则可能异常
        for (DBCheck check : checks) {
            // 检查删除、变更
            if (DBObjectList.isDeleted(check) || DBObjectList.isChanged(check)) {
                builder.append("DROP CONSTRAINT ")
                        .append(DBUtil.wrap(check.originalName(), this.getDialect()))
                        .append(",\n");
                this.changeFlag = true;
            }
        }
        for (DBCheck check : checks) {
            // 检查新增、变更
            if (DBObjectList.isCreated(check) || DBObjectList.isChanged(check)) {
                builder.append(" ADD CONSTRAINT ")
                        .append(DBUtil.wrap(check.getName(), this.getDialect()))
                        .append(" CHECK (")
                        .append(check.getClause())
                        .append(")");
                // 拼接,
                builder.append(",\n");
                this.changeFlag = true;
            }
        }
        // StringUtil.deleteLast(builder, ",");
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改表参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBTableAlertParam<?> param) {
        return new MysqlTableAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBTableAlertParam<?> param) {
        return new MysqlTableAlertSqlGenerator().generateSingle(param);
    }
}
