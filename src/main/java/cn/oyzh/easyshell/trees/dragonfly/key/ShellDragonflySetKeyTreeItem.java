package cn.oyzh.easyshell.trees.dragonfly.key;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflySetValue;

import cn.oyzh.fx.plus.information.MessageBox;

import java.util.Objects;
import java.util.Set;

/**
 * dragonfly set键树节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflySetKeyTreeItem extends ShellDragonflyRowKeyTreeItem<ShellDragonflySetValue.DragonflySetRow> {

    /**
     * 构造set类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellDragonflySetKeyTreeItem(ShellDragonflyKey value, ShellDragonflyKeysTreeItem keysItem) {
        super(value, keysItem);
    }

    @Override
    public ShellDragonflySetValue.DragonflySetRow data() {
        return (ShellDragonflySetValue.DragonflySetRow) super.data();
    }

    @Override
    public void data(Object data) {
        if (data instanceof ShellDragonflySetValue.DragonflySetRow row) {
            super.data(row.clone());
        } else {
            super.clearData();
        }
    }

    @Override
    public ShellDragonflySetValue.DragonflySetRow unsavedValue() {
        return (ShellDragonflySetValue.DragonflySetRow) super.unsavedValue();
    }

    @Override
    public void saveKeyValue() {
        ShellDragonflySetValue.DragonflySetRow row = this.data();
        try {
            if (row != null) {
                // 更新数据
                this.setKeyValue(row);
                // 更新当前行
                this.currentRow.setValue(row.getValue());
                // 清除数据
                this.clearData();
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflySetKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void setKeyValue(Object value) {
        if (value instanceof ShellDragonflySetValue.DragonflySetRow row) {
            try {
                String rowValue = row.getValue();
                String currentRowValue = this.currentRow.getValue();
                // 删除当前成员
                if (!Objects.equals(rowValue, currentRowValue)) {
                    this.client().srem(this.dbIndex(), this.key(), currentRowValue);
                }
                // 添加成员
                this.client().sadd(this.dbIndex(), this.key(), rowValue);
            } catch (Exception ex) {
                JulLog.warn("Unexpected error in ShellDragonflySetKeyTreeItem.", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    @Override
    public boolean deleteRow() {
        try {
            long count = this.client().srem(this.dbIndex(), this.key(), this.currentRow.getValue());
            if (count > 0) {
                this.rows().remove(this.currentRow);
                return true;
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflySetKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
        return false;
    }

    @Override
    public void refreshKeyValue() {
        try {
            // 更新数据
            Set<String> value = this.client().smembers(this.dbIndex(), this.key());
            this.value.valueOfSet(value);
            // 清空未保存的数据
            this.clearData();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflySetKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public ShellDragonflySetValue.DragonflySetRow rawValue() {
        return this.currentRow;
    }

    @Override
    public boolean checkRowExists() {
        if (this.isDataUnsaved()) {
            String rowValue = this.data().getValue();
            if (!Objects.equals(this.currentRow.getValue(), rowValue)) {
                return this.client().sismember(this.dbIndex(), this.key(), rowValue);
            }
        }
        return false;
    }

    @Override
    public boolean isDataTooBig() {
        Object o = this.data();
        if (o instanceof ShellDragonflySetValue.DragonflySetRow r) {
            String s = r.getValue();
            if (s.length() > DATA_MAX) {
                return true;
            }
            return s.lines().anyMatch(l -> l.length() > LINE_MAX);
        }
        return false;
    }
}
