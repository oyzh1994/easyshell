package cn.oyzh.easyshell.dragonfly.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.dragonfly.ShellDragonflyCacheUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * dragonfly的list值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyListValue implements ShellDragonflyKeyValue<List<ShellDragonflyListValue.DragonflyListRow>> {

    /**
     * 值
     */
    private List<DragonflyListRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public DragonflyListRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(DragonflyListRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<DragonflyListRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<DragonflyListRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private DragonflyListRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellDragonflyListValue(List<DragonflyListRow> value) {
        this.value = value;
    }

    /**
     * 创建list值
     *
     * @param elements 元素集合
     * @return list值
     */
    public static ShellDragonflyListValue valueOf(List<String> elements) {
        List<DragonflyListRow> rows = new ArrayList<>(12);
        if (elements != null) {
            int index = 0;
            for (String element : elements) {
                rows.add(new DragonflyListRow(index++, element));
            }
        }
        return new ShellDragonflyListValue(rows);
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
        if (unSavedValue instanceof DragonflyListRow) {
            this.unSavedRow = (DragonflyListRow) unSavedValue;
        }
    }

    /**
     * dragonfly的list行
     */
    public static class DragonflyListRow implements ShellDragonflyKeyRow {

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
        public DragonflyListRow(int index, String value) {
            this.index = index;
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
        public DragonflyListRow clone() {
            return new DragonflyListRow(this.index, this.getValue());
        }
    }
}
