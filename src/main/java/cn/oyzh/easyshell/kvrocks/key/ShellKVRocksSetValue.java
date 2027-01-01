package cn.oyzh.easyshell.kvrocks.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * redis的set值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksSetValue implements ShellKVRocksKeyValue<List<ShellKVRocksSetValue.KVRocksSetRow>> {

    /**
     * 值
     */
    private List<KVRocksSetRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public KVRocksSetRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(KVRocksSetRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<KVRocksSetRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<KVRocksSetRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private KVRocksSetRow unSavedRow;

    /**
     * 构造方法
     */
    public ShellKVRocksSetValue() {
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellKVRocksSetValue(List<KVRocksSetRow> value) {
        this.value = value;
    }

    /**
     * 创建set值
     *
     * @param members 成员集合
     * @return set值
     */
    public static ShellKVRocksSetValue valueOf(Set<String> members) {
        List<KVRocksSetRow> rows = new ArrayList<>(12);
        if (members != null) {
            for (String member : members) {
                rows.add(new KVRocksSetRow(member));
            }
        }
        return new ShellKVRocksSetValue(rows);
    }

    @Override
    public boolean hasValue() {
        return CollectionUtil.isNotEmpty(this.value);
    }

    @Override
    public Object getUnSavedValue() {
        return this.unSavedRow;
    }

    @Override
    public void clearUnSavedValue() {
        if (this.unSavedRow != null) {
            this.unSavedRow.setValue(null);
            this.unSavedRow = null;
        }
    }

    @Override
    public boolean hasUnSavedValue() {
        return this.unSavedRow != null && this.unSavedRow.getValue() != null;
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        if (unSavedValue instanceof KVRocksSetRow) {
            this.unSavedRow = (KVRocksSetRow) unSavedValue;
        }
    }

    /**
     * redis的set行
     */
    public static class KVRocksSetRow implements ShellKVRocksKeyRow {

        /**
         * 索引
         */
        private byte index;

        /**
         * 获取索引
         *
         * @return 索引
         */
        public byte getIndex() {
            return index;
        }

        /**
         * 设置索引
         *
         * @param index 索引
         */
        public void setIndex(byte index) {
            this.index = index;
        }

        /**
         * 构造方法
         *
         * @param value 值
         */
        public KVRocksSetRow(String value) {
            this.setValue(value);
        }

        @Override
        public void setValue(String value) {
            ShellKVRocksCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        @Override
        public String getValue() {
            return (String) ShellKVRocksCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public KVRocksSetRow clone() {
            return new KVRocksSetRow(this.getValue());
        }
    }
}
