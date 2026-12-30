package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

import java.util.ArrayList;
import java.util.Objects;

/**
 * Hsqldb 视图。
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 Hsqldb 特有的简单视图更新映射。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbView extends DBObject implements DBView, ObjectCopier<HsqldbView>, ObjectComparator<HsqldbView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.HSQLDB;
    }

    /**
     * 构造HsqldbView实例
     */
    public HsqldbView() {
    }

    /**
     * 构造HsqldbView实例
     *
     * @param name 名称
     */
    public HsqldbView(String name) {
        this.setName(name);
    }

    /**
     * 获取简单视图到基表的更新映射。
     *
     * @return 更新映射，复杂视图返回 null
     */
    public HsqldbViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof HsqldbViewUpdateMapping value ? value : null;
    }

    /**
     * 设置更新映射。只有成功映射到单表的视图才允许编辑。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(HsqldbViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @Override
    public DBColumns<HsqldbColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(HsqldbView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<HsqldbColumn> columns = (DBColumns<HsqldbColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
        this.setUpdateMapping(view.getUpdateMapping());
    }

    @Override
    public boolean compare(HsqldbView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition())
                && view.isUpdatable() == this.isUpdatable();
    }
}
