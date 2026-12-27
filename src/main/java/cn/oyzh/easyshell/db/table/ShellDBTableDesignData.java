package cn.oyzh.easyshell.db.table;

import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * 表设计页承载的方言无关数据集合。
 * <p>
 * 公共控制器只持有本对象；方言 Target 负责把已有表结构填充进来，
 * H2/SQLite 等需要解析 CREATE TABLE 语句的方言在此放回解析结果。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBTableDesignData {

    /**
     * 表对象
     */
    private DBTable table;

    /**
     * 字段
     */
    private final List<DBColumn> columns = new ArrayList<>();

    /**
     * 索引
     */
    private final List<DBIndex> indexes = new ArrayList<>();

    /**
     * 外键
     */
    private final List<DBForeignKey> foreignKeys = new ArrayList<>();

    /**
     * 触发器
     */
    private final List<DBTrigger> triggers = new ArrayList<>();

    /**
     * 检查约束
     */
    private final List<DBCheck> checks = new ArrayList<>();

    /**
     * 表注释
     */
    private String comment;

    /**
     * 表级约束（H2/SQLite）
     */
    private String constraints;

    /**
     * 获取表。
     *
     * @return 处理结果。
     */
    public DBTable getTable() {
        return table;
    }

    /**
     * 设置表。
     *
     * @param table 表。
     */
    public void setTable(DBTable table) {
        this.table = table;
    }

    /**
     * 获取列列表。
     *
     * @return 处理结果。
     */
    public List<DBColumn> getColumns() {
        return columns;
    }

    /**
     * 获取Indexes。
     *
     * @return 处理结果。
     */
    public List<DBIndex> getIndexes() {
        return indexes;
    }

    /**
     * 获取Foreign键列表。
     *
     * @return 处理结果。
     */
    public List<DBForeignKey> getForeignKeys() {
        return foreignKeys;
    }

    /**
     * 获取Triggers。
     *
     * @return 处理结果。
     */
    public List<DBTrigger> getTriggers() {
        return triggers;
    }

    /**
     * 获取Checks。
     *
     * @return 处理结果。
     */
    public List<DBCheck> getChecks() {
        return checks;
    }

    /**
     * 获取注释。
     *
     * @return 处理结果。
     */
    public String getComment() {
        return comment;
    }

    /**
     * 设置注释。
     *
     * @param comment 注释。
     */
    public void setComment(String comment) {
        this.comment = comment;
    }

    /**
     * 获取Constraints。
     *
     * @return 处理结果。
     */
    public String getConstraints() {
        return constraints;
    }

    /**
     * 设置Constraints。
     *
     * @param constraints 参数 constraints。
     */
    public void setConstraints(String constraints) {
        this.constraints = constraints;
    }
}
