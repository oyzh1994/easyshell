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

    @Override
    public void copy(ClickhouseView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<ClickhouseColumn> columns = (DBColumns<ClickhouseColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(ClickhouseView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
