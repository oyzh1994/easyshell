package cn.oyzh.easyshell.trino.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.util.trino.ShellTrinoDataUtil;
import cn.oyzh.easyshell.util.trino.ShellTrinoRecordUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import javafx.scene.Node;

/**
 * Trino 记录属性。
 * <p>
 * 已存在的记录（append-only）只读；新增记录的字段在记录网格中生成编辑节点。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class TrinoRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private TrinoRecord record;

    /**
     * 是否已锁定只读（新增记录落库后锁定，Trino 非 ACID 表不支持再编辑）
     */
    private boolean locked;

    /**
     * 构造记录属性
     *
     * @param record   记录
     * @param column   字段
     * @param value    值
     * @param readonly 是否只读
     */
    public TrinoRecordProperty(TrinoRecord record, DBColumn column, Object value, boolean readonly) {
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
            return ShellTrinoDataUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.node = ShellTrinoRecordUtil.getNode(this, super.get(), this.getColumn());
            TableViewUtil.rowOnCtrlS(this.node);
            TableViewUtil.selectRowOnMouseClicked(this.node);
        }
        return this.node;
    }

    @Override
    public boolean isReadonly() {
        if (super.isReadonly() || this.locked) {
            return true;
        }
        if (this.column == null) {
            return false;
        }
        return this.getColumn().isGenerated();
    }

    /**
     * 锁定为只读并通知记录表格刷新单元格。
     * <p>
     * 新增记录通过 INSERT 落库后调用：Trino 非 ACID 表不支持行级 UPDATE，
     * 该记录应立即转为只读展示，避免继续保留可编辑单元格状态。
     */
    public void lock() {
        if (!this.locked) {
            this.locked = true;
            this.fireValueChangedEvent();
        }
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
        DBStatusListener listener = DBStatusListenerManager.getListener(this.column.getDbName() + ":" + this.column.getTableName());
        if (listener != null) {
            listener.changed(null, null, null);
        }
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
        String sql = ShellTrinoDataUtil.toInsertSql(columns, this.record, true);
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
