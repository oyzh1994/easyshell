package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * 序列信息页展示数据
 * <p>
 * 数值字段为空时页面不展示对应属性，保持原有空值处理方式。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBSequenceInfoData {

    /**
     * 数据库方言
     */
    private final DBDialect dialect;

    /**
     * 序列名称
     */
    private final String name;

    /**
     * 创建定义（DDL）
     */
    private String createDefinition;

    /**
     * 最小值
     */
    private String minVal;

    /**
     * 最大值
     */
    private String maxVal;

    /**
     * 当前值
     */
    private String currentVal;

    /**
     * 递增值
     */
    private String incrementBy;

    /**
     * 是否有序
     */
    private String order;

    /**
     * 是否循环
     */
    private String cycle;

    /**
     * 构造序列信息数据
     *
     * @param dialect 数据库方言
     * @param name    序列名称
     */
    public ShellDBSequenceInfoData(DBDialect dialect, String name) {
        this.dialect = dialect;
        this.name = name;
    }

    /**
     * 创建序列信息数据
     *
     * @param dialect 数据库方言
     * @param name    序列名称
     * @return 序列信息数据
     */
    public static ShellDBSequenceInfoData of(DBDialect dialect, String name) {
        return new ShellDBSequenceInfoData(dialect, name);
    }

    /**
     * 获取数据库方言
     *
     * @return 数据库方言
     */
    public DBDialect getDialect() {
        return this.dialect;
    }

    /**
     * 获取序列名称
     *
     * @return 序列名称
     */
    public String getName() {
        return this.name;
    }

    /**
     * 获取创建定义
     *
     * @return 创建定义
     */
    public String getCreateDefinition() {
        return this.createDefinition;
    }

    /**
     * 设置创建定义
     *
     * @param createDefinition 创建定义
     * @return 当前数据
     */
    public ShellDBSequenceInfoData createDefinition(String createDefinition) {
        this.createDefinition = createDefinition;
        return this;
    }

    /**
     * 获取最小值
     *
     * @return 最小值
     */
    public String getMinVal() {
        return this.minVal;
    }

    /**
     * 设置最小值
     *
     * @param minVal 最小值
     * @return 当前数据
     */
    public ShellDBSequenceInfoData minVal(String minVal) {
        this.minVal = minVal;
        return this;
    }

    /**
     * 获取最大值
     *
     * @return 最大值
     */
    public String getMaxVal() {
        return this.maxVal;
    }

    /**
     * 设置最大值
     *
     * @param maxVal 最大值
     * @return 当前数据
     */
    public ShellDBSequenceInfoData maxVal(String maxVal) {
        this.maxVal = maxVal;
        return this;
    }

    /**
     * 获取当前值
     *
     * @return 当前值
     */
    public String getCurrentVal() {
        return this.currentVal;
    }

    /**
     * 设置当前值
     *
     * @param currentVal 当前值
     * @return 当前数据
     */
    public ShellDBSequenceInfoData currentVal(String currentVal) {
        this.currentVal = currentVal;
        return this;
    }

    /**
     * 获取递增值
     *
     * @return 递增值
     */
    public String getIncrementBy() {
        return this.incrementBy;
    }

    /**
     * 设置递增值
     *
     * @param incrementBy 递增值
     * @return 当前数据
     */
    public ShellDBSequenceInfoData incrementBy(String incrementBy) {
        this.incrementBy = incrementBy;
        return this;
    }

    /**
     * 获取是否有序
     *
     * @return 是否有序
     */
    public String getOrder() {
        return this.order;
    }

    /**
     * 设置是否有序
     *
     * @param order 是否有序
     * @return 当前数据
     */
    public ShellDBSequenceInfoData order(String order) {
        this.order = order;
        return this;
    }

    /**
     * 获取是否循环
     *
     * @return 是否循环
     */
    public String getCycle() {
        return this.cycle;
    }

    /**
     * 设置是否循环
     *
     * @param cycle 是否循环
     * @return 当前数据
     */
    public ShellDBSequenceInfoData cycle(String cycle) {
        this.cycle = cycle;
        return this;
    }

    /**
     * 是否存在最小值
     *
     * @return 结果
     */
    public boolean hasMinVal() {
        return StringUtil.isNotBlank(this.minVal);
    }

    /**
     * 是否存在最大值
     *
     * @return 结果
     */
    public boolean hasMaxVal() {
        return StringUtil.isNotBlank(this.maxVal);
    }

    /**
     * 是否存在当前值
     *
     * @return 结果
     */
    public boolean hasCurrentVal() {
        return StringUtil.isNotBlank(this.currentVal);
    }

    /**
     * 是否存在递增值
     *
     * @return 结果
     */
    public boolean hasIncrementBy() {
        return StringUtil.isNotBlank(this.incrementBy);
    }

    /**
     * 是否存在创建定义
     *
     * @return 结果
     */
    public boolean hasCreateDefinition() {
        return StringUtil.isNotBlank(this.createDefinition);
    }
}
