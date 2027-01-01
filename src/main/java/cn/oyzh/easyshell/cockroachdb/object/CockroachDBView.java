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

    /**
     * 获取简单视图到基表的更新映射
     *
     * @return 更新映射；非简单视图返回 null
     */
    public CockroachDBViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof CockroachDBViewUpdateMapping value ? value : null;
    }

    /**
     * 设置简单视图到基表的更新映射
     * <p>
     * CockroachDB 视图不可直接执行 INSERT/UPDATE/DELETE，只有成功解析出单表基表
     * 映射的简单投影视图才允许编辑记录并写回基表。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(CockroachDBViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void copy(CockroachDBView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        this.setUpdateMapping(view.getUpdateMapping());
        DBColumns<CockroachDBColumn> columns = (DBColumns<CockroachDBColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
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
