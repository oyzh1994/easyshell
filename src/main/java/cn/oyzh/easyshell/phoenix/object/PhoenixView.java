package cn.oyzh.easyshell.phoenix.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * Phoenix 视图。
 * <p>
 * Phoenix 的视图即保存的 SELECT 查询（information_schema.views.view_definition），
 * 定义来自查询 SQL，设计页可编辑并回写。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class PhoenixView extends DBObject implements DBView, ObjectCopier<PhoenixView>, ObjectComparator<PhoenixView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.PHOENIX;
    }

    /**
     * 构造 PhoenixView 实例
     */
    public PhoenixView() {
    }

    /**
     * 构造 PhoenixView 实例
     *
     * @param name 名称
     */
    public PhoenixView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<PhoenixColumn> newColumns() {
        return new DBColumns<>();
    }

    /**
     * 获取简单视图到基表的更新映射
     *
     * @return 更新映射；非简单视图返回 null
     */
    public PhoenixViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof PhoenixViewUpdateMapping value ? value : null;
    }

    /**
     * 设置简单视图到基表的更新映射
     * <p>
     * Phoenix 视图不支持直接执行 INSERT/UPDATE/DELETE，只有成功解析出单表基表
     * 映射的简单投影视图才允许编辑记录并写回基表。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(PhoenixViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @Override
    public void copy(PhoenixView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        this.setUpdateMapping(view.getUpdateMapping());
        DBColumns<PhoenixColumn> columns = (DBColumns<PhoenixColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(PhoenixView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
