package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * CockroachDB视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 CockroachDB 的方言差异。</p>
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBView extends DBObject implements DBView, ObjectCopier<CockroachDBView>, ObjectComparator<CockroachDBView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.COCKROACHDB;
    }

    @Override
    public DBColumns<CockroachDBColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(CockroachDBView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
    }

    @Override
    public boolean compare(CockroachDBView view) {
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
