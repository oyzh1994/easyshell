package cn.oyzh.easyshell.postgresql.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Postgresql视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 Postgresql 的方言差异。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlView extends DBObject implements DBView, ObjectCopier<PostgresqlView>, ObjectComparator<PostgresqlView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.POSTGRESQL;
    }

    @Override
    public DBColumns<PostgresqlColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(PostgresqlView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
    }

    @Override
    public boolean compare(PostgresqlView view) {
        if (view == null) {
            return false;
        }
        if (view == this) {
            return true;
        }
        if (!StringUtil.equals(this.getName(), view.getName())) {
            return false;
        }
        return StringUtil.equals(this.getSchema(), view.getSchema());
    }
}
