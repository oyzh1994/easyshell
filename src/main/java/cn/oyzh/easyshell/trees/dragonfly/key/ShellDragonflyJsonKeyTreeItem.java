package cn.oyzh.easyshell.trees.dragonfly.key;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyJsonValue;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;

import cn.oyzh.fx.plus.information.MessageBox;

/**
 * dragonfly json类型键节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyJsonKeyTreeItem extends ShellDragonflyKeyTreeItem {

    /**
     * 构造json类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellDragonflyJsonKeyTreeItem(ShellDragonflyKey value, ShellDragonflyKeysTreeItem keysItem) {
        super(value, keysItem);
    }

    @Override
    public void saveKeyValue() {
        Object value = this.data();
        try {
            if (value != null) {
                this.setKeyValue(value);
                // 更新值
                if (value instanceof String s) {
                    this.keyValue().setValue(s);
                } else if (value instanceof byte[] bytes) {
                    this.keyValue().setValue(new String(bytes));
                }
                // 清除缓存
                this.clearData();
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyJsonKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void setKeyValue(Object value) {
        if (value instanceof String string) {
            this.client().jsonSet(this.dbIndex(), this.key(), string);
        } else if (value instanceof byte[] bytes) {
            this.client().jsonSet(this.dbIndex(), this.key(), new String(bytes));
        }
    }

    @Override
    public void refreshKeyValue() {
        try {
            String val = this.client().jsonGet(this.dbIndex(), this.key());
            this.value.valueOfJson(val);
            // 清空未保存的数据
            this.clearData();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyJsonKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public Object rawValue() {
        ShellDragonflyJsonValue rawValue = this.value.asJsonValue();
        if (rawValue == null || !rawValue.hasValue()) {
            // 刷新值
            this.refreshKeyValue();
        }
        return this.keyValue().getValue();
    }

    /**
     * 数据是否太大
     *
     * @return 结果
     */
    public boolean isDataTooBig() {
        Object o = this.data();
        if (o instanceof String s) {
            if (s.length() > DATA_MAX) {
                return true;
            }
            return s.lines().anyMatch(l -> l.length() > LINE_MAX);
        }
        if (o instanceof byte[] bytes) {
            if (bytes.length > DATA_MAX) {
                return true;
            }
            return new String(bytes).lines().anyMatch(l -> l.length() > LINE_MAX);
        }
        return false;
    }

    @Override
    public ShellDragonflyJsonValue keyValue() {
        return (ShellDragonflyJsonValue) super.keyValue();
    }

    @Override
    public Object rawData() {
        return this.rawValue();
    }
}
