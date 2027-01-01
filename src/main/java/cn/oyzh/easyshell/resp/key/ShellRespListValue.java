package cn.oyzh.easyshell.resp.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.resp.ShellRespCacheUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * redis的list值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespListValue implements ShellRespKeyValue<List<ShellRespListValue.RespListRow>> {

    /**
     * 值
     */
    private List<RespListRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public RespListRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(RespListRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<RespListRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<RespListRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private RespListRow unSavedRow;

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellRespListValue(List<RespListRow> value) {
        this.value = value;
    }

    /**
     * 创建list值
     *
     * @param elements 元素集合
     * @return list值
     */
    public static ShellRespListValue valueOf(List<String> elements) {
        List<RespListRow> rows = new ArrayList<>(12);
        if (elements != null) {
            int index = 0;
            for (String element : elements) {
                rows.add(new RespListRow(index++, element));
            }
        }
        return new ShellRespListValue(rows);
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
        if (unSavedValue instanceof RespListRow) {
            this.unSavedRow = (RespListRow) unSavedValue;
        }
    }

    /**
     * redis的list行
     */
    public static class RespListRow implements ShellRespKeyRow {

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
        public RespListRow(int index, String value) {
            this.index = index;
            this.setValue(value);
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
        public RespListRow clone() {
            return new RespListRow(this.index, this.getValue());
        }
    }
}
