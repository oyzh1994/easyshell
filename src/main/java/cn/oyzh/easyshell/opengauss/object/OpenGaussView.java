package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.opengauss.object.OpenGaussColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * OpenGauss视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 OpenGauss 的方言差异。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussView extends DBObject implements DBView, ObjectCopier<OpenGaussView>, ObjectComparator<OpenGaussView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.OPENGAUSS;
    }

    @Override
    public DBColumns<OpenGaussColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(OpenGaussView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
    }

    @Override
    public boolean compare(OpenGaussView view) {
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
