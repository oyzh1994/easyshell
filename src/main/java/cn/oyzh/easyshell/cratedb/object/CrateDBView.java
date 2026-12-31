package cn.oyzh.easyshell.cratedb.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * CrateDB 视图。
 * <p>
 * CrateDB 的视图即保存的 SELECT 查询（information_schema.views.view_definition），
 * 定义来自查询 SQL，设计页可编辑并回写。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBView extends DBObject implements DBView, ObjectCopier<CrateDBView>, ObjectComparator<CrateDBView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.CRATEDB;
    }

    /**
     * 构造 CrateDBView 实例
     */
    public CrateDBView() {
    }

    /**
     * 构造 CrateDBView 实例
     *
     * @param name 名称
     */
    public CrateDBView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<CrateDBColumn> newColumns() {
        return new DBColumns<>();
    }

    /**
     * 获取简单视图到基表的更新映射
     *
     * @return 更新映射；非简单视图返回 null
     */
    public CrateDBViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof CrateDBViewUpdateMapping value ? value : null;
    }

    /**
     * 设置简单视图到基表的更新映射
     * <p>
     * CrateDB 视图不支持直接执行 INSERT/UPDATE/DELETE，只有成功解析出单表基表
     * 映射的简单投影视图才允许编辑记录并写回基表。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(CrateDBViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @Override
    public void copy(CrateDBView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        this.setUpdateMapping(view.getUpdateMapping());
        DBColumns<CrateDBColumn> columns = (DBColumns<CrateDBColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(CrateDBView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
