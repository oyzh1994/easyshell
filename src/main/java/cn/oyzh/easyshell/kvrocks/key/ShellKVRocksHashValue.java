package cn.oyzh.easyshell.kvrocks.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * redis的hash值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksHashValue implements ShellKVRocksKeyValue<List<ShellKVRocksHashValue.KVRocksHashRow>> {

    /**
     * 值
     */
    private List<KVRocksHashRow> value;

    /**
     * 未保存的行
     */
    private KVRocksHashRow unSavedRow;

    @Override
    public List<KVRocksHashRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<KVRocksHashRow> value) {
        this.value = value;
    }

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public KVRocksHashRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(KVRocksHashRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellKVRocksHashValue(List<KVRocksHashRow> value) {
        this.value = value;
    }

    /**
     * 创建hash值
     *
     * @param value 键值映射
     * @return hash值
     */
    public static ShellKVRocksHashValue valueOf(Map<String, String> value) {
        List<KVRocksHashRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (Map.Entry<String, String> entry : value.entrySet()) {
                rows.add(new KVRocksHashRow(entry.getKey(), entry.getValue()));
            }
        }
        return new ShellKVRocksHashValue(rows);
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
        if (unSavedValue instanceof KVRocksHashRow) {
            this.unSavedRow = (KVRocksHashRow) unSavedValue;
        }
    }

    /**
     * redis的hash行
     */
    public static class KVRocksHashRow implements ShellKVRocksKeyRow {

        /**
         * 构造方法
         *
         * @param field 字段
         * @param value 值
         */
        public KVRocksHashRow(String field, String value) {
            this.setField(field);
            this.setValue(value);
        }

        /**
         * 设置字段
         *
         * @param field 字段
         */
        public void setField(String field) {
            ShellKVRocksCacheUtil.cacheValue(this.hashCode(), field, "field");
        }

        /**
         * 获取字段
         *
         * @return 字段
         */
        public String getField() {
            return (String) ShellKVRocksCacheUtil.loadValue(this.hashCode(), "field");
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
        public KVRocksHashRow clone() {
            return new KVRocksHashRow(this.getField(), this.getValue());
        }
    }
}
