package cn.oyzh.easyshell.mongo.record;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.easyshell.util.mongo.ShellMongoDataUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoNodeUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoRecordUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;
import cn.oyzh.fx.db.record.DBRecordProperty;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;

/**
 * mongodb表记录属性
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoRecordProperty extends DBRecordProperty {

    /**
     * 表记录
     */
    private MongoRecord record;

    /**
     * 构造MongoRecordProperty实例
     *
     * @param record 记录
     * @param column 列
     * @param value 值
     * @param readonly 参数
     */
    public MongoRecordProperty(MongoRecord record, MongoColumn column, Object value, boolean readonly) {
        this.column = column;
        this.record = record;
        if (column.is_id()) {
            this.set(ShellMongoRecordUtil.idValue(value));
        } else {
            this.set(value);
        }
        if (!readonly || column.is_id()) {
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
            return ShellMongoNodeUtil.getNodeValue(this.node, this.getColumn());
        } catch (Exception ex) {
            throw new ShellException(ex);
        }
    }

    @Override
    public void set(Object newValue) {
        // 旧数据
        Object oldVal = super.get();
        // 更新数据
        super.set(newValue);
        // 更新original值
        if (this.getColumn().is_id() && this.original == null) {
            this.original = newValue;
        }
        // 变更标志
        if (oldVal != null && oldVal != newValue) {
            this.setChanged(true);
        }
        if (this.node != null) {
            String type = ShellMongoUtil.getType(newValue);
            if (!StringUtil.equalsIgnoreCase(type, this.column.getType())) {
                this.column.setType(type);
                this.refreshNode();
            }
            Object value = this.getColumn().is_id() ? ShellMongoRecordUtil.idValue(newValue) : newValue;
            ShellMongoNodeUtil.setNodeVal(this.node, value);
        }
    }

    @Override
    public Object getValue() {
        if (this.readonly) {
            return ShellMongoRecordUtil.formatValue(super.getValue(), this.getColumn());
        }
        if (this.node == null) {
            this.initNode();
        }
        return this.node;
    }

    /**
     * 刷新节点
     */
    private void refreshNode() {
        this.node = null;
        this.initNode();
    }

    /**
     * 初始化节点
     */
    private void initNode() {
        this.node = ShellMongoRecordUtil.getNode(this, super.get(), this.getColumn());
        TableViewUtil.rowOnCtrlS(this.node);
        TableViewUtil.selectRowOnMouseClicked(this.node);
    }

    @Override
    public void discard() {
        if (this.isChanged() && this.node != null) {
            ShellMongoNodeUtil.setNodeVal(this.node, super.get());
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
            if (this.isChanged() && !this.getColumn().is_id() && this.node != null) {
                super.set(ShellMongoNodeUtil.getNodeValue(this.node, this.getColumn()));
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
        String sql = ShellMongoDataUtil.toInsertScript(this.record);
        ClipboardUtil.copy(sql);
    }

    /**
     * 复制为update语句
     */
    public void vCopyAsUpdateSql() {
        String sql = ShellMongoDataUtil.toUpdateScript(this.record);
        ClipboardUtil.copy(sql);
    }

    @Override
    public MongoColumn getColumn() {
        return (MongoColumn) super.getColumn();
    }

    /**
     * 设置列
     *
     * @param column 列
     */
    public void setColumn(MongoColumn column) {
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
