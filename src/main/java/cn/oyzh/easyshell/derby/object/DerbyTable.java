package cn.oyzh.easyshell.derby.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.object.DBObject;

import java.util.Objects;

/**
 * Derby 表。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTable}，
 * 此类仅保留 Derby 特有的表类型与表级约束，字段、检查和外键由编辑参数独立承载。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class DerbyTable extends DBObject implements DBTable, ObjectCopier<DerbyTable>, ObjectComparator<DerbyTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DERBY;
    }

    /**
     * 构造DerbyTable实例
     */
    public DerbyTable() {
        this.setType("table");
    }

    /**
     * 构造DerbyTable实例
     *
     * @param name 名称
     */
    public DerbyTable(String name) {
        this.setName(name);
        this.setType("table");
    }

    /**
     * 获取表类型。
     *
     * @return 表类型
     */
    public String getType() {
        return this.getDataString("type");
    }

    /**
     * 设置表类型。
     *
     * @param type 表类型
     */
    public void setType(String type) {
        this.putData("type", type);
    }

    /**
     * 获取约束定义。
     *
     * @return 约束定义
     */
    public String getConstraints() {
        return this.getDataString("constraints");
    }

    /**
     * 设置约束定义。
     *
     * @param constraints 约束定义
     */
    public void setConstraints(String constraints) {
        this.putData("constraints", constraints);
    }

    @Override
    public void copy(DerbyTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setType(table.getType());
        this.setConstraints(table.getConstraints());
    }

    @Override
    public boolean compare(DerbyTable table) {
        return table != null && Objects.equals(table.getName(), this.getName())
                && Objects.equals(table.getDefinition(), this.getDefinition())
                && Objects.equals(table.getConstraints(), this.getConstraints());
    }
}
