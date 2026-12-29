package cn.oyzh.easyshell.dolt.object;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.util.dolt.ShellDoltDataUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltNodeUtil;
import cn.oyzh.easyshell.util.dolt.ShellDoltRecordUtil;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;

/**
 * Dolt记录属性
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class DoltRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private DoltRecord record;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public DoltRecordProperty(DoltRecord record, DoltColumn column, Object value, boolean readonly) {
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
            return ShellDoltNodeUtil.getNodeVal(this.node);
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        super.set(newValue);
        if (this.node != null) {
            ShellDoltNodeUtil.setNodeVal(node, newValue);
        }
    }

    @Override
    public Object getValue() {
        if (this.readonly) {
            return ShellDoltRecordUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = ShellDoltRecordUtil.getNode(this, super.get(), this.getColumn());
            TableViewUtil.rowOnCtrlS(this.node);
            TableViewUtil.selectRowOnMouseClicked(this.node);
        }
        return this.node;
    }

    @Override
    public void discard() {
        if (this.isChanged() && this.node != null) {
            ShellDoltNodeUtil.setNodeVal(this.node, super.get());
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
                super.set(ShellDoltNodeUtil.getNodeVal(this.node));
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
        DBColumns<DoltColumn> columns = this.record.getColumns();
        String sql = ShellDoltDataUtil.toInsertSql(columns, this.record, true);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为update语句
     */
    public void vCopyAsUpdateSql() {
        DBColumns<DoltColumn> columns = this.record.getColumns();
        String sql = ShellDoltDataUtil.toUpdateSql(columns, this.record);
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
    public DoltColumn getColumn() {
        return (DoltColumn) super.getColumn();
    }

    /**
     * 设置字段
     *
     * @param column 字段
     */
    public void setColumn(DoltColumn column) {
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
