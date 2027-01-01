package cn.oyzh.easyshell.dragonfly.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * dragonfly的hash值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyHashValue implements ShellDragonflyKeyValue<List<ShellDragonflyHashValue.DragonflyHashRow>> {

    /**
     * 值
     */
    private List<DragonflyHashRow> value;

    /**
     * 未保存的行
     */
    private DragonflyHashRow unSavedRow;

    @Override
    public List<DragonflyHashRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<DragonflyHashRow> value) {
        this.value = value;
    }

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public DragonflyHashRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(DragonflyHashRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellDragonflyHashValue(List<DragonflyHashRow> value) {
        this.value = value;
    }

    /**
     * 创建hash值
     *
     * @param value 键值映射
     * @return hash值
     */
    public static ShellDragonflyHashValue valueOf(Map<String, String> value) {
        List<DragonflyHashRow> rows = new ArrayList<>(12);
        if (value != null) {
            for (Map.Entry<String, String> entry : value.entrySet()) {
                rows.add(new DragonflyHashRow(entry.getKey(), entry.getValue()));
            }
        }
        return new ShellDragonflyHashValue(rows);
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
        if (unSavedValue instanceof DragonflyHashRow) {
            this.unSavedRow = (DragonflyHashRow) unSavedValue;
        }
    }

    /**
     * dragonfly的hash行
     */
    public static class DragonflyHashRow implements ShellDragonflyKeyRow {

        /**
         * 构造方法
         *
         * @param field 字段
         * @param value 值
         */
        public DragonflyHashRow(String field, String value) {
            this.setField(field);
            this.setValue(value);
        }

        /**
         * 设置字段
         *
         * @param field 字段
         */
        public void setField(String field) {
            ShellDragonflyCacheUtil.cacheValue(this.hashCode(), field, "field");
        }

        /**
         * 获取字段
         *
         * @return 字段
         */
        public String getField() {
            return (String) ShellDragonflyCacheUtil.loadValue(this.hashCode(), "field");
        }

        @Override
        public void setValue(String value) {
            ShellDragonflyCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        @Override
        public String getValue() {
            return (String) ShellDragonflyCacheUtil.loadValue(this.hashCode(), "value");
        }

        @Override
        public DragonflyHashRow clone() {
            return new DragonflyHashRow(this.getField(), this.getValue());
        }
    }
}
