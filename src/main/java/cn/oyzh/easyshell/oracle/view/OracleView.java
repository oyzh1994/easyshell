package cn.oyzh.easyshell.oracle.view;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.column.OracleColumns;
import cn.oyzh.fx.db.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Oracle视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 Oracle 的方言差异。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleView extends DBObject implements DBView, ObjectCopier<OracleView>, ObjectComparator<OracleView> {

    @Override
    public OracleColumns newColumns() {
        return new OracleColumns();
    }

    @Override
    public void copy(OracleView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
    }

    @Override
    public boolean compare(OracleView view) {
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
