package cn.oyzh.easyshell.mongo.collection;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import org.bson.Document;

/**
 * MongoDB 集合设计参数。
 *
 * @author oyzh
 * @since 2026-11-26
 */
public class MongoCollectionOptions implements ObjectCopier<MongoCollectionOptions> {

    /**
     * 数据库名称
     */
    private String dbName;

    /**
     * 集合名称
     */
    private String name;

    /**
     * 是否固定大小集合
     */
    private boolean capped;

    /**
     * 固定大小集合容量，单位字节
     */
    private Long sizeInBytes;

    /**
     * 最大文档数量
     */
    private Long maxDocuments;

    /**
     * 校验器
     */
    private Document validator;

    /**
     * 校验级别：off、strict、moderate
     */
    private String validationLevel;

    /**
     * 校验动作：error、warn
     */
    private String validationAction;

    /**
     * 获取数据库名称
     *
     * @return 获取到的数据库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 设置数据库名称
     *
     * @param dbName 数据库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 判断是否为Capped
     *
     * @return 是否满足条件
     */
    public boolean isCapped() {
        return capped;
    }

    /**
     * 设置Capped
     *
     * @param capped 参数
     */
    public void setCapped(boolean capped) {
        this.capped = capped;
    }

    /**
     * 获取大小In字节数组
     *
     * @return 获取到的大小In字节数组
     */
    public Long getSizeInBytes() {
        return sizeInBytes;
    }

    /**
     * 设置大小In字节数组
     *
     * @param sizeInBytes 大小In字节数组
     */
    public void setSizeInBytes(Long sizeInBytes) {
        this.sizeInBytes = sizeInBytes;
    }

    /**
     * 获取最大值Documents
     *
     * @return 获取到的最大值Documents
     */
    public Long getMaxDocuments() {
        return maxDocuments;
    }

    /**
     * 设置最大值Documents
     *
     * @param maxDocuments 最大值Documents
     */
    public void setMaxDocuments(Long maxDocuments) {
        this.maxDocuments = maxDocuments;
    }

    /**
     * 获取Validator
     *
     * @return 获取到的Validator
     */
    public Document getValidator() {
        return validator;
    }

    /**
     * 设置Validator
     *
     * @param validator 参数
     */
    public void setValidator(Document validator) {
        this.validator = validator;
    }

    /**
     * 获取Validation级别
     *
     * @return 获取到的Validation级别
     */
    public String getValidationLevel() {
        return validationLevel;
    }

    /**
     * 设置Validation级别
     *
     * @param validationLevel validation级别
     */
    public void setValidationLevel(String validationLevel) {
        this.validationLevel = validationLevel;
    }

    /**
     * 获取ValidationAction
     *
     * @return 获取到的ValidationAction
     */
    public String getValidationAction() {
        return validationAction;
    }

    /**
     * 设置ValidationAction
     *
     * @param validationAction validationAction
     */
    public void setValidationAction(String validationAction) {
        this.validationAction = validationAction;
    }

    /**
     * 是否为新集合。
     *
     * @return 是否为新集合
     */
    public boolean isNew() {
        return StringUtil.isBlank(this.name);
    }

    @Override
    public void copy(MongoCollectionOptions options) {
        if (options != null) {
            this.setDbName(options.dbName);
            this.setName(options.name);
            this.setCapped(options.capped);
            this.setSizeInBytes(options.sizeInBytes);
            this.setMaxDocuments(options.maxDocuments);
            this.setValidator(options.validator);
            this.setValidationLevel(options.validationLevel);
            this.setValidationAction(options.validationAction);
        }
    }
}
