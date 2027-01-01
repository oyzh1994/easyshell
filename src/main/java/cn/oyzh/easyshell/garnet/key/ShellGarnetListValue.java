package cn.oyzh.easyshell.garnet.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.garnet.ShellGarnetCacheUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * redis的list值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetListValue implements ShellGarnetKeyValue<List<ShellGarnetListValue.GarnetListRow>> {

    /**
     * 值
     */
    private List<GarnetListRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public GarnetListRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(GarnetListRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<GarnetListRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<GarnetListRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private GarnetListRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellGarnetListValue(List<GarnetListRow> value) {
        this.value = value;
    }

    /**
     * 创建list值
     *
     * @param elements 元素集合
     * @return list值
     */
    public static ShellGarnetListValue valueOf(List<String> elements) {
        List<GarnetListRow> rows = new ArrayList<>(12);
        if (elements != null) {
            int index = 0;
            for (String element : elements) {
                rows.add(new GarnetListRow(index++, element));
            }
        }
        return new ShellGarnetListValue(rows);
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
        if (unSavedValue instanceof GarnetListRow) {
            this.unSavedRow = (GarnetListRow) unSavedValue;
        }
    }

    /**
     * redis的list行
     */
    public static class GarnetListRow implements ShellGarnetKeyRow {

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
        public GarnetListRow(int index, String value) {
            this.index = index;
            this.setValue(value);
        }

        @Override
        public void setValue(String value) {
            ShellGarnetCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        @Override
        public String getValue() {
            return (String) ShellGarnetCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public GarnetListRow clone() {
            return new GarnetListRow(this.index, this.getValue());
        }
    }
}
