package cn.oyzh.easyshell.tendis.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.tendis.ShellTendisCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * redis的set值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisSetValue implements ShellTendisKeyValue<List<ShellTendisSetValue.TendisSetRow>> {

    /**
     * 值
     */
    private List<TendisSetRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public TendisSetRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(TendisSetRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<TendisSetRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<TendisSetRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private TendisSetRow unSavedRow;

    /**
     * 构造方法
     */
    public ShellTendisSetValue() {
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellTendisSetValue(List<TendisSetRow> value) {
        this.value = value;
    }

    /**
     * 创建set值
     *
     * @param members 成员集合
     * @return set值
     */
    public static ShellTendisSetValue valueOf(Set<String> members) {
        List<TendisSetRow> rows = new ArrayList<>(12);
        if (members != null) {
            for (String member : members) {
                rows.add(new TendisSetRow(member));
            }
        }
        return new ShellTendisSetValue(rows);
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
        if (unSavedValue instanceof TendisSetRow) {
            this.unSavedRow = (TendisSetRow) unSavedValue;
        }
    }

    /**
     * redis的set行
     */
    public static class TendisSetRow implements ShellTendisKeyRow {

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
        public TendisSetRow(String value) {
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
        public TendisSetRow clone() {
            return new TendisSetRow(this.getValue());
        }
    }
}
