package cn.oyzh.easyshell.sqlserver.query;

/**
 * SQL Server查询补全使用的对象索引项。
 *
 * @param database 数据库名称
 * @param schema   模式名称
 * @param name     对象名称
 * @param type     对象类型
 */
public record ShellSqlServerQueryObject(String database, String schema, String name, String type) {
}
