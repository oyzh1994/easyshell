package cn.oyzh.easyshell.sqlserver.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.view.DBView;
import cn.oyzh.fx.db.object.DBObject;

/**
 * SqlServer视图
 *
 * <p>公共字段、状态维护与字段集合逻辑已提升至 {@link DBView}，
 * 此类仅保留 SqlServer 特有的可更新状态初始化标识。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerView extends DBObject implements DBView, ObjectCopier<SqlServerView>, ObjectComparator<SqlServerView> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLSERVER;
    }

    /**
     * 可更新状态是否已初始化
     */
    private boolean updatableInitialized;

    @Override
    public void setUpdatable(boolean updatable) {
        DBView.super.setUpdatable(updatable);
        this.updatableInitialized = true;
    }

    /**
     * 可更新状态是否已初始化
     *
     * @return 结果
     */
    public boolean isUpdatableInitialized() {
        return this.updatableInitialized;
    }

    @Override
    public DBColumns<SqlServerColumn> newColumns() {
        return new DBColumns<>();
    }

    @Override
    public void copy(SqlServerView view) {
        if (view == null) {
            return;
        }
        this.setComment(view.getComment());
        this.setColumns(view.getColumns());
        if (view.isUpdatableInitialized()) {
            this.setUpdatable(view.isUpdatable());
        } else {
            // 未初始化时重置可更新状态，避免沿用旧值
            this.setUpdatable(false);
            this.updatableInitialized = false;
        }
        this.setDefinition(view.getDefinition());
    }

    @Override
    public boolean compare(SqlServerView view) {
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
