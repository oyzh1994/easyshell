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

    public DBTable getTable() {
        return table;
    }

    public void setTable(DBTable table) {
        this.table = table;
    }

    public List<DBColumn> getColumns() {
        return columns;
    }

    public List<DBIndex> getIndexes() {
        return indexes;
    }

    public List<DBForeignKey> getForeignKeys() {
        return foreignKeys;
    }

    public List<DBTrigger> getTriggers() {
        return triggers;
    }

    public List<DBCheck> getChecks() {
        return checks;
    }

    public String getComment() {
        return comment;
    }

    public void setComment(String comment) {
        this.comment = comment;
    }

    public String getConstraints() {
        return constraints;
    }

    public void setConstraints(String constraints) {
        this.constraints = constraints;
    }
}
