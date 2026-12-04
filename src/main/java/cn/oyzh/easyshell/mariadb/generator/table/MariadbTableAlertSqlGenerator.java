package cn.oyzh.easyshell.mariadb.generator.table;

import cn.oyzh.fx.db.param.ShellTableAlertParam;
import cn.oyzh.easyshell.mariadb.column.MariadbColumn;
import cn.oyzh.fx.db.DBCheck;
import cn.oyzh.fx.db.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.DBForeignKeys;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBIndexs;
import cn.oyzh.fx.db.DBTrigger;
import cn.oyzh.fx.db.DBTriggers;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.mariadb.table.MariadbTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBIndexColumn;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.object.DBObjects;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * MariaDB修改表SQL生成器
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class MariadbTableAlertSqlGenerator extends DBSqlGenerator {

    /**
     * 变更标志位
     */
    private boolean changeFlag;

    /**
     * 生成SQL片段
     *
     * @param param 修改表参数
     */
    private void _generate(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        this.sqlList = new ArrayList<>();
        this.sqlBuilder = new StringBuilder();
        String dbName = param.dbName();
        String tableName = param.tableName();
        MariadbTable table = (MariadbTable) param.getTable();
        if (param.hasForeignKey()) {
            this.foreignKeyHandle2(param);
        }
        this.sqlBuilder.append("ALTER TABLE ")
                .append(DBUtil.wrap(dbName, tableName, DBDialect.MARIADB))
                .append("\n");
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
        // 删除最后一个字符
        if (this.changeFlag) {
            StringUtil.deleteLast(this.sqlBuilder, ",");
            this.changeFlag = false;
        }
        // 表字符集
        if (table.hasCharset()) {
            this.sqlBuilder.append(" CHARACTER SET = ").append(table.getCharset()).append(",");
            this.changeFlag = true;
        }
        // 表排序
        if (table.hasCollation()) {
            this.sqlBuilder.append(" COLLATE = ").append(table.getCollation()).append(",");
            this.changeFlag = true;
        }
        // 表引擎
        if (table.hasEngine()) {
            this.sqlBuilder.append(" ENGINE = ").append(table.getEngine()).append(",");
            this.changeFlag = true;
        }
        // 表注释
        if (table.hasComment()) {
            this.sqlBuilder.append(" COMMENT = ").append(DBUtil.wrapData(table.getComment(), DBDialect.MARIADB)).append(",");
            this.changeFlag = true;
        }
        // 行格式
        if (table.hasRowFormat()) {
            this.sqlBuilder.append(" ROW_FORMAT = ").append(table.getRowFormat()).append(",");
            this.changeFlag = true;
        }
        // 表自动递增
        if (table.hasAutoIncrement()) {
            this.sqlBuilder.append(" AUTO_INCREMENT = ").append(table.getAutoIncrement()).append(",");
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
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改表参数
     * @return SQL列表
     */
    public List<String> generate(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public String generateSingle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 触发器处理
     *
     * @param param 参数
     */
    protected void triggerHandle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        DBTriggers<? extends DBTrigger> triggers = param.getTriggers();
        // 删除、变更的语句先执行，否则可能异常
        for (DBTrigger trigger : triggers) {
            if (DBObjectList.isDeleted(trigger) || DBObjectList.isChanged(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("DROP TRIGGER ")
                        .append(DBUtil.wrap(trigger.originalName(), DBDialect.MARIADB))
                        .append(";\n");
                this.sqlList.add(builder.toString());
            }
        }
        for (DBTrigger trigger : triggers) {
            if (DBObjectList.isChanged(trigger) || DBObjectList.isCreated(trigger)) {
                StringBuilder builder = new StringBuilder();
                builder.append("CREATE TRIGGER ")
                        .append(DBUtil.wrap(trigger.getName(), DBDialect.MARIADB))
                        .append(" ")
                        .append(trigger.getPolicy())
                        .append(" ON ")
                        .append(DBUtil.wrap(param.tableName(), DBDialect.MARIADB))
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
    protected void columnHandle(StringBuilder builder, ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        // 删除语句先执行，否则可能异常
        for (DBColumn column : param.getColumns()) {
            // 删除字段
            if (DBObjectList.isDeleted(column)) {
                builder.append(" DROP COLUMN ")
                        .append(DBUtil.wrap(column.getName(), DBDialect.MARIADB))
                        .append(",\n");
                this.changeFlag = true;
            }
        }
        for (DBColumn column : param.getColumns()) {
            // 修改或者新增字段
            if (DBObjectList.isChanged(column) || DBObjectList.isCreated(column)) {
                if (((MariadbColumn) column).requiresGeneratedColumnRebuild()) {
                    builder.append(" DROP COLUMN ")
                            .append(DBUtil.wrap(StringUtil.blankToDefault(
                                    column.originalName(), column.getName()), DBDialect.MARIADB))
                            .append(",\n ADD COLUMN ")
                            .append(DBUtil.wrap(column.getName(), DBDialect.MARIADB));
                } else if (column.isCreated()) {
                    builder.append(" ADD COLUMN ")
                            .append(DBUtil.wrap(column.getName(), DBDialect.MARIADB));
                } else if (column.isNameChanged()) {
                    builder.append(" CHANGE COLUMN ")
                            .append(DBUtil.wrap(column.originalName(), DBDialect.MARIADB))
                            .append(" ")
                            .append(DBUtil.wrap(column.getName(), DBDialect.MARIADB));
                } else {
                    builder.append(" MODIFY COLUMN ")
                            .append(DBUtil.wrap(column.getName(), DBDialect.MARIADB));
                }
                // 字段类型
                builder.append(" ").append(column.getType());

                // 字段长度
                if (column.supportSize() && column.getSize() != null) {
                    builder.append("(").append(column.getSize());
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
                    builder.append(" COMMENT ").append(DBUtil.wrapData(column.getComment(), DBDialect.MARIADB));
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
    private void columnPositionHandle(StringBuilder builder, ShellTableAlertParam<?, ?, ?, ?, ?, ?> param, DBColumn column) {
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
            builder.append(" AFTER ").append(DBUtil.wrap(previous.getName(), DBDialect.MARIADB));
        }
    }

    /**
     * 主键处理
     *
     * @param builder 语句
     * @param param   参数
     */
    protected void primaryKeyHandle(StringBuilder builder, ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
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
                builder.append(DBUtil.wrap(column.getName(), DBDialect.MARIADB));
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
    protected void indexHandle(StringBuilder builder, ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        // if(!builder.toString().endsWith(",")){
        //     builder.append(",");
        // }
        DBIndexs<? extends DBIndex> indexes = param.getIndexes();
        // 删除、变更的语句先执行，否则可能异常
        for (DBIndex index : indexes) {
            // 索引删除、变更
            if (DBObjectList.isDeleted(index) || DBObjectList.isChanged(index)) {
                builder.append("DROP INDEX ")
                        .append(DBUtil.wrap(index.originalName(), DBDialect.MARIADB))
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
                        .append(DBUtil.wrap(index.getName(), DBDialect.MARIADB))
                        .append(" (");
                for (DBIndexColumn column : index.getColumns()) {
                    builder.append(DBUtil.wrap(column.getColumnName(), DBDialect.MARIADB));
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
                    builder.append(" COMMENT ").append(DBUtil.wrapData(index.getComment(), DBDialect.MARIADB));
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
    protected void foreignKeyHandle1(StringBuilder builder, ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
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
                    .append(DBUtil.wrap(foreignKey.getName(), DBDialect.MARIADB))
                    .append(" FOREIGN KEY (");
            for (String column : foreignKey.getColumns()) {
                builder.append(DBUtil.wrap(column, DBDialect.MARIADB)).append(",");
            }
            StringUtil.deleteLast(builder, ",");
            builder.append(")")
                    .append(" REFERENCES ")
                    .append(DBUtil.wrap(foreignKey.getReferencedDatabase(), foreignKey.getReferencedTable(), DBDialect.MARIADB))
                    .append(" (");
            for (String column : foreignKey.getReferencedColumns()) {
                builder.append(DBUtil.wrap(column, DBDialect.MARIADB)).append(",");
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
     * @param param 参数
     */
    protected void foreignKeyHandle2(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        DBForeignKeys<? extends DBForeignKey> foreignKeys = param.getForeignKeys();
        if (!foreignKeys.hasChanged() && !foreignKeys.hasDeleted()) {
            return;
        }
        StringBuilder builder = new StringBuilder();
        builder.append("ALTER TABLE ")
                .append(DBUtil.wrap(param.dbName(), param.tableName(), DBDialect.MARIADB));
        builder.append("\n");
        for (DBForeignKey foreignKey : foreignKeys.filterList(DBObjectList.TYPE_DELETED, DBObjectList.TYPE_CHANGED)) {
            String fkName = foreignKey.originalName();
            // 名称为null是临时数据
            if (StringUtil.isNotBlank(fkName)) {
                builder.append(" DROP FOREIGN KEY ")
                        .append(DBUtil.wrap(foreignKey.originalName(), DBDialect.MARIADB))
                        .append(",\n");
            }
        }
        StringUtil.deleteLast(builder, ",");
        builder.append(";");
        this.sqlList.add(builder.toString());
    }

    /**
     * 检查约束处理
     *
     * @param builder 语句
     * @param param   修改表参数
     */
    protected void checkHandle(StringBuilder builder, ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        // if (!builder.toString().endsWith(",")) {
        //     builder.append(",");
        // }
        DBChecks<? extends DBCheck> checks = param.getChecks();
        // 删除、变更语句先执行，否则可能异常
        for (DBCheck check : checks) {
            // 检查删除、变更
            if (DBObjectList.isDeleted(check) || DBObjectList.isChanged(check)) {
                builder.append("DROP CONSTRAINT ")
                        .append(DBUtil.wrap(check.originalName(), DBDialect.MARIADB))
                        .append(",\n");
                this.changeFlag = true;
            }
        }
        for (DBCheck check : checks) {
            // 检查新增、变更
            if (DBObjectList.isCreated(check) || DBObjectList.isChanged(check)) {
                builder.append(" ADD CONSTRAINT ")
                        .append(DBUtil.wrap(check.getName(), DBDialect.MARIADB))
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
    public static List<String> generateSql(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        return new MariadbTableAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改表参数
     * @return SQL语句
     */
    public static String generateSqlSingle(ShellTableAlertParam<?, ?, ?, ?, ?, ?> param) {
        return new MariadbTableAlertSqlGenerator().generateSingle(param);
    }
}
