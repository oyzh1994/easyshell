package cn.oyzh.easyshell.garnet.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.garnet.ShellGarnetCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * redis的set值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetSetValue implements ShellGarnetKeyValue<List<ShellGarnetSetValue.GarnetSetRow>> {

    /**
     * 值
     */
    private List<GarnetSetRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public GarnetSetRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(GarnetSetRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<GarnetSetRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<GarnetSetRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private GarnetSetRow unSavedRow;

    /**
     * 构造方法
     */
    public ShellGarnetSetValue() {
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellGarnetSetValue(List<GarnetSetRow> value) {
        this.value = value;
    }

    /**
     * 创建set值
     *
     * @param members 成员集合
     * @return set值
     */
    public static ShellGarnetSetValue valueOf(Set<String> members) {
        List<GarnetSetRow> rows = new ArrayList<>(12);
        if (members != null) {
            for (String member : members) {
                rows.add(new GarnetSetRow(member));
            }
        }
        return new ShellGarnetSetValue(rows);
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
        if (unSavedValue instanceof GarnetSetRow) {
            this.unSavedRow = (GarnetSetRow) unSavedValue;
        }
    }

    /**
     * redis的set行
     */
    public static class GarnetSetRow implements ShellGarnetKeyRow {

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
        public GarnetSetRow(String value) {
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
        public GarnetSetRow clone() {
            return new GarnetSetRow(this.getValue());
        }
    }
}
