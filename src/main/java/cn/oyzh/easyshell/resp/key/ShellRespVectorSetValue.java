package cn.oyzh.easyshell.resp.key;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.resp.ShellRespCacheUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * RESP 向量集合值
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespVectorSetValue implements ShellRespKeyValue<List<ShellRespVectorSetValue.RespVectorRow>> {

    /**
     * 值
     */
    private List<RespVectorRow> value;

    /**
     * 向量维度
     */
    private Integer dimension;

    /**
     * 未保存的行
     */
    private RespVectorRow unSavedRow;

    /**
     * 构造方法
     */
    public ShellRespVectorSetValue() {
    }

    /**
     * 构造方法
     *
     * @param value 值
     */
    public ShellRespVectorSetValue(List<RespVectorRow> value) {
        this.value = value;
    }

    /**
     * 创建向量集合值
     *
     * @param dimension 维度
     * @param rows      行
     * @return 值
     */
    public static ShellRespVectorSetValue valueOf(Integer dimension, List<RespVectorRow> rows) {
        ShellRespVectorSetValue result = new ShellRespVectorSetValue(rows == null ? new ArrayList<>() : rows);
        result.dimension = dimension;
        return result;
    }

    /**
     * 获取维度
     *
     * @return 维度
     */
    public Integer getDimension() {
        return dimension;
    }

    /**
     * 设置维度
     *
     * @param dimension 维度
     */
    public void setDimension(Integer dimension) {
        this.dimension = dimension;
    }

    /**
     * 获取未保存的行
     *
     * @return 未保存的行
     */
    public RespVectorRow getUnSavedRow() {
        return unSavedRow;
    }

    /**
     * 设置未保存的行
     *
     * @param unSavedRow 未保存的行
     */
    public void setUnSavedRow(RespVectorRow unSavedRow) {
        this.unSavedRow = unSavedRow;
    }

    @Override
    public List<RespVectorRow> getValue() {
        return value;
    }

    @Override
    public void setValue(List<RespVectorRow> value) {
        this.value = value;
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
            this.unSavedRow.setVector(null);
            this.unSavedRow.setAttributes(null);
            this.unSavedRow = null;
        }
    }

    @Override
    public boolean hasUnSavedValue() {
        return this.unSavedRow != null && this.unSavedRow.getValue() != null;
    }

    @Override
    public void setUnSavedValue(Object unSavedValue) {
        if (unSavedValue instanceof RespVectorRow row) {
            this.unSavedRow = row;
        }
    }

    /**
     * RESP 向量集合行
     */
    public static class RespVectorRow implements ShellRespKeyRow {

        /**
         * 成员
         */
        private String value;

        /**
         * 向量文本
         */
        private String vector;

        /**
         * 属性
         */
        private String attributes;

        /**
         * 构造方法
         */
        public RespVectorRow() {
        }

        /**
         * 构造方法
         *
         * @param value 成员
         */
        public RespVectorRow(String value) {
            this.setValue(value);
        }

        /**
         * 构造方法
         *
         * @param value      成员
         * @param vector     向量文本
         * @param attributes 属性
         */
        public RespVectorRow(String value, String vector, String attributes) {
            this.setValue(value);
            this.setVector(vector);
            this.setAttributes(attributes);
        }

        @Override
        public String getValue() {
            return this.value;
        }

        @Override
        public void setValue(String value) {
            this.value = value;
            ShellRespCacheUtil.cacheValue(this.hashCode(), value, "value");
        }

        /**
         * 获取向量文本
         *
         * @return 向量文本
         */
        public String getVector() {
            if (this.vector == null) {
                Object cached = ShellRespCacheUtil.loadValue(this.hashCode(), "vector");
                if (cached instanceof String s) {
                    this.vector = s;
                }
            }
            return this.vector;
        }

        /**
         * 设置向量文本
         *
         * @param vector 向量文本
         */
        public void setVector(String vector) {
            this.vector = vector;
            ShellRespCacheUtil.cacheValue(this.hashCode(), vector, "vector");
        }

        /**
         * 获取属性
         *
         * @return 属性
         */
        public String getAttributes() {
            if (this.attributes == null) {
                Object cached = ShellRespCacheUtil.loadValue(this.hashCode(), "attributes");
                if (cached instanceof String s) {
                    this.attributes = s;
                }
            }
            return this.attributes;
        }

        /**
         * 设置属性
         *
         * @param attributes 属性
         */
        public void setAttributes(String attributes) {
            this.attributes = attributes;
            ShellRespCacheUtil.cacheValue(this.hashCode(), attributes, "attributes");
        }

        @Override
        public RespVectorRow clone() {
            return new RespVectorRow(this.getValue(), this.getVector(), this.getAttributes());
        }
    }
}
