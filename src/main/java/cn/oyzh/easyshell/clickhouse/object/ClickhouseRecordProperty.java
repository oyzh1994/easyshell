package cn.oyzh.easyshell.clickhouse.object;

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
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseDataUtil;
import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseRecordUtil;
import cn.oyzh.fx.db.util.DBNodeUtil;

/**
 * ClickHouse 记录属性。
 * <p>
 * 与其它方言一致：可编辑时在记录网格中生成编辑节点，读取值时以节点当前值优先；
 * 只读时直接返回规整化后的值。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private ClickhouseRecord record;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public ClickhouseRecordProperty(ClickhouseRecord record, DBColumn column, Object value, boolean readonly) {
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
            return DBNodeUtil.getNodeVal(this.node);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        super.set(newValue);
        if (this.node != null) {
            DBNodeUtil.setNodeVal(this.node, newValue);
        }
    }

    @Override
    public Object getValue() {
        if (this.isReadonly()) {
            return ShellClickhouseDataUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = ShellClickhouseRecordUtil.getNode(this, super.get(), this.getColumn());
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
            DBNodeUtil.setNodeVal(this.node, super.get());
        }
        super.setChanged(false);
    }

    @Override
    public void setChanged(boolean changed) {
        // ClickHouse 记录页的作用域是模式（schema），监听键与 ShellDBRecordTabController 保持一致，
        // 优先取 schema，避免再拼 catalog 名导致监听不到、应用/保存按钮无法启用
        String scope = StringUtil.isNotBlank(this.column.getSchema()) ? this.column.getSchema() : this.column.getDbName();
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
                super.set(DBNodeUtil.getNodeVal(this.node));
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
        String sql = ShellClickhouseDataUtil.toInsertSql(columns, this.record, true);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为 update 语句
     */
    public void vCopyAsUpdateSql() {
        DBColumns<DBColumn> columns = this.record.getColumns();
        String sql = ShellClickhouseDataUtil.toUpdateSql(columns, this.record);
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
