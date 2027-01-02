package cn.oyzh.easyshell.trino.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * Trino 视图。
 * <p>
 * Trino 视图是保存的 SELECT 查询，使用 {@code CREATE OR REPLACE VIEW} / {@code ALTER VIEW} 更新定义；
 * 视图本身不能直接写入，单表纯字段投影的简单视图通过基表更新映射追加记录，其它视图只读。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TrinoView extends DBObject implements DBView, ObjectCopier<TrinoView>, ObjectComparator<TrinoView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.TRINO;
    }

    /**
     * 构造 TrinoView 实例
     */
    public TrinoView() {
    }

    /**
     * 构造 TrinoView 实例
     *
     * @param name 名称
     */
    public TrinoView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<TrinoColumn> newColumns() {
        return new DBColumns<>();
    }

    /**
     * 获取简单视图到基表的更新映射
     *
     * @return 更新映射；非简单视图返回 null
     */
    public TrinoViewUpdateMapping getUpdateMapping() {
        Object mapping = this.getData("updateMapping");
        return mapping instanceof TrinoViewUpdateMapping value ? value : null;
    }

    /**
     * 设置简单视图到基表的更新映射
     * <p>
     * Trino 视图不能直接执行 INSERT，只有成功解析出单表基表映射的简单投影视图
     * 才允许在记录页追加记录并写回基表。
     *
     * @param updateMapping 更新映射
     */
    public void setUpdateMapping(TrinoViewUpdateMapping updateMapping) {
        this.currentData().put("updateMapping", updateMapping);
        this.setUpdatable(updateMapping != null);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void copy(TrinoView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        this.setUpdateMapping(view.getUpdateMapping());
        DBColumns<TrinoColumn> columns = (DBColumns<TrinoColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(TrinoView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
