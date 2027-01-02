package cn.oyzh.easyshell.db.data.adapter;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.db.data.adapter.HsqldbDataAdapter;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据工作流适配器注册表
 * <p>
 * 按实际客户端类型解析适配器，不使用连接名称、数据库名称判断，也不使用反射。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellDataAdapters {

    private static final ShellDataAdapter MYSQL = new MysqlDataAdapter();

    private static final ShellDataAdapter MARIADB = new MariadbDataAdapter();

    private static final ShellDataAdapter TIDB = new TidbDataAdapter();

    private static final ShellDataAdapter DOLT = new DoltDataAdapter();

    private static final ShellDataAdapter GREATSQL = new GreatsqlDataAdapter();
    private static final ShellDataAdapter OCEANBASE = new OceanbaseDataAdapter();
    private static final ShellDataAdapter POLARDBX = new PolardbxDataAdapter();

    private static final ShellDataAdapter DAMENG = new DamengDataAdapter();

    private static final ShellDataAdapter FIREBIRD = new FirebirdDataAdapter();

    private static final ShellDataAdapter QUESTDB = new QuestdbDataAdapter();

    private static final ShellDataAdapter INFLUXDB = new InfluxdbDataAdapter();

    private static final ShellDataAdapter PHOENIX = new PhoenixDataAdapter();
    private static final ShellDataAdapter HIVE = new HiveDataAdapter();
    private static final ShellDataAdapter TRINO = new TrinoDataAdapter();

    private static final ShellDataAdapter IRIS = new IrisDataAdapter();

    private static final ShellDataAdapter DB2 = new Db2DataAdapter();

    private static final ShellDataAdapter H2 = new H2DataAdapter();

    private static final ShellDataAdapter HSQLDB = new HsqldbDataAdapter();
    private static final ShellDataAdapter DERBY = new DerbyDataAdapter();

    private static final ShellDataAdapter ORACLE = new OracleDataAdapter();

    private static final ShellDataAdapter POSTGRESQL = new PostgresqlDataAdapter();

    private static final ShellDataAdapter OPENGAUSS = new OpenGaussDataAdapter();

    private static final ShellDataAdapter KINGBASE = new KingbaseDataAdapter();

    /**
     * CockroachDB 数据适配器
     */
    private static final ShellDataAdapter COCKROACHDB = new CockroachDBDataAdapter();

    private static final ShellDataAdapter SQLITE = new SqliteDataAdapter();

    private static final ShellDataAdapter SQLSERVER = new SqlServerDataAdapter();

    private static final ShellDataAdapter MONGO = new MongoDataAdapter();

    private static final ShellDataAdapter JDBC = new JdbcDataAdapter();

    private static final ShellDataAdapter ACCESS = new AccessDataAdapter();

    private static final ShellDataAdapter DUCKDB = new DuckdbDataAdapter();

    private static final ShellDataAdapter CLICKHOUSE = new ClickhouseDataAdapter();

    /**
     * CrateDB 数据适配器
     */
    private static final ShellDataAdapter CRATEDB = new CrateDBDataAdapter();

    private static final ShellDataAdapter TDENGINE = new TdengineDataAdapter();

    /**
     * 构造ShellDataAdapters实例
     */
    private ShellDataAdapters() {
    }

    /**
     * 按客户端解析适配器
     *
     * @param client 客户端
     * @return 适配器，不支持时返回null
     */
    public static ShellDataAdapter of(Object client) {
        if (client instanceof ShellMysqlClient) {
            return MYSQL;
        }
        if (client instanceof ShellMariadbClient) {
            return MARIADB;
        }
        if (client instanceof ShellTidbClient) {
            return TIDB;
        }
        if (client instanceof ShellDoltClient) {
            return DOLT;
        }
        if (client instanceof ShellGreatsqlClient) {
            return GREATSQL;
        }
        if (client instanceof ShellOceanbaseClient) {
            return OCEANBASE;
        }
        if (client instanceof ShellPolardbxClient) {
            return POLARDBX;
        }
        if (client instanceof ShellDamengClient) {
            return DAMENG;
        }
        if (client instanceof ShellFirebirdClient) {
            return FIREBIRD;
        }
        if (client instanceof ShellQuestdbClient) {
            return QUESTDB;
        }
        if (client instanceof ShellInfluxdbClient) {
            return INFLUXDB;
        }
        if (client instanceof ShellPhoenixClient) {
            return PHOENIX;
        }
        if (client instanceof ShellHiveClient) {
            return HIVE;
        }
        if (client instanceof ShellTrinoClient) {
            return TRINO;
        }
        if (client instanceof ShellIrisClient) {
            return IRIS;
        }
        if (client instanceof ShellDb2Client) {
            return DB2;
        }
        if (client instanceof ShellH2Client) {
            return H2;
        }
        if (client instanceof ShellHsqldbClient) {
            return HSQLDB;
        }
        if (client instanceof ShellDerbyClient) {
            return DERBY;
        }
        if (client instanceof ShellOracleClient) {
            return ORACLE;
        }
        if (client instanceof ShellPostgresqlClient) {
            return POSTGRESQL;
        }
        if (client instanceof ShellOpenGaussClient) {
            return OPENGAUSS;
        }
        if (client instanceof ShellKingbaseClient) {
            return KINGBASE;
        }
        if (client instanceof ShellCockroachDBClient) {
            return COCKROACHDB;
        }
        if (client instanceof ShellSqliteClient) {
            return SQLITE;
        }
        if (client instanceof ShellSqlServerClient) {
            return SQLSERVER;
        }
        if (client instanceof ShellMongoClient) {
            return MONGO;
        }
        if (client instanceof ShellJdbcClient) {
            return JDBC;
        }
        if (client instanceof ShellAccessClient) {
            return ACCESS;
        }
        if (client instanceof ShellDuckdbClient) {
            return DUCKDB;
        }
        if (client instanceof ShellClickhouseClient) {
            return CLICKHOUSE;
        }
        if (client instanceof ShellTdengineClient) {
            return TDENGINE;
        }
        if (client instanceof ShellCrateDBClient) {
            return CRATEDB;
        }
        return null;
    }

    /**
     * 按方言解析适配器
     *
     * @param dialect 方言
     * @return 适配器，不支持时返回null
     */
    public static ShellDataAdapter of(DBDialect dialect) {
        if (dialect == null) {
            return null;
        }
        if (dialect == DBDialect.MYSQL) {
            return MYSQL;
        }
        if (dialect == DBDialect.MARIADB) {
            return MARIADB;
        }
        if (dialect == DBDialect.TIDB) {
            return TIDB;
        }
        if (dialect == DBDialect.DOLT) {
            return DOLT;
        }
        if (dialect == DBDialect.GREATSQL) {
            return GREATSQL;
        }
        if (dialect == DBDialect.OCEANBASE) {
            return OCEANBASE;
        }
        if (dialect == DBDialect.POLARDBX) {
            return POLARDBX;
        }
        if (dialect == DBDialect.DAMENG) {
            return DAMENG;
        }
        if (dialect == DBDialect.FIREBIRD) {
            return FIREBIRD;
        }
        if (dialect == DBDialect.QUESTDB) {
            return QUESTDB;
        }
        if (dialect == DBDialect.INFLUXDB) {
            return INFLUXDB;
        }
        if (dialect == DBDialect.PHOENIX) {
            return PHOENIX;
        }
        if (dialect == DBDialect.HIVE) {
            return HIVE;
        }
        if (dialect == DBDialect.TRINO) {
            return TRINO;
        }
        if (dialect == DBDialect.IRIS) {
            return IRIS;
        }
        if (dialect == DBDialect.DB2) {
            return DB2;
        }
        if (dialect == DBDialect.H2) {
            return H2;
        }
        if (dialect == DBDialect.HSQLDB) {
            return HSQLDB;
        }
        if (dialect == DBDialect.DERBY) {
            return DERBY;
        }
        if (dialect == DBDialect.ORACLE) {
            return ORACLE;
        }
        if (dialect == DBDialect.POSTGRESQL) {
            return POSTGRESQL;
        }
        if (dialect == DBDialect.OPENGAUSS) {
            return OPENGAUSS;
        }
        if (dialect == DBDialect.KINGBASE) {
            return KINGBASE;
        }
        if (dialect == DBDialect.COCKROACHDB) {
            return COCKROACHDB;
        }
        if (dialect == DBDialect.SQLITE) {
            return SQLITE;
        }
        if (dialect == DBDialect.SQLSERVER) {
            return SQLSERVER;
        }
        if (dialect == DBDialect.MONGODB) {
            return MONGO;
        }
        if (dialect == DBDialect.JDBC) {
            return JDBC;
        }
        if (dialect == DBDialect.ACCESS) {
            return ACCESS;
        }
        if (dialect == DBDialect.DUCKDB) {
            return DUCKDB;
        }
        if (dialect == DBDialect.CLICKHOUSE) {
            return CLICKHOUSE;
        }
        if (dialect == DBDialect.CRATEDB) {
            return CRATEDB;
        }
        if (dialect == DBDialect.TDENGINE) {
            return TDENGINE;
        }
        return null;
        // return switch (dialect) {
        //     case MYSQL -> MYSQL;
        //     case MARIADB -> MARIADB;
        //     case DAMENG -> DAMENG;
        //     case DB2 -> DB2;
        //     case H2 -> H2;
        //     case ORACLE -> ORACLE;
        //     case POSTGRESQL -> POSTGRESQL;
        //     case SQLITE -> SQLITE;
        //     case SQLSERVER -> SQLSERVER;
        //     case MONGODB -> MONGO;
        // case ACCESS -> ACCESS;//     // 通用 JDBC 兼容模式不做数据导入导出适配，后续需要时再补通用适配器
        //     case JDBC -> null;
        // };
    }

    /**
     * 按方言解析连接原型
     * <p>
     * 用于连接选择框的类型过滤，保持与旧页面的连接过滤行为一致。
     *
     * @param dialect 方言
     * @return 连接原型，不支持时返回null
     */
    public static String prototypeOf(DBDialect dialect) {
        if (dialect == null) {
            return null;
        }
        if (dialect == DBDialect.MYSQL) {
            return ShellPrototype.MYSQL;
        }
        if (dialect == DBDialect.MARIADB) {
            return ShellPrototype.MARIADB;
        }
        if (dialect == DBDialect.TIDB) {
            return ShellPrototype.TIDB;
        }
        if (dialect == DBDialect.DOLT) {
            return ShellPrototype.DOLT;
        }
        if (dialect == DBDialect.GREATSQL) {
            return ShellPrototype.GREATSQL;
        }
        if (dialect == DBDialect.OCEANBASE) {
            return ShellPrototype.OCEANBASE;
        }
        if (dialect == DBDialect.POLARDBX) {
            return ShellPrototype.POLARDBX;
        }
        if (dialect == DBDialect.DAMENG) {
            return ShellPrototype.DAMENG;
        }
        if (dialect == DBDialect.FIREBIRD) {
            return ShellPrototype.FIREBIRD;
        }
        if (dialect == DBDialect.QUESTDB) {
            return ShellPrototype.QUESTDB;
        }
        if (dialect == DBDialect.INFLUXDB) {
            return ShellPrototype.INFLUXDB;
        }
        if (dialect == DBDialect.PHOENIX) {
            return ShellPrototype.PHOENIX;
        }
        if (dialect == DBDialect.HIVE) {
            return ShellPrototype.HIVE;
        }
        if (dialect == DBDialect.TRINO) {
            return ShellPrototype.TRINO;
        }
        if (dialect == DBDialect.IRIS) {
            return ShellPrototype.IRIS;
        }
        if (dialect == DBDialect.DB2) {
            return ShellPrototype.DB2;
        }
        if (dialect == DBDialect.H2) {
            return ShellPrototype.H2;
        }
        if (dialect == DBDialect.HSQLDB) {
            return ShellPrototype.HSQLDB;
        }
        if (dialect == DBDialect.DERBY) {
            return ShellPrototype.DERBY;
        }
        if (dialect == DBDialect.ORACLE) {
            return ShellPrototype.ORACLE;
        }
        if (dialect == DBDialect.POSTGRESQL) {
            return ShellPrototype.POSTGRESQL;
        }
        if (dialect == DBDialect.OPENGAUSS) {
            return ShellPrototype.OPENGAUSS;
        }
        if (dialect == DBDialect.KINGBASE) {
            return ShellPrototype.KINGBASE;
        }
        if (dialect == DBDialect.COCKROACHDB) {
            return ShellPrototype.COCKROACHDB;
        }
        if (dialect == DBDialect.SQLITE) {
            return ShellPrototype.SQLITE;
        }
        if (dialect == DBDialect.SQLSERVER) {
            return ShellPrototype.SQLSERVER;
        }
        if (dialect == DBDialect.MONGODB) {
            return ShellPrototype.MONGO;
        }
        if (dialect == DBDialect.JDBC) {
            return ShellPrototype.JDBC;
        }
        if (dialect == DBDialect.ACCESS) {
            return ShellPrototype.ACCESS;
        }
        if (dialect == DBDialect.DUCKDB) {
            return ShellPrototype.DUCKDB;
        }
        if (dialect == DBDialect.CLICKHOUSE) {
            return ShellPrototype.CLICKHOUSE;
        }
        if (dialect == DBDialect.CRATEDB) {
            return ShellPrototype.CRATEDB;
        }
        if (dialect == DBDialect.TDENGINE) {
            return ShellPrototype.TDENGINE;
        }
        return null;
        // return switch (dialect) {
        //     case MYSQL -> ShellPrototype.MYSQL;
        //     case MARIADB -> ShellPrototype.MARIADB;
        //     case DAMENG -> ShellPrototype.DAMENG;
        //     case DB2 -> ShellPrototype.DB2;
        //     case H2 -> ShellPrototype.H2;
        //     case ORACLE -> ShellPrototype.ORACLE;
        //     case POSTGRESQL -> ShellPrototype.POSTGRESQL;
        //     case SQLITE -> ShellPrototype.SQLITE;
        //     case SQLSERVER -> ShellPrototype.SQLSERVER;
        //     case MONGODB -> ShellPrototype.MONGO;
        //     case JDBC -> ShellPrototype.JDBC;
        // };
    }
}
