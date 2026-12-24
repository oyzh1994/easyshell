// 已停用：查询参数已统一到 cn.oyzh.easyshell.db.param 下的 Shell<类型>SelectParam，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
// package cn.oyzh.easyshell.oceanbase.record;
//
// import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
//
// import java.util.List;
//
// /**
//  * OceanBase查询记录参数
//  *
//  * @author oyzh
//  * @since 2026-10-09
//  */
// public class OceanbaseSelectRecordParam {
//
//     /**
//      * 起始位置
//      */
//     private Long start;
//
//     /**
//      * 查询条数
//      */
//     private Long limit;
//
//     /**
//      * 库名称
//      */
//     private String dbName;
//
//     // private String schema;
//
//     /**
//      * 表名称
//      */
//     private String tableName;
//
//     /**
//      * 是否只读
//      */
//     private boolean readonly;
//
//     /**
//      * 字段列表
//      */
//     private List<OceanbaseColumn> columns;
//
//     /**
//      * 过滤条件列表
//      */
//     private List<OceanbaseRecordFilter> filters;
//
//     /**
//      * 主键
//      */
//     private OceanbaseRecordPrimaryKey primaryKey;
//
//     /**
//      * 是否包含分页条件
//      *
//      * @return 结果
//      */
//     public boolean hasPageControl() {
//         return this.start != null && this.limit != null;
//     }
//
//     /**
//      * 获取起始位置
//      *
//      * @return 起始位置
//      */
//     public Long getStart() {
//         return start;
//     }
//
//     /**
//      * 设置起始位置
//      *
//      * @param start 起始位置
//      */
//     public void setStart(Long start) {
//         this.start = start;
//     }
//
//     /**
//      * 获取查询条数
//      *
//      * @return 查询条数
//      */
//     public Long getLimit() {
//         return limit;
//     }
//
//     /**
//      * 设置查询条数
//      *
//      * @param limit 查询条数
//      */
//     public void setLimit(Long limit) {
//         this.limit = limit;
//     }
//
//     /**
//      * 获取库名称
//      *
//      * @return 库名称
//      */
//     public String getDbName() {
//         return dbName;
//     }
//
//     /**
//      * 设置库名称
//      *
//      * @param dbName 库名称
//      */
//     public void setDbName(String dbName) {
//         this.dbName = dbName;
//     }
//
//     // public String getSchema() {
//     //     return schema;
//     // }
//     //
//     // public void setSchema(String schema) {
//     //     this.schema = schema;
//     // }
//
//     /**
//      * 获取表名称
//      *
//      * @return 表名称
//      */
//     public String getTableName() {
//         return tableName;
//     }
//
//     /**
//      * 设置表名称
//      *
//      * @param tableName 表名称
//      */
//     public void setTableName(String tableName) {
//         this.tableName = tableName;
//     }
//
//     /**
//      * 是否只读
//      *
//      * @return 结果
//      */
//     public boolean isReadonly() {
//         return readonly;
//     }
//
//     /**
//      * 设置是否只读
//      *
//      * @param readonly 是否只读
//      */
//     public void setReadonly(boolean readonly) {
//         this.readonly = readonly;
//     }
//
//     /**
//      * 获取字段列表
//      *
//      * @return 字段列表
//      */
//     public List<OceanbaseColumn> getColumns() {
//         return columns;
//     }
//
//     /**
//      * 设置字段列表
//      *
//      * @param columns 字段列表
//      */
//     public void setColumns(List<OceanbaseColumn> columns) {
//         this.columns = columns;
//     }
//
//     /**
//      * 获取过滤条件列表
//      *
//      * @return 过滤条件列表
//      */
//     public List<OceanbaseRecordFilter> getFilters() {
//         return filters;
//     }
//
//     /**
//      * 设置过滤条件列表
//      *
//      * @param filters 过滤条件列表
//      */
//     public void setFilters(List<OceanbaseRecordFilter> filters) {
//         this.filters = filters;
//     }
//
//     /**
//      * 获取主键
//      *
//      * @return 主键
//      */
//     public OceanbaseRecordPrimaryKey getPrimaryKey() {
//         return primaryKey;
//     }
//
//     /**
//      * 设置主键
//      *
//      * @param primaryKey 主键
//      */
//     public void setPrimaryKey(OceanbaseRecordPrimaryKey primaryKey) {
//         this.primaryKey = primaryKey;
//     }
// }
