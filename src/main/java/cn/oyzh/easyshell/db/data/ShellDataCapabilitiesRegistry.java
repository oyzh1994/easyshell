package cn.oyzh.easyshell.db.data;

import cn.oyzh.fx.db.DBDialect;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 数据工作流能力注册表
 * <p>
 * 能力只描述页面差异：支持的对象类型、文件格式、文件后缀、对象名称文案。
 * 数据库之间的算法差异由 {@link cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter} 承载。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellDataCapabilitiesRegistry {

    /**
     * 关系型数据库导出格式，与旧页面单选按钮顺序保持一致
     */
    private static final List<String> SQL_EXPORT_FORMATS =
            List.of("sql", "json", "xml", "csv", "html", "xls", "xlsx", "txt");

    /**
     * 关系型数据库导入格式
     */
    private static final List<String> SQL_IMPORT_FORMATS =
            List.of("json", "xml", "csv", "txt", "excel");

    /**
     * MongoDB导出格式
     */
    private static final List<String> MONGO_EXPORT_FORMATS =
            List.of("js", "json", "xml", "csv", "html", "xls", "xlsx", "txt");

    /**
     * MongoDB导入格式
     */
    private static final List<String> MONGO_IMPORT_FORMATS =
            List.of("json", "xml", "csv", "txt", "excel");

    /**
     * 支持自定义类型传输的数据库对象
     */
    private static final List<ShellDataObjectType> TYPE_OBJECTS = List.of(
            ShellDataObjectType.CUSTOM_TYPE,
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.FUNCTION,
            ShellDataObjectType.PROCEDURE,
            ShellDataObjectType.TRIGGER,
            ShellDataObjectType.SEQUENCE);

    /**
     * MySQL、MariaDB传输对象
     */
    private static final List<ShellDataObjectType> EVENT_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.FUNCTION,
            ShellDataObjectType.PROCEDURE,
            ShellDataObjectType.TRIGGER,
            ShellDataObjectType.EVENT);

    /**
     * OceanBase（MySQL兼容模式）传输对象：表/视图/函数/过程/触发器（事件调度在MySQL模式下不支持）
     */
    private static final List<ShellDataObjectType> OCEANBASE_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.FUNCTION,
            ShellDataObjectType.PROCEDURE,
            ShellDataObjectType.TRIGGER);

    private static final List<ShellDataObjectType> IRIS_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.FUNCTION,
            ShellDataObjectType.PROCEDURE,
            ShellDataObjectType.TRIGGER);

    /**
     * CockroachDB传输对象：支持表/视图/自定义类型/序列，不支持触发器、存储函数和存储过程
     */
    private static final List<ShellDataObjectType> COCKROACHDB_OBJECTS = List.of(
            ShellDataObjectType.CUSTOM_TYPE,
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.SEQUENCE);

    /**
     * SQLite传输对象：无序列，函数不可持久化，仅表与视图
     */
    private static final List<ShellDataObjectType> TABLE_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW);

    /**
     * H2传输对象：支持别名函数与序列，无存储过程
     */
    private static final List<ShellDataObjectType> H2_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.FUNCTION,
            ShellDataObjectType.SEQUENCE);

    /**
     * HSQLDB传输对象：支持表、视图、函数、存储过程、序列、触发器
     */
    private static final List<ShellDataObjectType> HSQLDB_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.FUNCTION,
            ShellDataObjectType.PROCEDURE,
            ShellDataObjectType.SEQUENCE,
            ShellDataObjectType.TRIGGER);

    /**
     * Derby传输对象：表、视图、函数、过程、触发器、序列
     */
    private static final List<ShellDataObjectType> DERBY_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.FUNCTION,
            ShellDataObjectType.PROCEDURE,
            ShellDataObjectType.TRIGGER,
            ShellDataObjectType.SEQUENCE);

    private static final List<ShellDataObjectType> DUCKDB_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.SEQUENCE);

    /**
     * Phoenix传输对象：表、视图、序列（无函数/过程/触发器/事件/自定义类型）
     */
    private static final List<ShellDataObjectType> PHOENIX_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW,
            ShellDataObjectType.SEQUENCE);

    /**
     * TDengine传输对象：仅表/超级表，无视图/序列/函数/过程/触发器/事件
     */
    private static final List<ShellDataObjectType> TDENGINE_OBJECTS = List.of(
            ShellDataObjectType.TABLE);

    /**
     * InfluxDB传输对象：仅 measurement（表），无视图/序列/函数/过程/触发器/事件
     */
    private static final List<ShellDataObjectType> INFLUXDB_OBJECTS = List.of(
            ShellDataObjectType.TABLE);

    /**
     * ClickHouse传输对象：仅表与视图，无序列/函数/过程/触发器/事件
     */
    private static final List<ShellDataObjectType> CLICKHOUSE_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.VIEW);

    /**
     * MongoDB传输对象
     */
    private static final List<ShellDataObjectType> MONGO_OBJECTS = List.of(
            ShellDataObjectType.TABLE,
            ShellDataObjectType.FUNCTION);

    /**
     * 注册表
     */
    private static final Map<DBDialect, ShellDataCapabilities> REGISTRY = init();

    /**
     * 初始化注册表
     *
     * @return 注册表
     */
    private static Map<DBDialect, ShellDataCapabilities> init() {
        Map<DBDialect, ShellDataCapabilities> map = new EnumMap<>(DBDialect.class);
        map.put(DBDialect.MYSQL, new ShellDataCapabilities(DBDialect.MYSQL,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, EVENT_OBJECTS, "sql", "sql", false));
        // TDSQL 为 MySQL 兼容形态，导出/导入与对象传输能力按 MySQL 处理
        map.put(DBDialect.TDSQL, new ShellDataCapabilities(DBDialect.TDSQL,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, EVENT_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.MARIADB, new ShellDataCapabilities(DBDialect.MARIADB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, EVENT_OBJECTS, "sql", "sql", false));
        // GreatSQL 为 MySQL 8.x 分支，支持表、视图、函数、过程、触发器、事件、检查约束，不支持序列
        map.put(DBDialect.GREATSQL, new ShellDataCapabilities(DBDialect.GREATSQL,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, EVENT_OBJECTS, "sql", "sql", false));
        // TiDB 支持表、视图、序列、外键，不支持存储过程/函数/触发器/事件/检查约束
        map.put(DBDialect.TIDB, new ShellDataCapabilities(DBDialect.TIDB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS,
                List.of(ShellDataObjectType.TABLE, ShellDataObjectType.VIEW, ShellDataObjectType.SEQUENCE), "sql", "sql", false));
        // Dolt 支持表、视图、函数、过程、触发器、事件、检查约束，不支持序列
        map.put(DBDialect.DOLT, new ShellDataCapabilities(DBDialect.DOLT,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, EVENT_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.OCEANBASE, new ShellDataCapabilities(DBDialect.OCEANBASE,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, OCEANBASE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.POLARDBX, new ShellDataCapabilities(DBDialect.POLARDBX,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, EVENT_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.DAMENG, new ShellDataCapabilities(DBDialect.DAMENG,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.FIREBIRD, new ShellDataCapabilities(DBDialect.FIREBIRD,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        // QuestDB 仅支持表与视图，无模式层级（单作用域），查询结果不展示脚本
        map.put(DBDialect.QUESTDB, new ShellDataCapabilities(DBDialect.QUESTDB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TABLE_OBJECTS, "sql", "sql", true));
        // InfluxDB 仅支持 measurement（表），无视图/索引/外键/触发器/函数/过程，数据文件使用 SQL 格式（行协议）
        map.put(DBDialect.INFLUXDB, new ShellDataCapabilities(DBDialect.INFLUXDB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, INFLUXDB_OBJECTS, "sql", "sql", true));
        // Hive 仅支持表与视图（无索引/外键/触发器/函数/过程），数据文件使用 SQL 格式
        map.put(DBDialect.HIVE, new ShellDataCapabilities(DBDialect.HIVE,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TABLE_OBJECTS, "sql", "sql", true));
        // Trino 仅支持表与视图（无索引/外键/触发器/函数/过程/序列），数据文件使用 SQL 格式
        map.put(DBDialect.TRINO, new ShellDataCapabilities(DBDialect.TRINO,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TABLE_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.IRIS, new ShellDataCapabilities(DBDialect.IRIS,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, IRIS_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.DB2, new ShellDataCapabilities(DBDialect.DB2,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.ORACLE, new ShellDataCapabilities(DBDialect.ORACLE,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.POSTGRESQL, new ShellDataCapabilities(DBDialect.POSTGRESQL,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.OPENGAUSS, new ShellDataCapabilities(DBDialect.OPENGAUSS,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.KINGBASE, new ShellDataCapabilities(DBDialect.KINGBASE,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.COCKROACHDB, new ShellDataCapabilities(DBDialect.COCKROACHDB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, COCKROACHDB_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.SQLSERVER, new ShellDataCapabilities(DBDialect.SQLSERVER,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TYPE_OBJECTS, "sql", "sql", false));
        map.put(DBDialect.H2, new ShellDataCapabilities(DBDialect.H2,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, H2_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.HSQLDB, new ShellDataCapabilities(DBDialect.HSQLDB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, HSQLDB_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.DERBY, new ShellDataCapabilities(DBDialect.DERBY,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, DERBY_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.SQLITE, new ShellDataCapabilities(DBDialect.SQLITE,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TABLE_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.ACCESS, new ShellDataCapabilities(DBDialect.ACCESS,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TABLE_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.DUCKDB, new ShellDataCapabilities(DBDialect.DUCKDB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, DUCKDB_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.TDENGINE, new ShellDataCapabilities(DBDialect.TDENGINE,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TDENGINE_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.CLICKHOUSE, new ShellDataCapabilities(DBDialect.CLICKHOUSE,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, CLICKHOUSE_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.CRATEDB, new ShellDataCapabilities(DBDialect.CRATEDB,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, CLICKHOUSE_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.PHOENIX, new ShellDataCapabilities(DBDialect.PHOENIX,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, PHOENIX_OBJECTS, "sql", "sql", true));
        map.put(DBDialect.MONGODB, new ShellDataCapabilities(DBDialect.MONGODB,
                "base.collectionName", MONGO_EXPORT_FORMATS, MONGO_IMPORT_FORMATS, MONGO_OBJECTS, "js", "js", true));
        map.put(DBDialect.JDBC, new ShellDataCapabilities(DBDialect.JDBC,
                "base.tableName", SQL_EXPORT_FORMATS, SQL_IMPORT_FORMATS, TABLE_OBJECTS, "sql", "sql", false));
        return map;
    }

    /**
     * 构造ShellDataCapabilitiesRegistry实例
     */
    private ShellDataCapabilitiesRegistry() {
    }

    /**
     * 获取能力
     *
     * @param dialect 方言
     * @return 能力，不支持时返回null
     */
    public static ShellDataCapabilities of(DBDialect dialect) {
        return dialect == null ? null : REGISTRY.get(dialect);
    }

    /**
     * 是否支持
     *
     * @param dialect 方言
     * @return 结果
     */
    public static boolean support(DBDialect dialect) {
        return of(dialect) != null;
    }
}
