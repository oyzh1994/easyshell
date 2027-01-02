package cn.oyzh.easyshell.internal;

/**
 * 连接原型（连接类型）常量定义
 *
 * @author oyzh
 * @since 2025-10-09
 */
public class ShellPrototype {

    /**
     * S3 连接类型
     */
    public static final String S3 = "S3";

    /**
     * SSH 连接类型
     */
   public static final String SSH = "SSH";

    /**
     * RDP 连接类型
     */
   public static final String RDP = "RDP";

    /**
     * SMB 连接类型
     */
   public static final String SMB = "SMB";

    /**
     * FTP 连接类型
     */
   public static final String FTP = "FTP";

    /**
     * VNC 连接类型
     */
   public static final String VNC = "VNC";

    /**
     * SFTP 连接类型
     */
   public static final String SFTP = "SFTP";

    /**
     * Minio 连接类型
     */
   public static final String MINIO = "Minio";

    /**
     * Redis 连接类型
     */
   public static final String REDIS = "Redis";

    /**
     * Valkey 连接类型
     */
   public static final String VALKEY = "Valkey";

    /**
     * Tendis 连接类型
     */
    public static final String TENDIS = "Tendis";

    /**
     * Garnet 连接类型
     */
    public static final String GARNET = "Garnet";

    /**
     * KVRocks 连接类型
     */
    public static final String KVROCKS = "KVRocks";

    /**
     * Dragonfly 连接类型
     */
    public static final String DRAGONFLY = "Dragonfly";

    /**
     * Telnet 连接类型
     */
   public static final String TELNET = "Telnet";

    /**
     * RLogin 连接类型
     */
   public static final String RLOGIN = "RLogin";

    /**
     * Rsh 连接类型
     */
    public static final String RSH = "Rsh";

    /**
     * Webdav 连接类型
     */
   public static final String WEBDAV = "Webdav";

    /**
     * IPMI 连接类型
     */
    public static final String IPMI = "Ipmi";

    /**
     * 串口连接类型
     */
   public static final String SERIAL = "Serial";

    /**
     * Zookeeper 连接类型
     */
   public static final String ZOOKEEPER = "Zookeeper";

    /**
     * 本地连接类型
     */
    public static final String LOCAL = "Local";

    /**
     * WSL 连接类型
     */
    public static final String WSL = "Wsl";

    /**
     * Mysql 连接类型
     */
    public static final String MYSQL = "Mysql";

    /**
     * MariaDB连接类型
     */
    public static final String MARIADB = "Mariadb";

    /**
     * TiDB连接类型
     */
    public static final String TIDB = "Tidb";

    /**
     * Dolt连接类型
     */
    public static final String DOLT = "Dolt";

    /**
     * GreatSQL连接类型
     */
    public static final String GREATSQL = "Greatsql";

    /**
     * OceanBase连接类型（独立协议，MySQL兼容模式）
     */
    public static final String OCEANBASE = "Oceanbase";

    /**
     * PolarDB-X连接类型
     */
    public static final String POLARDBX = "Polardbx";

    /**
     * SQLite 连接类型
     */
    public static final String SQLITE = "Sqlite";

    /**
     * H2 连接类型
     */
    public static final String H2 = "H2";

    /**
     * HSQLDB 连接类型（独立协议）
     */
    public static final String HSQLDB = "Hsqldb";

    /**
     * Apache Derby 连接类型
     */
    public static final String DERBY = "Derby";

    /**
     * 达梦连接类型
     */
    public static final String DAMENG = "Dameng";

    /**
     * Firebird连接类型
     */
    public static final String FIREBIRD = "Firebird";

    /**
     * PostgreSQL连接类型
     */
    public static final String POSTGRESQL = "PostgreSQL";

    /**
     * OpenGauss连接类型
     */
    public static final String OPENGAUSS = "OpenGauss";

    /**
     * Kingbase连接类型
     */
    public static final String KINGBASE = "Kingbase";

    /**
     * CockroachDB连接类型（专有协议，PostgreSQL 线协议访问）
     */
    public static final String COCKROACHDB = "CockroachDB";

    /**
     * SQL Server连接类型
     */
    public static final String SQLSERVER = "SqlServer";

    /**
     * InterSystems IRIS
     */
    public static final String IRIS = "Iris";

    /** Oracle连接类型 */
    public static final String ORACLE = "Oracle";

    /** DB2连接类型 */
    public static final String DB2 = "DB2";

    /**
     * 通用 JDBC 兼容模式连接类型
     * <p>不绑定具体数据库产品，连接时按所选 JDBC 驱动与 URL 模板建立纯 JDBC 连接。</p>
     */
    public static final String JDBC = "JDBC";

    /**
     * Microsoft Access 连接类型（单文件数据库，经 UCanAccess 驱动访问）
     */
    public static final String ACCESS = "Access";

    /**
     * DuckDB 连接类型（专有协议，单文件/内存数据库）
     */
    public static final String DUCKDB = "Duckdb";

    /**
     * ClickHouse 连接类型（专有协议，HTTP/JDBC 访问）
     */
    public static final String CLICKHOUSE = "Clickhouse";

    /**
     * CrateDB 连接类型（专有协议，PostgreSQL 线协议访问）
     */
    public static final String CRATEDB = "CrateDB";

    /**
     * TDengine 连接类型（专有协议，WebSocket/JDBC 访问）
     */
    public static final String TDENGINE = "TDengine";

    /**
     * QuestDB 连接类型（专有协议，PostgreSQL 线协议接入）
     */
    public static final String QUESTDB = "QuestDB";

    /**
     * InfluxDB 连接类型（专用协议，JDBC 驱动接入）
     */
    public static final String INFLUXDB = "InfluxDB";

    /**
     * Apache Phoenix 连接类型（专用协议，Phoenix Query Server 瘦客户端接入）
     */
    public static final String PHOENIX = "Phoenix";

    /**
     * Hive 连接类型（专有协议，HiveServer2 JDBC 接入）
     */
    public static final String HIVE = "Hive";

    /**
     * Trino
     */
    public static final String TRINO = "Trino";

    /**
     * MongoDB 连接类型
     */
    public static final String MONGO = "MongoDB";

    /**
     * Mosh 连接类型
     */
    public static final String MOSH = "Mosh";

    /**
     * HTTP 工作区连接类型
     */
    public static final String HTTP = "HTTP";

    /**
     * etcd连接类型
     */
    public static final String ETCD = "Etcd";

    /**
     * MQTT 连接类型
     */
    public static final String MQTT = "Mqtt";

    /**
     * memcached 连接类型
     */
    public static final String MEMCACHED = "Memcached";
}
