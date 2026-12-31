package cn.oyzh.easyshell.questdb.object;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.view.DBView;

import java.util.Objects;

/**
 * QuestDB 视图。
 * <p>
 * QuestDB 的视图是保存的 SELECT 查询（{@code views().view_sql}），设计页可编辑并回写；
 * QuestDB 不支持直接修改视图，简单单表查询视图的记录写入由基础表承接，复杂查询保持只读。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbView extends DBObject implements DBView, ObjectCopier<QuestdbView>, ObjectComparator<QuestdbView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.QUESTDB;
    }

    /**
     * 构造 QuestdbView 实例
     */
    public QuestdbView() {
    }

    /**
     * 构造 QuestdbView 实例
     *
     * @param name 名称
     */
    public QuestdbView(String name) {
        this.setName(name);
    }

    @Override
    public DBColumns<QuestdbColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    @SuppressWarnings("unchecked")
    public void copy(QuestdbView view) {
        if (view == null) {
            return;
        }
        this.copyView(view);
        DBColumns<QuestdbColumn> columns = (DBColumns<QuestdbColumn>) view.getColumns();
        this.setColumns(columns == null ? null : new DBColumns<>(columns));
    }

    @Override
    public boolean compare(QuestdbView view) {
        return view != null && Objects.equals(view.getName(), this.getName())
                && Objects.equals(view.getDefinition(), this.getDefinition());
    }
}
