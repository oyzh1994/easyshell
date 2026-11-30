package cn.oyzh.easyshell.mariadb.table;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.DBTable;
import javafx.beans.property.SimpleStringProperty;

/**
 * MariaDB表
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class MariadbTable extends DBObject implements DBTable, ObjectCopier<MariadbTable>, ObjectComparator<MariadbTable> {

    /**
     * 是否有主键
     */
    private boolean hasPrimaryKey;

    /**
     * 行格式
     */
    private String rowFormat;

    /**
     * 自动递增值
     */
    private Long autoIncrement;

    /**
     * 表创建定义
     */
    private String createDefinition;

    /**
     * 引擎
     */
    private String engine;

    /**
     * 字符集
     */
    private String charset;

    /**
     * 排序规则
     */
    private String collation;

    /**
     * 设置引擎
     *
     * @param engine 引擎
     */
    public void setEngine(String engine) {
        this.engine = engine;
        super.putOriginalData("engine", engine);
    }

    /**
     * 引擎是否变更
     *
     * @return 结果
     */
    public boolean isEngineChanged() {
        return super.checkOriginalData("engine", this.engine);
    }

    /**
     * 设置字符集
     *
     * @param charset 字符集
     */
    public void setCharset(String charset) {
        this.charset = charset;
        super.putOriginalData("charset", charset);
    }

    /**
     * 字符集是否变更
     *
     * @return 结果
     */
    public boolean isCharsetChanged() {
        return super.checkOriginalData("charset", this.charset);
    }

    /**
     * 设置排序规则
     *
     * @param collation 排序规则
     */
    public void setCollation(String collation) {
        this.collation = collation;
        super.putOriginalData("collation", collation);
    }

    /**
     * 排序规则是否变更
     *
     * @return 结果
     */
    public boolean isCollationChanged() {
        return super.checkOriginalData("collation", this.collation);
    }

    /**
     * 设置行格式
     *
     * @param rowFormat 行格式
     */
    public void setRowFormat(String rowFormat) {
        this.rowFormat = rowFormat;
        super.putOriginalData("rowFormat", rowFormat);
    }

    /**
     * 行格式是否变更
     *
     * @return 结果
     */
    public boolean isRowFormatChanged() {
        return super.checkOriginalData("rowFormat", this.rowFormat);
    }

    /**
     * 设置自动递增值
     *
     * @param autoIncrement 自动递增值
     */
    public void setAutoIncrement(Long autoIncrement) {
        this.autoIncrement = autoIncrement;
        super.putOriginalData("autoIncrement", autoIncrement);
    }

    /**
     * 自动递增值是否变更
     *
     * @return 结果
     */
    public boolean isAutoIncrementChanged() {
        return super.checkOriginalData("autoIncrement", this.autoIncrement);
    }

    /**
     * 是否包含字符集
     *
     * @return 结果
     */
    public boolean hasCharset() {
        return StringUtil.isNotBlank(this.charset);
    }

    /**
     * 是否包含排序规则
     *
     * @return 结果
     */
    public boolean hasCollation() {
        return StringUtil.isNotBlank(this.collation);
    }

    /**
     * 是否包含引擎
     *
     * @return 结果
     */
    public boolean hasEngine() {
        return this.getEngine() != null;
    }

    /**
     * 根据排序规则设置字符集与排序规则
     *
     * @param collation 排序规则
     */
    public void setCharsetAndCollation(String collation) {
        if (StringUtil.isNotBlank(collation)) {
            String charset = collation.split("_")[0];
            this.setCharset(charset);
            this.setCollation(collation);
        }
    }

    /**
     * 是否包含自动递增值
     *
     * @return 结果
     */
    public boolean hasAutoIncrement() {
        return this.getAutoIncrement() != null;
    }

    @Override
    public void copy(MariadbTable table) {
        if (table != null) {
            this.setEngine(table.getEngine());
            this.setComment(table.getComment());
            this.setCharset(table.getCharset());
            this.setRowFormat(table.getRowFormat());
            this.setCollation(table.getCollation());
            this.setHasPrimaryKey(table.isHasPrimaryKey());
            this.setAutoIncrement(table.getAutoIncrement());
            this.setCreateDefinition(table.getCreateDefinition());
        }
    }

    /**
     * 是否使用InnoDB引擎
     *
     * @return 结果
     */
    public boolean isInnoDB() {
        return "innodb".equalsIgnoreCase(this.getEngine());
    }

    /**
     * 是否包含行格式
     *
     * @return 结果
     */
    public boolean hasRowFormat() {
        return StringUtil.isNotBlank(this.getRowFormat());
    }

    /**
     * 库名称
     */
    private String dbName;

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 表名称
     */
    private SimpleStringProperty nameProperty;

    /**
     * 表注释
     */
    private SimpleStringProperty commentProperty;

    /**
     * 获取表名称属性
     *
     * @return 表名称属性
     */
    public SimpleStringProperty nameProperty() {
        if (this.nameProperty == null) {
            this.nameProperty = new SimpleStringProperty();
        }
        return this.nameProperty;
    }

    @Override
    public void setName(String name) {
        this.nameProperty().setValue(name);
    }

    @Override
    public String getName() {
        return this.nameProperty == null ? null : this.nameProperty.get();
    }

    /**
     * 获取表注释属性
     *
     * @return 表注释属性
     */
    public SimpleStringProperty commentProperty() {
        if (this.commentProperty == null) {
            this.commentProperty = new SimpleStringProperty();
        }
        return this.commentProperty;
    }

    @Override
    public void setComment(String comment) {
        this.commentProperty().setValue(comment);
    }

    @Override
    public String getComment() {
        return this.commentProperty == null ? null : this.commentProperty.get();
    }

    @Override
    public boolean hasComment() {
        return this.getComment() != null;
    }

    @Override
    public boolean compare(MariadbTable table) {
        if (table == null) {
            return false;
        }
        if (table == this) {
            return true;
        }
        if (!StringUtil.equals(this.getName(), table.getName())) {
            return false;
        }
        return StringUtil.equals(this.getDbName(), table.getDbName());
    }

//    /**
//     * 是否新数据
//     *
//     * @return 结果
//     */
//
//    public boolean isNew() {
//        return StringUtil.isBlank(this.getName());
//    }

    /**
     * 是否有主键
     *
     * @return 结果
     */
    public boolean isHasPrimaryKey() {
        return hasPrimaryKey;
    }

    /**
     * 设置是否有主键
     *
     * @param hasPrimaryKey 是否有主键
     */
    public void setHasPrimaryKey(boolean hasPrimaryKey) {
        this.hasPrimaryKey = hasPrimaryKey;
    }

    /**
     * 获取行格式
     *
     * @return 行格式
     */
    public String getRowFormat() {
        return rowFormat;
    }

    /**
     * 获取自动递增值
     *
     * @return 自动递增值
     */
    public Long getAutoIncrement() {
        return autoIncrement;
    }

    /**
     * 获取表创建定义
     *
     * @return 表创建定义
     */
    public String getCreateDefinition() {
        return createDefinition;
    }

    /**
     * 设置表创建定义
     *
     * @param createDefinition 表创建定义
     */
    public void setCreateDefinition(String createDefinition) {
        this.createDefinition = createDefinition;
    }

    /**
     * 获取引擎
     *
     * @return 引擎
     */
    public String getEngine() {
        return engine;
    }

    /**
     * 获取字符集
     *
     * @return 字符集
     */
    public String getCharset() {
        return charset;
    }

    /**
     * 获取排序规则
     *
     * @return 排序规则
     */
    public String getCollation() {
        return collation;
    }

    /**
     * 获取库名称
     *
     * @return 库名称
     */
    public String getDbName() {
        return dbName;
    }

    /**
     * 设置库名称
     *
     * @param dbName 库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 获取模式名称
     *
     * @return 模式名称
     */
    public String getSchema() {
        return schema;
    }

    /**
     * 设置模式名称
     *
     * @param schema 模式名称
     */
    public void setSchema(String schema) {
        this.schema = schema;
    }

    @Override
    public void destroy() {
        if (this.nameProperty != null) {
            this.nameProperty.unbind();
            this.nameProperty = null;
        }
        if (this.commentProperty != null) {
            this.commentProperty.unbind();
            this.commentProperty = null;
        }
        super.destroy();
    }
}



