package cn.oyzh.easyshell.opengauss.object;

import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussDataUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussNodeUtil;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussRecordUtil;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;

/**
 * OpenGauss记录属性
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OpenGaussRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private OpenGaussRecord record;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public OpenGaussRecordProperty(OpenGaussRecord record, OpenGaussColumn column, Object value, boolean readonly) {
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
            return ShellOpenGaussNodeUtil.getNodeVal(this.node);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        super.set(newValue);
        if (this.node != null) {
            ShellOpenGaussNodeUtil.setNodeVal(node, newValue);
        }
    }

    @Override
    public Object getValue() {
        if (this.isReadonly()) {
            return ShellOpenGaussRecordUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = ShellOpenGaussRecordUtil.getNode(this, super.getValue(), this.getColumn());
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
            ShellOpenGaussNodeUtil.setNodeVal(this.node, super.get());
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
            filed.setText(BinaryTextFiled.format(filed.getValue(), filed.getScale()));
        }
        this.setToNullFlag = false;
        super.setChanged(changed);
    }

    @Override
    public void updateOriginal() {
        try {
            if (this.isChanged() && this.node != null) {
                super.set(ShellOpenGaussNodeUtil.getNodeVal(this.node));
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
        DBColumns<OpenGaussColumn> columns = this.record.getColumns();
        String sql = ShellOpenGaussDataUtil.toInsertSql(columns, this.record, true);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为update语句
     */
    public void vCopyAsUpdateSql() {
        DBColumns<OpenGaussColumn> columns = this.record.getColumns();
        String sql = ShellOpenGaussDataUtil.toUpdateSql(columns, this.record);
        ClipboardUtil.copy(sql);
    }

   @Override
    public OpenGaussColumn getColumn() {
        return (OpenGaussColumn) super.getColumn();
    }

    /**
     * 设置字段
     *
     * @param column 字段
     */
    public void setColumn(OpenGaussColumn column) {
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
