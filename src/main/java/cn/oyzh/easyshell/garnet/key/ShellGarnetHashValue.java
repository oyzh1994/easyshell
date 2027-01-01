package cn.oyzh.easyshell.garnet.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.garnet.ShellGarnetCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * redis的hash值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetHashValue implements ShellGarnetKeyValue<List<ShellGarnetHashValue.GarnetHashRow>> {

    /**
     * 值
     */
    private List<GarnetHashRow> value;

    /**
     * 未保存的行
     */
    private GarnetHashRow unSavedRow;

    @Override
    public List<GarnetHashRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<GarnetHashRow> value) {
        this.value = value;
    }

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public GarnetHashRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(GarnetHashRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellGarnetHashValue(List<GarnetHashRow> value) {
        this.value = value;
    }

    /**
     * 创建hash值
     *
     * @param value 键值映射
     * @return hash值
     */
    public static ShellGarnetHashValue valueOf(Map<String, String> value) {
        List<GarnetHashRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (Map.Entry<String, String> entry : value.entrySet()) {
                rows.add(new GarnetHashRow(entry.getKey(), entry.getValue()));
            }
        }
        return new ShellGarnetHashValue(rows);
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
        if (unSavedValue instanceof GarnetHashRow) {
            this.unSavedRow = (GarnetHashRow) unSavedValue;
        }
    }

    /**
     * redis的hash行
     */
    public static class GarnetHashRow implements ShellGarnetKeyRow {

        /**
         * 构造方法
         *
         * @param field 字段
         * @param value 值
         */
        public GarnetHashRow(String field, String value) {
            this.setField(field);
            this.setValue(value);
        }

        /**
         * 设置字段
         *
         * @param field 字段
         */
        public void setField(String field) {
            ShellGarnetCacheUtil.cacheValue(this.hashCode(), field, "field");
        }

        /**
         * 获取字段
         *
         * @return 字段
         */
        public String getField() {
            return (String) ShellGarnetCacheUtil.loadValue(this.hashCode(), "field");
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
        public GarnetHashRow clone() {
            return new GarnetHashRow(this.getField(), this.getValue());
        }
    }
}
