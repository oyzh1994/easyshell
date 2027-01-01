package cn.oyzh.easyshell.hive.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * Hive 视图。
 * <p>
 * Hive 视图是保存的 SELECT 查询，使用 {@code CREATE OR REPLACE VIEW} / {@code ALTER VIEW} 更新定义；
 * 视图只读，不支持记录写入。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveView extends DBObject implements DBView, ObjectCopier<HiveView>, ObjectComparator<HiveView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.HIVE;
    }

    /**
     * 构造 HiveView 实例
     */
    public HiveView() {
    }

    /**
     * 构造 HiveView 实例
     *
     * @param name 名称
     */
    public HiveView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<HiveColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void copy(HiveView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<HiveColumn> columns = (DBColumns<HiveColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(HiveView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
