package cn.oyzh.easyshell.trees.dragonfly.key;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyListValue;

import cn.oyzh.fx.plus.information.MessageBox;

import java.util.List;

/**
 * dragonfly list类型键节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyListKeyTreeItem extends ShellDragonflyRowKeyTreeItem<ShellDragonflyListValue.DragonflyListRow> {

    /**
     * 构造list类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellDragonflyListKeyTreeItem(ShellDragonflyKey value, ShellDragonflyKeysTreeItem keysItem) {
        super(value, keysItem);
    }

    @Override
    public ShellDragonflyListValue.DragonflyListRow data() {
        return (ShellDragonflyListValue.DragonflyListRow) super.data();
    }

    @Override
    public void data(Object data) {
        if (data instanceof ShellDragonflyListValue.DragonflyListRow row) {
            super.data(row.clone());
        } else {
            super.clearData();
        }
    }

    @Override
    public ShellDragonflyListValue.DragonflyListRow unsavedValue() {
        return (ShellDragonflyListValue.DragonflyListRow) super.unsavedValue();
    }

    @Override
    public void saveKeyValue() {
        ShellDragonflyListValue.DragonflyListRow row = this.data();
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
            JulLog.warn("Unexpected error in ShellDragonflyListKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void setKeyValue(Object value) {
        // 更新数据
        if (value instanceof ShellDragonflyListValue.DragonflyListRow row) {
            this.client().lset(this.dbIndex(), this.key(), row.getIndex() - 1, row.getValue());
        }
    }

    @Override
    public boolean deleteRow() {
        try {
            long count = this.client().lrem(this.dbIndex(), this.key(), this.currentRow.getValue());
            if (count > 0) {
                this.rows().remove(this.currentRow);
                return true;
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyListKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
        return false;
    }

    @Override
    public boolean reloadRow() {
        String value = this.client().lindex(this.dbIndex(), this.key(), this.currentRow.getIndex() - 1);
        if (value != null) {
            this.currentRow.setValue(value);
            return true;
        }
        return false;
    }

    @Override
    public void refreshKeyValue() {
        try {
            // 更新数据
            List<String> value = this.client().lrange(this.dbIndex(), this.key());
            this.value.valueOfList(value);
            // 清空未保存的数据
            this.clearData();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyListKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public ShellDragonflyListValue.DragonflyListRow rawValue() {
        return this.currentRow;
    }

    @Override
    public boolean isDataTooBig() {
        Object o = this.data();
        if (o instanceof ShellDragonflyListValue.DragonflyListRow r) {
            String s = r.getValue();
            if (s.length() > DATA_MAX) {
                return true;
            }
            return s.lines().anyMatch(l -> l.length() > LINE_MAX);
        }
        return false;
    }
}
