package cn.oyzh.easyshell.oceanbase.object;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.object.DBObject;

/**
 * OceanBase表
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBTable}，
 * 此类仅保留 OceanBase 特有的引擎、字符集、排序规则、行格式与自增值。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OceanbaseTable extends DBObject implements DBTable, ObjectCopier<OceanbaseTable>, ObjectComparator<OceanbaseTable> {

    @Override
    public DBDialect getDialect() {
        return DBDialect.OCEANBASE;
    }

    /*
     * 引擎
     */

    /**
     * 获取引擎
     *
     * @return 引擎
     */
    public String getEngine() {
        return this.getDataString("engine");
    }

    /**
     * 设置引擎
     *
     * @param engine 引擎
     */
    public void setEngine(String engine) {
        this.putData("engine", engine);
    }

    /**
     * 引擎是否变更
     *
     * @return 结果
     */
    public boolean isEngineChanged() {
        return this.checkOriginalData("engine", this.getEngine());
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
     * 是否使用InnoDB引擎
     *
     * @return 结果
     */
    public boolean isInnoDB() {
        return "innodb".equalsIgnoreCase(this.getEngine());
    }

    /*
     * 字符集和排序规则
     */

    /**
     * 获取字符集
     *
     * @return 字符集
     */
    public String getCharset() {
        return this.getDataString("charset");
    }

    /**
     * 设置字符集
     *
     * @param charset 字符集
     */
    public void setCharset(String charset) {
        this.putData("charset", charset);
    }

    /**
     * 字符集是否变更
     *
     * @return 结果
     */
    public boolean isCharsetChanged() {
        return this.checkOriginalData("charset", this.getCharset());
    }

    /**
     * 是否包含字符集
     *
     * @return 结果
     */
    public boolean hasCharset() {
        return StringUtil.isNotBlank(this.getCharset());
    }

    /**
     * 获取排序规则
     *
     * @return 排序规则
     */
    public String getCollation() {
        return this.getDataString("collation");
    }

    /**
     * 设置排序规则
     *
     * @param collation 排序规则
     */
    public void setCollation(String collation) {
        this.putData("collation", collation);
    }

    /**
     * 排序规则是否变更
     *
     * @return 结果
     */
    public boolean isCollationChanged() {
        return this.checkOriginalData("collation", this.getCollation());
    }

    /**
     * 是否包含排序规则
     *
     * @return 结果
     */
    public boolean hasCollation() {
        return StringUtil.isNotBlank(this.getCollation());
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

    /*
     * 行格式和自增值
     */

    /**
     * 获取行格式
     *
     * @return 行格式
     */
    public String getRowFormat() {
        return this.getDataString("rowFormat");
    }

    /**
     * 设置行格式
     *
     * @param rowFormat 行格式
     */
    public void setRowFormat(String rowFormat) {
        this.putData("rowFormat", rowFormat);
    }

    /**
     * 行格式是否变更
     *
     * @return 结果
     */
    public boolean isRowFormatChanged() {
        return this.checkOriginalData("rowFormat", this.getRowFormat());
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
     * 获取自动递增值
     *
     * @return 自动递增值
     */
    public Long getAutoIncrement() {
        return this.getDataLong("autoIncrement");
    }

    /**
     * 设置自动递增值
     *
     * @param autoIncrement 自动递增值
     */
    public void setAutoIncrement(Long autoIncrement) {
        this.putData("autoIncrement", autoIncrement);
    }

    /**
     * 自动递增值是否变更
     *
     * @return 结果
     */
    public boolean isAutoIncrementChanged() {
        return this.checkOriginalData("autoIncrement", this.getAutoIncrement());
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
    public void copy(OceanbaseTable table) {
        if (table == null) {
            return;
        }
        this.copyTable(table);
        this.setEngine(table.getEngine());
        this.setCharset(table.getCharset());
        this.setRowFormat(table.getRowFormat());
        this.setCollation(table.getCollation());
        this.setAutoIncrement(table.getAutoIncrement());
    }

    @Override
    public boolean compare(OceanbaseTable table) {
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
}
