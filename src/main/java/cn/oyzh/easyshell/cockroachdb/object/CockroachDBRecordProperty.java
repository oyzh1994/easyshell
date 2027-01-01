package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBDataUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBNodeUtil;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBRecordUtil;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;

/**
 * CockroachDB记录属性
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private CockroachDBRecord record;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public CockroachDBRecordProperty(CockroachDBRecord record, CockroachDBColumn column, Object value, boolean readonly) {
        super(value);
        this.column = column;
        this.record = record;
        // this.columns = columns;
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
            return ShellCockroachDBNodeUtil.getNodeVal(this.node);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        super.set(newValue);
        if (this.node != null) {
            ShellCockroachDBNodeUtil.setNodeVal(node, newValue);
        }
    }

    @Override
    public Object getValue() {
        if (this.isReadonly()) {
            return ShellCockroachDBRecordUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = ShellCockroachDBRecordUtil.getNode(this, super.getValue(), this.getColumn());
            TableViewUtil.rowOnCtrlS(this.node);
            TableViewUtil.selectRowOnMouseClicked(this.node);
        }
        return this.node;
    }

    @Override
    public boolean isReadonly() {
        return super.isReadonly() || (this.column != null && this.column.isGenerated());
    }

    @Override
    public void discard() {
        if (this.isChanged() && this.node != null) {
            ShellCockroachDBNodeUtil.setNodeVal(this.node, super.get());
        }
        super.setChanged(false);
    }

    @Override
    public void setChanged(boolean changed) {
        DBStatusListener listener = DBStatusListenerManager.getListener(this.column.getSchema() + ":" + this.column.getTableName());
        if (listener != null) {
            listener.changed(null, null, null);
        }
        // 重新格式化值
        if (!changed && this.node instanceof BinaryTextFiled filed) {
            filed.text(BinaryTextFiled.format(filed.getValue(), filed.getScale()));
        }
        this.setToNullFlag = false;
        super.setChanged(changed);
    }

    @Override
    public void updateOriginal() {
        try {
            if (this.isChanged() && this.node != null) {
                super.set(ShellCockroachDBNodeUtil.getNodeVal(this.node));
                this.original = super.get();
            }
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    /**
     * 复制为insert语句
     */
    public void vCopyAsInsertSql() {
        DBColumns<CockroachDBColumn> columns = this.record.getColumns();
        String sql = ShellCockroachDBDataUtil.toInsertSql(columns, this.record, true);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为update语句
     */
    public void vCopyAsUpdateSql() {
        DBColumns<CockroachDBColumn> columns = this.record.getColumns();
        String sql = ShellCockroachDBDataUtil.toUpdateSql(columns, this.record);
        ClipboardUtil.copy(sql);
    }

   @Override
    public CockroachDBColumn getColumn() {
        return (CockroachDBColumn) super.getColumn();
    }

    /**
     * 设置字段
     *
     * @param column 字段
     */
    public void setColumn(CockroachDBColumn column) {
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
}
