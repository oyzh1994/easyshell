package cn.oyzh.easyshell.oracle.index;

import cn.oyzh.common.object.ObjectComparator;
import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.DBIndex;
import cn.oyzh.fx.db.DBName;
import cn.oyzh.fx.db.object.DBObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Oracle索引
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleIndex extends DBObject implements DBName, DBIndex, ObjectCopier<OracleIndex>, ObjectComparator<OracleIndex> {

    /**
     * 模式名称
     */
    private String schema;

    /**
     * 表名称
     */
    private String tableName;

    /**
     * 索引顺序
     */
    private int seqIndex;

    /**
     * 类型
     * 1. normal
     */
    private String type;

    /**
     * 是否唯一索引
     */
    private boolean unique;

    /**
     * 方式
     * 1. null|空字符串
     * 2. btree
     * 3. hash
     */
    private String method;

    /**
     * 名称
     */
    private String name;

    /**
     * 字段列表
     */
    private List<IndexColumn> columns;

    /**
     * 获取原始名称
     *
     * @return 原始名称
     */
    public String originalName() {
        return (String) super.getOriginalData("name");
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
        super.putOriginalData("name", name);
    }

    /**
     * 添加字段
     *
     * @param column 字段名
     */
    public void addColumn(String column) {
        if (this.columns == null) {
            this.setColumns(new ArrayList<>());
        }
        this.columns.add(new IndexColumn(column));
    }

    /**
     * 是否唯一索引
     *
     * @return 结果
     */
    @Override
    public boolean isUnique() {
        return this.unique || StringUtil.equalsIgnoreCase(this.getType(), "UNIQUE");
    }

    @Override
    public void setUnique(boolean unique) {
        this.unique = unique;
        if (StringUtil.equalsIgnoreCase(this.type, "UNIQUE")) {
            this.type = "NORMAL";
        }
        super.putOriginalData("unique", unique);
        super.putOriginalData("type", this.type);
    }

    /**
     * 设置字段列表
     *
     * @param columns 字段列表
     */
    public void setColumns(List<IndexColumn> columns) {
        this.columns = columns;
        super.putOriginalData("columns", columns);
    }

    /**
     * 设置类型
     *
     * @param type 类型
     */
    public void setType(String type) {
        if (StringUtil.equalsIgnoreCase(type, "UNIQUE")) {
            this.unique = true;
            this.type = "NORMAL";
        } else {
            this.type = type;
        }
        super.putOriginalData("type", this.type);
        super.putOriginalData("unique", this.unique);
    }

    /**
     * 设置方式
     *
     * @param method 方式
     */
    public void setMethod(String method) {
        this.method = method;
        super.putOriginalData("method", method);
    }

    /**
     * 根据索引类型与唯一性设置类型和方式
     *
     * @param type       索引类型
     * @param noneUnique 非唯一标识
     */
    public void type(String type, int noneUnique) {
        this.setUnique(noneUnique == 0);
        this.setType("NORMAL");
        if (StringUtil.equalsIgnoreCase(type, "BITMAP")) {
            this.setMethod("BITMAP");
        } else if (StringUtil.containsIgnoreCase(type, "FUNCTION")) {
            this.setMethod("FUNCTION");
        } else {
            this.setMethod("BTREE");
        }
    }

    /**
     * 获取类型名称
     *
     * @return 类型名称
     */
    public String typeName() {
        if (this.type == null || "NORMAL".equalsIgnoreCase(this.type)
                || "UNIQUE".equalsIgnoreCase(this.type)) {
            return null;
        }
        return this.type.toUpperCase();
    }

    /**
     * 获取方式名称
     *
     * @return 方式名称
     */
    public String methodName() {
        return StringUtil.emptyToNull(this.method);
    }

    @Override
    public void copy(OracleIndex t1) {
        if (t1 != null) {
            this.setName(t1.name);
            this.type = StringUtil.equalsIgnoreCase(t1.type, "UNIQUE") ? "NORMAL" : t1.type;
            this.unique = t1.isUnique();
            super.putOriginalData("type", this.type);
            super.putOriginalData("unique", this.unique);
            this.setMethod(t1.method);
            this.setColumns(t1.columns);
            this.setSeqIndex(t1.seqIndex);
            this.setSchema(t1.schema);
            this.setTableName(t1.tableName);
        }
    }

    /**
     * 比较是否为同一个索引
     *
     * @param index 索引
     * @return 结果
     */
    @Override
    public boolean compare(OracleIndex index) {
        return index != null && StringUtil.equalsIgnoreCase(this.name, index.name);
    }

    /**
     * 是否无效
     *
     * @return 结果
     */
    public boolean isInvalid() {
        return StringUtil.isBlank(this.name) || StringUtil.isBlank(this.type) || CollectionUtil.isEmpty(this.columns);
    }


    /**
     * 获取索引顺序
     *
     * @return 索引顺序
     */
    public int getSeqIndex() {
        return seqIndex;
    }

    /**
     * 设置索引顺序
     *
     * @param seqIndex 索引顺序
     */
    public void setSeqIndex(int seqIndex) {
        this.seqIndex = seqIndex;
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

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String getTableName() {
        return tableName;
    }

    /**
     * 设置表名称
     *
     * @param tableName 表名称
     */
    public void setTableName(String tableName) {
        this.tableName = tableName;
    }

    /**
     * 获取类型
     *
     * @return 类型
     */
    public String getType() {
        return type;
    }

    /**
     * 获取方式
     *
     * @return 方式
     */
    public String getMethod() {
        return method;
    }

    /**
     * 获取名称
     *
     * @return 名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取字段列表
     *
     * @return 字段列表
     */
    public List<IndexColumn> getColumns() {
        return columns;
    }

    /**
     * 索引字段
     */
    public static class IndexColumn {

        /**
         * 字段名
         */
        private String columnName;

        /**
         * 构造索引字段
         */
        public IndexColumn(  ) {
        }

        /**
         * 构造索引字段
         *
         * @param columnName 字段名
         */
        public IndexColumn(String columnName) {
            this.columnName = columnName;
        }

        @Override
        public boolean equals(Object o) {
            if (o == this) {
                return true;
            }
            if (o instanceof IndexColumn column) {
                return  StringUtil.equals(this.columnName, column.columnName);
            }
            return false;
        }

        @Override
        public int hashCode() {
            return Objects.hash(this.columnName);
        }

        /**
         * 获取字段名
         *
         * @return 字段名
         */
        public String getColumnName() {
            return columnName;
        }

        /**
         * 设置字段名
         *
         * @param columnName 字段名
         */
        public void setColumnName(String columnName) {
            this.columnName = columnName;
        }
    }
}
