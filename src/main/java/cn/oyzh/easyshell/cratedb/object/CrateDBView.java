package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * CrateDB 视图。
 * <p>
 * CrateDB 的视图即保存的 SELECT 查询（information_schema.views.view_definition），
 * 定义来自查询 SQL，设计页可编辑并回写。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBView extends DBObject implements DBView, ObjectCopier<CrateDBView>, ObjectComparator<CrateDBView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.CRATEDB;
    }

    /**
     * 构造 CrateDBView 实例
     */
    public CrateDBView() {
    }

    /**
     * 构造 CrateDBView 实例
     *
     * @param name 名称
     */
    public CrateDBView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<CrateDBColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(CrateDBView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<CrateDBColumn> columns = (DBColumns<CrateDBColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(CrateDBView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
