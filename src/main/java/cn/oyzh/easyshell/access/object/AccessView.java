package cn.oyzh.easyshell.access.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * Microsoft Access 视图。
 * <p>
 * Access 的视图即保存的 SELECT 查询（MSysObjects Type=5 + MSysQueries 行），
 * 定义来自查询 SQL，设计页可编辑并回写。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessView extends DBObject implements DBView, ObjectCopier<AccessView>, ObjectComparator<AccessView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.ACCESS;
    }

    /**
     * 构造 AccessView 实例
     */
    public AccessView() {
    }

    /**
     * 构造 AccessView 实例
     *
     * @param name 名称
     */
    public AccessView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<AccessColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(AccessView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<AccessColumn> columns = (DBColumns<AccessColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(AccessView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
