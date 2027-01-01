package cn.oyzh.easyshell.trees.garnet.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.garnet.key.ShellGarnetKey;
import cn.oyzh.easyshell.garnet.key.ShellGarnetSetValue;

import cn.oyzh.fx.plus.information.MessageBox;

import java.util.Objects;
import java.util.Set;

/**
 * garnet set键树节点
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetSetKeyTreeItem extends ShellGarnetRowKeyTreeItem<ShellGarnetSetValue.GarnetSetRow> {

    /**
     * 构造set类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellGarnetSetKeyTreeItem(ShellGarnetKey value, ShellGarnetKeysTreeItem keysItem) {
        super(value, keysItem);
    }

    @Override
    public ShellGarnetSetValue.GarnetSetRow data() {
        return (ShellGarnetSetValue.GarnetSetRow) super.data();
    }

    @Override
    public void data(Object data) {
        if (data instanceof ShellGarnetSetValue.GarnetSetRow row) {
            super.data(row.clone());
        } else {
            super.clearData();
        }
    }

    @Override
    public ShellGarnetSetValue.GarnetSetRow unsavedValue() {
        return (ShellGarnetSetValue.GarnetSetRow) super.unsavedValue();
    }

    @Override
    public void saveKeyValue() {
        ShellGarnetSetValue.GarnetSetRow row = this.data();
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
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void setKeyValue(Object value) {
        if (value instanceof ShellGarnetSetValue.GarnetSetRow row) {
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
                JulLog.error("Exception caught", ex);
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
            JulLog.error("Exception caught", ex);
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
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public ShellGarnetSetValue.GarnetSetRow rawValue() {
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
        if (o instanceof ShellGarnetSetValue.GarnetSetRow r) {
            String s = r.getValue();
            if (s.length() > DATA_MAX) {
                return true;
            }
            return s.lines().anyMatch(l -> l.length() > LINE_MAX);
        }
        return false;
    }
}
