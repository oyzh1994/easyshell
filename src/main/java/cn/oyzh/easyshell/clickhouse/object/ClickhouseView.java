package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * ClickHouse 视图。
 * <p>
 * ClickHouse 普通视图保存 SELECT 定义，设计页可编辑并回写。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseView extends DBObject implements DBView, ObjectCopier<ClickhouseView>, ObjectComparator<ClickhouseView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.CLICKHOUSE;
    }

    /**
     * 构造 ClickhouseView 实例
     */
    public ClickhouseView() {
    }

    /**
     * 构造 ClickhouseView 实例
     *
     * @param name 名称
     */
    public ClickhouseView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<ClickhouseColumn> newColumns() {
        return new DBColumns<>();
    }

    /**
     * 获取引擎名称
     *
     * @return 引擎名称
     */
    public String getEngine() {
        return this.getDataString("engine");
    }

    /**
     * 设置引擎名称
     *
     * @param engine 引擎名称
     */
    public void setEngine(String engine) {
        this.putData("engine", engine);
    }

    /**
     * 获取简单视图到基表的更新映射
     *
     * @return 更新映射；非简单视图返回 null
     */
    public ClickhouseViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof ClickhouseViewUpdateMapping value ? value : null;
    }

    /**
     * 设置简单视图到基表的更新映射
     * <p>
     * ClickHouse 普通视图不保存数据且不支持视图 DML，只有成功解析出单表基表
     * 映射的简单投影视图才允许编辑记录并写回基表。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(ClickhouseViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @Override
    public void copy(ClickhouseView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        this.setEngine(view.getEngine());
        this.setUpdateMapping(view.getUpdateMapping());
        DBColumns<ClickhouseColumn> columns = (DBColumns<ClickhouseColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(ClickhouseView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
