package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseDataUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseNodeUtil;
import cn.oyzh.easyshell.util.oceanbase.ShellOceanbaseRecordUtil;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;

/**
 * OceanBase记录属性
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private OceanbaseRecord record;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public OceanbaseRecordProperty(OceanbaseRecord record, OceanbaseColumn column, Object value, boolean readonly) {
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
        if (this.readonly || !this.isChanged() || this.node == null) {
            return super.get();
        }
        if (this.setToNullFlag) {
            return null;
        }
        try {
            return ShellOceanbaseNodeUtil.getNodeVal(this.node);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        super.set(newValue);
        if (this.node != null) {
            ShellOceanbaseNodeUtil.setNodeVal(node, newValue);
        }
    }

    @Override
    public Object getValue() {
        if (this.readonly) {
            return ShellOceanbaseRecordUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = ShellOceanbaseRecordUtil.getNode(this, super.get(), this.getColumn());
            TableViewUtil.rowOnCtrlS(this.node);
            TableViewUtil.selectRowOnMouseClicked(this.node);
        }
        return this.node;
    }

    @Override
    public void discard() {
        if (this.isChanged() && this.node != null) {
            ShellOceanbaseNodeUtil.setNodeVal(this.node, super.get());
        }
        super.discard();
    }

    @Override
    public void setChanged(boolean changed) {
        DBStatusListener listener = DBStatusListenerManager.getListener(this.column.getDbName() + ":" + this.column.getTableName());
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
                super.set(ShellOceanbaseNodeUtil.getNodeVal(this.node));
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
        DBColumns<OceanbaseColumn> columns = this.record.getColumns();
        String sql = ShellOceanbaseDataUtil.toInsertSql(columns, this.record, true);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为update语句
     */
    public void vCopyAsUpdateSql() {
        DBColumns<OceanbaseColumn> columns = this.record.getColumns();
        String sql = ShellOceanbaseDataUtil.toUpdateSql(columns, this.record);
        ClipboardUtil.copy(sql);
    }

    // public void vSetToNull() {
    //     if (this.node instanceof TextField textField) {
    //         // 如果内容为空，则直接设置变更
    //         if (StringUtil.isEmpty(textField.getText())) {
    //             this.setChanged(true);
    //         } else {
    //             textField.clear();
    //         }
    //         textField.setPromptText(ShellRecordUtil.nullPromptText());
    //         NodeUtil.unFocus(this.node);
    //     }
    //     this.setToNullFlag = true;
    // }
    //
    // public void vSetToEmptyString() {
    //     if (this.node instanceof TextField textField) {
    //         // 如果内容为空，则直接设置变更
    //         if (StringUtil.isEmpty(textField.getText())) {
    //             this.setChanged(true);
    //         } else {
    //             textField.setText("");
    //         }
    //         textField.setPromptText("");
    //         NodeUtil.unFocus(this.node);
    //     }
    // }

    @Override
    public OceanbaseColumn getColumn() {
        return (OceanbaseColumn) super.getColumn();
    }

    /**
     * 设置字段
     *
     * @param column 字段
     */
    public void setColumn(OceanbaseColumn column) {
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
