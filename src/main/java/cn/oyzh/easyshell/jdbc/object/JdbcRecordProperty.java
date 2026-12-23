package cn.oyzh.easyshell.jdbc.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;

/**
 * 通用 JDBC 记录属性。
 * <p>
 * 与其它方言一致：可编辑时在记录网格中生成编辑节点，读取值时以节点当前值优先；
 * 只读时直接返回规整化后的值。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class JdbcRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private JdbcRecord record;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public JdbcRecordProperty(JdbcRecord record, DBColumn column, Object value, boolean readonly) {
        super(value);
        this.column = column;
        this.record = record;
        if (!readonly) {
            this.original = value;
        }
        this.readonly = readonly;
    }

    @Override
    public Object get() {
        if (this.isReadonly() || !this.isChanged() || this.node == null) {
            return super.get();
        }
        if (this.setToNullFlag) {
            return null;
        }
        try {
            return cn.oyzh.fx.db.util.DBNodeUtil.getNodeVal(this.node);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        super.set(newValue);
        if (this.node != null) {
            cn.oyzh.fx.db.util.DBNodeUtil.setNodeVal(this.node, newValue);
        }
    }

    @Override
    public Object getValue() {
        if (this.isReadonly()) {
            return cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = cn.oyzh.easyshell.util.jdbc.ShellJdbcRecordUtil.getNode(this, super.get(), this.getColumn());
            TableViewUtil.rowOnCtrlS(this.node);
            TableViewUtil.selectRowOnMouseClicked(this.node);
        }
        return this.node;
    }

    @Override
    public boolean isReadonly() {
        return super.isReadonly() || (this.column != null && this.getColumn().isGenerated());
    }

    @Override
    public void discard() {
        if (this.isChanged() && this.node != null) {
            cn.oyzh.fx.db.util.DBNodeUtil.setNodeVal(this.node, super.get());
        }
        super.setChanged(false);
    }

    @Override
    public void setChanged(boolean changed) {
        // 记录页控制器按「scope:表名」注册监听器，有独立模式节点的方言（Kingbase、PostgreSQL、
        // DB2 等）scope 是模式名，而字段的 dbName 是库名，用它拼键会查不到监听器：单元格改完
        // apply 与 Ctrl+S 一直是禁用状态。与 PG/SQLServer/DB2/达梦/Oracle/H2 保持一致，
        // 优先用 schema，空值（无模式方言如 MySQL/SQLite）回退库名。
        String scope = this.column.getSchema();
        if (StringUtil.isBlank(scope)) {
            scope = this.column.getDbName();
        }
        DBStatusListener listener = DBStatusListenerManager.getListener(scope + ":" + this.column.getTableName());
        if (listener != null) {
            listener.changed(null, null, null);
        }
        // 重新格式化值
        if (!changed && this.node instanceof BinaryTextFiled filed) {
            filed.setText(BinaryTextFiled.format(filed.getValue(), filed.getScale()));
        }
        this.setToNullFlag = false;
        super.setChanged(changed);
    }

    @Override
    public void updateOriginal() {
        try {
            if (this.isChanged() && this.node != null) {
                super.set(cn.oyzh.fx.db.util.DBNodeUtil.getNodeVal(this.node));
            }
            this.original = super.get();
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 复制为 insert 语句
     */
    public void vCopyAsInsertSql() {
        DBColumns<DBColumn> columns = this.record.getColumns();
        String sql = cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil.toInsertSql(columns, this.record, true);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为 update 语句
     */
    public void vCopyAsUpdateSql() {
        DBColumns<DBColumn> columns = this.record.getColumns();
        String sql = cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil.toUpdateSql(columns, this.record);
        ClipboardUtil.copy(sql);
    }

    @Override
    public DBColumn getColumn() {
        return (DBColumn) super.getColumn();
    }

    /**
     * 设置字段
     *
     * @param column 字段
     */
    public void setColumn(DBColumn column) {
        this.column = column;
    }

    @Override
    public void destroy() {
        if (this.node != null) {
            this.column = null;
            this.record = null;
            super.destroy();
        }
    }

    /**
     * 判断是否存在值
     *
     * @param value 值
     * @return 结果
     */
    public static boolean isBlankValue(Object value) {
        return value == null || (value instanceof CharSequence text && StringUtil.isBlank(text.toString()));
    }
}
