package cn.oyzh.easyshell.kingbase.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.kingbase.object.KingbaseColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Kingbase视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 Kingbase 的方言差异。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class KingbaseView extends DBObject implements DBView, ObjectCopier<KingbaseView>, ObjectComparator<KingbaseView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.KINGBASE;
    }

    @Override
    public DBColumns<KingbaseColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(KingbaseView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
    }

    @Override
    public boolean compare(KingbaseView view) {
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
