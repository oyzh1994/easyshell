package cn.oyzh.easyshell.resp.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.resp.ShellRespCacheUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * redis的set值
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespSetValue implements ShellRespKeyValue<List<ShellRespSetValue.RespSetRow>> {

    /**
     * 值
     */
    private List<RespSetRow> value;

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public RespSetRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(RespSetRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<RespSetRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<RespSetRow> value) {
        this.value = value;
    }

    /**
     * 未保存的行
     */
    private RespSetRow unSavedRow;

    /**
     * 构造方法
     */
    public ShellRespSetValue() {
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellRespSetValue(List<RespSetRow> value) {
        this.value = value;
    }

    /**
     * 创建set值
     *
     * @param members 成员集合
     * @return set值
     */
    public static ShellRespSetValue valueOf(Set<String> members) {
        List<RespSetRow> rows = new ArrayList<>(12);
        if (members != null) {
            for (String member : members) {
                rows.add(new RespSetRow(member));
            }
        }
        return new ShellRespSetValue(rows);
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
        if (unSavedValue instanceof RespSetRow) {
            this.unSavedRow = (RespSetRow) unSavedValue;
        }
    }

    /**
     * redis的set行
     */
    public static class RespSetRow implements ShellRespKeyRow {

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
        public RespSetRow(String value) {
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
        public RespSetRow clone() {
            return new RespSetRow(this.getValue());
        }
    }
}
