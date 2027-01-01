package cn.oyzh.easyshell.trees.dragonfly.key;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyStringValue;

import cn.oyzh.fx.plus.information.MessageBox;

/**
 * dragonfly string类型键节点
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyStringKeyTreeItem extends ShellDragonflyKeyTreeItem {

    /**
     * 构造string类型键节点
     *
     * @param value  键对象
     * @param keysItem 键列表节点
     */
    public ShellDragonflyStringKeyTreeItem(ShellDragonflyKey value, ShellDragonflyKeysTreeItem keysItem) {
        super(value, keysItem);
    }

    @Override
    public void saveKeyValue() {
        Object value = this.data();
        try {
            if (value != null) {
                this.setKeyValue(value);
                // 更新值
                this.keyValue().setValue(value);
                // 刷新统计值
                this.flushCount();
                // 清除缓存
                this.clearData();
            }
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyStringKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void setKeyValue(Object value) {
        if (value instanceof String string) {
            this.client().set(this.dbIndex(), this.key(), string);
        } else if (value instanceof byte[] bytes) {
            this.client().set(this.dbIndex(), this.keyBinary(), bytes);
        }
    }

    @Override
    public void refreshKeyValue() {
        try {
            // 原始格式
            if (this.isRawEncoding(true)) {
                byte[] val = this.client().get(this.dbIndex(), this.keyBinary());
                this.value.valueOfBytes(val);
            } else {// 字符串格式
                String val = this.client().get(this.dbIndex(), this.key());
                this.value.valueOfString(val);
            }
            // 刷新统计值
            this.flushCount();
            // 清空未保存的数据
            this.clearData();
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyStringKeyTreeItem.", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public Object rawValue() {
        ShellDragonflyStringValue rawValue = this.value.asStringValue();
        if (rawValue == null || !rawValue.hasValue()) {
            // 刷新值
            this.refreshKeyValue();
            // // 刷新统计值
            // this.flushCount();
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

    /**
     * 是否为HyperLogLog
     *
     * @return 结果
     */
    public boolean isHyLog() {
        ShellDragonflyStringValue stringValue = this.value.asStringValue();
        if (stringValue.getHyLog() == null) {
            this.flushCount();
        }
        return stringValue.isHyLog();
    }

    /**
     * 获取统计值
     *
     * @return 统计值
     */
    public Long count() {
        ShellDragonflyStringValue stringValue = this.value.asStringValue();
        if (stringValue.getCount() == null) {
            this.flushCount();
        }
        return stringValue.getCount();
    }

    /**
     * 刷新统计值
     */
    public void flushCount() {
        ShellDragonflyStringValue stringValue = this.value.asStringValue();
        try {
            stringValue.setCount(this.client().pfcount(this.dbIndex(), this.key()));
            stringValue.setHyLog(true);
        } catch (Exception ex) {
            if (StringUtil.containsAny(ex.getMessage(), "WRONGTYPE Key is not a valid HyperLogLog string value")) {
                stringValue.setHyLog(false);
            } else {
                JulLog.warn("Unexpected error in ShellDragonflyStringKeyTreeItem.", ex);
            }
        }
    }

    @Override
    public ShellDragonflyStringValue keyValue() {
        return (ShellDragonflyStringValue) super.keyValue();
    }

    @Override
    public Object rawData() {
        return this.rawValue();
    }
}
