package cn.oyzh.easyshell.dragonfly.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * dragonfly的set值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflySetValue implements ShellDragonflyKeyValue<List<ShellDragonflySetValue.DragonflySetRow>> {

    /**
     * 值
     */
    private List<DragonflySetRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public DragonflySetRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(DragonflySetRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<DragonflySetRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<DragonflySetRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private DragonflySetRow unSavedRow;

    /**
     * 构造方法
     */
    public ShellDragonflySetValue() {
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellDragonflySetValue(List<DragonflySetRow> value) {
        this.value = value;
    }

    /**
     * 创建set值
     *
     * @param members 成员集合
     * @return set值
     */
    public static ShellDragonflySetValue valueOf(Set<String> members) {
        List<DragonflySetRow> rows = new ArrayList<>(12);
        if (members != null) {
            for (String member : members) {
                rows.add(new DragonflySetRow(member));
            }
        }
        return new ShellDragonflySetValue(rows);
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
        if (unSavedValue instanceof DragonflySetRow) {
            this.unSavedRow = (DragonflySetRow) unSavedValue;
        }
    }

    /**
     * dragonfly的set行
     */
    public static class DragonflySetRow implements ShellDragonflyKeyRow {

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
        public DragonflySetRow(String value) {
            this.setValue(value);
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
        public DragonflySetRow clone() {
            return new DragonflySetRow(this.getValue());
        }
    }
}
