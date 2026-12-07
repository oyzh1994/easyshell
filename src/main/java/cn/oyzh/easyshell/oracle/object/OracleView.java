package cn.oyzh.easyshell.oracle.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.oracle.object.OracleColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Oracle视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 Oracle 的方言差异。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleView extends DBObject implements DBView, ObjectCopier<OracleView>, ObjectComparator<OracleView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.ORACLE;
    }

    @Override
    public DBColumns<OracleColumn> newColumns() {
        return new DBColumns<>();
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
