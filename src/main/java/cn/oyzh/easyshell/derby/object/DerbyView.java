package cn.oyzh.easyshell.derby.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

import java.util.ArrayList;
import java.util.Objects;

/**
 * Derby 视图。
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 Derby 特有的简单视图更新映射。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class DerbyView extends DBObject implements DBView, ObjectCopier<DerbyView>, ObjectComparator<DerbyView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DERBY;
    }

    /**
     * 构造DerbyView实例
     */
    public DerbyView() {
    }

    /**
     * 构造DerbyView实例
     *
     * @param name 名称
     */
    public DerbyView(String name) {
        this.setName(name);
    }

    /**
     * 获取简单视图到基表的更新映射。
     *
     * @return 更新映射，复杂视图返回 null
     */
    public DerbyViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof DerbyViewUpdateMapping value ? value : null;
    }

    /**
     * 设置更新映射。只有成功映射到单表的视图才允许编辑。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(DerbyViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @Override
    public DBColumns<DerbyColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(DerbyView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<DerbyColumn> columns = (DBColumns<DerbyColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(new ArrayList<>(columns)));
        this.setUpdateMapping(view.getUpdateMapping());
    }

    @Override
    public boolean compare(DerbyView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition())
                && view.isUpdatable() == this.isUpdatable();
    }
}
