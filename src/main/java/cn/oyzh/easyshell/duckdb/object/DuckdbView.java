package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * DuckDB 视图。
 * <p>
 * Duckdb 的视图即保存的 SELECT 查询（MSysObjects Type=5 + MSysQueries 行），
 * 定义来自查询 SQL，设计页可编辑并回写。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbView extends DBObject implements DBView, ObjectCopier<DuckdbView>, ObjectComparator<DuckdbView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DUCKDB;
    }

    /**
     * 构造 DuckdbView 实例
     */
    public DuckdbView() {
    }

    /**
     * 构造 DuckdbView 实例
     *
     * @param name 名称
     */
    public DuckdbView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<DuckdbColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(DuckdbView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<DuckdbColumn> columns = (DBColumns<DuckdbColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(DuckdbView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
