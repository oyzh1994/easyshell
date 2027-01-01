package cn.oyzh.easyshell.tendis.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.tendis.ShellTendisCacheUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * redis的list值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisListValue implements ShellTendisKeyValue<List<ShellTendisListValue.TendisListRow>> {

    /**
     * 值
     */
    private List<TendisListRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public TendisListRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(TendisListRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<TendisListRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<TendisListRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private TendisListRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellTendisListValue(List<TendisListRow> value) {
        this.value = value;
    }

    /**
     * 创建list值
     *
     * @param elements 元素集合
     * @return list值
     */
    public static ShellTendisListValue valueOf(List<String> elements) {
        List<TendisListRow> rows = new ArrayList<>(12);
        if (elements != null) {
            int index = 0;
            for (String element : elements) {
                rows.add(new TendisListRow(index++, element));
            }
        }
        return new ShellTendisListValue(rows);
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
        if (unSavedValue instanceof TendisListRow) {
            this.unSavedRow = (TendisListRow) unSavedValue;
        }
    }

    /**
     * redis的list行
     */
    public static class TendisListRow implements ShellTendisKeyRow {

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
        public TendisListRow(int index, String value) {
            this.index = index;
            this.setValue(value);
        }

        @Override
        public void setValue(String value) {
            ShellTendisCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        @Override
        public String getValue() {
            return (String) ShellTendisCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public TendisListRow clone() {
            return new TendisListRow(this.index, this.getValue());
        }
    }
}
