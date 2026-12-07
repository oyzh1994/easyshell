package cn.oyzh.easyshell.sqlite.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

import java.util.Objects;

/**
 * SQLite 视图。
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 SQLite 的方言差异。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteView extends DBObject implements DBView, ObjectCopier<SQLiteView>, ObjectComparator<SQLiteView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLITE;
    }

    /**
     * 构造SQLiteView实例
     */
    public SQLiteView() {
        this.setDbName("main");
    }

    /**
     * 构造SQLiteView实例
     *
     * @param name 名称
     */
    public SQLiteView(String name) {
        this.setName(name);
        this.setDbName("main");
    }

    @Override
    public DBColumns<SQLiteColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(SQLiteView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<SQLiteColumn> columns = (DBColumns<SQLiteColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(SQLiteView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition())
                && view.isUpdatable() == this.isUpdatable();
    }
}
