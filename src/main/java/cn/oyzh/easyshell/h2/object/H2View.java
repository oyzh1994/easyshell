package cn.oyzh.easyshell.h2.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

import java.util.ArrayList;
import java.util.Objects;

/**
 * H2 视图。
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 H2 特有的简单视图更新映射。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class H2View extends DBObject implements DBView, ObjectCopier<H2View>, ObjectComparator<H2View> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.H2;
    }

    /**
     * 构造H2View实例
     */
    public H2View() {
    }

    /**
     * 构造H2View实例
     *
     * @param name 名称
     */
    public H2View(String name) {
        this.setName(name);
    }

    /**
     * 获取简单视图到基表的更新映射。
     *
     * @return 更新映射，复杂视图返回 null
     */
    public H2ViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof H2ViewUpdateMapping value ? value : null;
    }

    /**
     * 设置更新映射。只有成功映射到单表的视图才允许编辑。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(H2ViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @Override
    public DBColumns<H2Column> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(H2View view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<H2Column> columns = (DBColumns<H2Column>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
        this.setUpdateMapping(view.getUpdateMapping());
    }

    @Override
    public boolean compare(H2View view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition())
                && view.isUpdatable() == this.isUpdatable();
    }
}
