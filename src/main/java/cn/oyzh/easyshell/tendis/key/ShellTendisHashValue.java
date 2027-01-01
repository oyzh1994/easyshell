package cn.oyzh.easyshell.tendis.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.tendis.ShellTendisCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * redis的hash值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisHashValue implements ShellTendisKeyValue<List<ShellTendisHashValue.TendisHashRow>> {

    /**
     * 值
     */
    private List<TendisHashRow> value;

    /**
     * 未保存的行
     */
    private TendisHashRow unSavedRow;

    @Override
    public List<TendisHashRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<TendisHashRow> value) {
        this.value = value;
    }

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public TendisHashRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(TendisHashRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellTendisHashValue(List<TendisHashRow> value) {
        this.value = value;
    }

    /**
     * 创建hash值
     *
     * @param value 键值映射
     * @return hash值
     */
    public static ShellTendisHashValue valueOf(Map<String, String> value) {
        List<TendisHashRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (Map.Entry<String, String> entry : value.entrySet()) {
                rows.add(new TendisHashRow(entry.getKey(), entry.getValue()));
            }
        }
        return new ShellTendisHashValue(rows);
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
        if (unSavedValue instanceof TendisHashRow) {
            this.unSavedRow = (TendisHashRow) unSavedValue;
        }
    }

    /**
     * redis的hash行
     */
    public static class TendisHashRow implements ShellTendisKeyRow {

        /**
         * 构造方法
         *
         * @param field 字段
         * @param value 值
         */
        public TendisHashRow(String field, String value) {
            this.setField(field);
            this.setValue(value);
        }

        /**
         * 设置字段
         *
         * @param field 字段
         */
        public void setField(String field) {
            ShellTendisCacheUtil.cacheValue(this.hashCode(), field, "field");
        }

        /**
         * 获取字段
         *
         * @return 字段
         */
        public String getField() {
            return (String) ShellTendisCacheUtil.loadValue(this.hashCode(), "field");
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
        public TendisHashRow clone() {
            return new TendisHashRow(this.getField(), this.getValue());
        }
    }
}
