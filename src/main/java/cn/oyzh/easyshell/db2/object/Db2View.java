package cn.oyzh.easyshell.db2.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.db2.object.Db2Column;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 Db2 的方言差异。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2View extends DBObject implements DBView, ObjectCopier<Db2View>, ObjectComparator<Db2View> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DB2;
    }

    @Override
    public DBColumns<Db2Column> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(Db2View view) {
        this.copyView(view);
    }

    @Override
    public boolean compare(Db2View view) {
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
