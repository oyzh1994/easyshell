package cn.oyzh.easyshell.dameng.view;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.column.DamengColumns;
import cn.oyzh.fx.db.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * 达梦视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留达梦的方言差异。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengView extends DBObject implements DBView, ObjectCopier<DamengView>, ObjectComparator<DamengView> {

    @Override
    public DamengColumns newColumns() {
        return new DamengColumns();
    }

    @Override
    public void copy(DamengView view) {
        this.copyView(view);
    }

    @Override
    public boolean compare(DamengView view) {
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
