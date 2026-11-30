package cn.oyzh.easyshell.query.db2;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.column.Db2Columns;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.query.DBQueryResult;

import java.util.Collections;
import java.util.List;

/**
 * Db2查询结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public abstract class ShellDb2QueryResult extends DBQueryResult {

//    /**
//     * 字段列表
//     */
//    protected Db2Columns columns;
//
//    /**
//     * 行列表
//     */
//    protected List<Db2Record> records;
//
//    @Override
//    public int getCount() {
//        return this.records == null ? 0 : this.records.size();
//    }
//
//    /**
//     * 获取模式名称
//     *
//     * @return 模式名称
//     */
//    public String schema() {
//        if (this.columns != null) {
//            for (Db2Column column : this.columns) {
//                return column.getSchema();
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取表名称
//     *
//     * @return 表名称
//     */
//    public String tableName() {
//        if (this.columns != null) {
//            for (Db2Column column : this.columns) {
//                return column.getTableName();
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 获取主键
//     *
//     * @return 主键
//     */
//    public Db2Column getPrimaryKey() {
//        if (this.columns != null) {
//            for (Db2Column column : this.columns) {
//                if (column.isPrimaryKey() && column.isAutoIncrement()) {
//                    return column;
//                }
//            }
//            for (Db2Column column : this.columns) {
//                if (column.isPrimaryKey()) {
//                    return column;
//                }
//            }
//            for (Db2Column column : this.columns) {
//                if (column.isAutoIncrement()) {
//                    return column;
//                }
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 是否可更新
//     *
//     * @return 结果
//     */
//    public boolean isUpdatable() {
//        return this.getPrimaryKey() != null;
//    }
//
//    /**
//     * 获取字段列表
//     *
//     * @return 字段列表
//     */
//    public List<Db2Column> columnList() {
//        if (this.columns == null) {
//            return Collections.emptyList();
//        }
//        return this.columns;
//    }
//
//    /**
//     * 获取字段列表
//     *
//     * @return 字段列表
//     */
//    public Db2Columns getColumns() {
//        return columns;
//    }
//
//    /**
//     * 设置字段列表
//     *
//     * @param columns 字段列表
//     */
//    public void setColumns(Db2Columns columns) {
//        this.columns = columns;
//    }

//    /**
//     * 回填字段所属模式
//     * Db2表达式、聚合等结果的元数据通常不返回模式，使用执行SQL时的当前模式补充
//     *
//     * @param schema 模式名称
//     */
//    public void fillSchema(String schema) {
//        if (StringUtil.isBlank(schema) || this.columns == null) {
//            return;
//        }
//        for (DBColumn column : this.getColumns()) {
//            if (StringUtil.isBlank(column.getSchema())) {
//                column.setSchema(schema);
//            }
//        }
//    }
//
//    /**
//     * 获取行列表
//     *
//     * @return 行列表
//     */
//    public List<Db2Record> getRecords() {
//        return records;
//    }
//
//    /**
//     * 设置行列表
//     *
//     * @param records 行列表
//     */
//    public void setRecords(List<Db2Record> records) {
//        this.records = records;
//    }
}
