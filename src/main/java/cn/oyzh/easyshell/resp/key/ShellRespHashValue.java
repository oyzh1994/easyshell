package cn.oyzh.easyshell.resp.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.resp.ShellRespCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * redis的hash值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespHashValue implements ShellRespKeyValue<List<ShellRespHashValue.RespHashRow>> {

    /**
     * 值
     */
    private List<RespHashRow> value;

    /**
     * 未保存的行
     */
    private RespHashRow unSavedRow;

    @Override
    public List<RespHashRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<RespHashRow> value) {
        this.value = value;
    }

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public RespHashRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(RespHashRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellRespHashValue(List<RespHashRow> value) {
        this.value = value;
    }

    /**
     * 创建hash值
     *
     * @param value 键值映射
     * @return hash值
     */
    public static ShellRespHashValue valueOf(Map<String, String> value) {
        List<RespHashRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (Map.Entry<String, String> entry : value.entrySet()) {
                rows.add(new RespHashRow(entry.getKey(), entry.getValue()));
            }
        }
        return new ShellRespHashValue(rows);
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
        if (unSavedValue instanceof RespHashRow) {
            this.unSavedRow = (RespHashRow) unSavedValue;
        }
    }

    /**
     * redis的hash行
     */
    public static class RespHashRow implements ShellRespKeyRow {

        /**
         * 构造方法
         *
         * @param field 字段
         * @param value 值
         */
        public RespHashRow(String field, String value) {
            this.setField(field);
            this.setValue(value);
        }

        /**
         * 设置字段
         *
         * @param field 字段
         */
        public void setField(String field) {
            ShellRespCacheUtil.cacheValue(this.hashCode(), field, "field");
        }

        /**
         * 获取字段
         *
         * @return 字段
         */
        public String getField() {
            return (String) ShellRespCacheUtil.loadValue(this.hashCode(), "field");
        }

        @Override
        public void setValue(String value) {
            ShellRespCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        @Override
        public String getValue() {
            return (String) ShellRespCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public RespHashRow clone() {
            return new RespHashRow(this.getField(), this.getValue());
        }
    }
}
