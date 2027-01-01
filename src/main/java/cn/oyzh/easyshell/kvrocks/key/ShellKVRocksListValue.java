package cn.oyzh.easyshell.kvrocks.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.kvrocks.ShellKVRocksCacheUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * redis的list值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksListValue implements ShellKVRocksKeyValue<List<ShellKVRocksListValue.KVRocksListRow>> {

    /**
     * 值
     */
    private List<KVRocksListRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public KVRocksListRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(KVRocksListRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<KVRocksListRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<KVRocksListRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private KVRocksListRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellKVRocksListValue(List<KVRocksListRow> value) {
        this.value = value;
    }

    /**
     * 创建list值
     *
     * @param elements 元素集合
     * @return list值
     */
    public static ShellKVRocksListValue valueOf(List<String> elements) {
        List<KVRocksListRow> rows = new ArrayList<>(12);
        if (elements != null) {
            int index = 0;
            for (String element : elements) {
                rows.add(new KVRocksListRow(index++, element));
            }
        }
        return new ShellKVRocksListValue(rows);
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
        if (unSavedValue instanceof KVRocksListRow) {
            this.unSavedRow = (KVRocksListRow) unSavedValue;
        }
    }

    /**
     * redis的list行
     */
    public static class KVRocksListRow implements ShellKVRocksKeyRow {

        /**
         * 索引
         */
        private final int index;

        /**
         * 获取索引
         *
         * @return 索引
         */
        public int getIndex() {
            return index;
        }

        /**
         * 构造方法
         *
         * @param index 索引
         * @param value 值
         */
        public KVRocksListRow(int index, String value) {
            this.index = index;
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
        public KVRocksListRow clone() {
            return new KVRocksListRow(this.index, this.getValue());
        }
    }
}
