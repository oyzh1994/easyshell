package cn.oyzh.easyshell.db.terminal;

import cn.oyzh.easyshell.terminal.cratedb.ShellCrateDBTerminalPane;
import cn.oyzh.easyshell.terminal.phoenix.ShellPhoenixTerminalPane;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.terminal.iris.IrisTerminalPane;
import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.terminal.influxdb.ShellInfluxdbTerminalPane;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.terminal.questdb.ShellQuestdbTerminalPane;
import cn.oyzh.easyshell.hive.ShellHiveClient;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.terminal.trino.ShellTrinoTerminalPane;
import cn.oyzh.easyshell.terminal.hive.ShellHiveTerminalPane;
import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.terminal.tdengine.TdengineTerminalPane;
import cn.oyzh.easyshell.terminal.clickhouse.ClickhouseTerminalPane;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.terminal.duckdb.ShellDuckdbTerminalPane;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.firebird.ShellFirebirdClient;
import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
import cn.oyzh.easyshell.polardbx.ShellPolardbxClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.tidb.ShellTidbClient;
import cn.oyzh.easyshell.dolt.ShellDoltClient;
import cn.oyzh.easyshell.terminal.tidb.TidbTerminalPane;
import cn.oyzh.easyshell.terminal.dolt.DoltTerminalPane;
import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
import cn.oyzh.easyshell.terminal.greatsql.GreatsqlTerminalPane;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.kingbase.ShellKingbaseClient;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.terminal.access.ShellAccessTerminalPane;
import cn.oyzh.easyshell.terminal.db2.Db2TerminalPane;
import cn.oyzh.easyshell.terminal.firebird.FirebirdTerminalPane;
import cn.oyzh.easyshell.terminal.dameng.DamengTerminalPane;
import cn.oyzh.easyshell.terminal.h2.ShellH2TerminalPane;
import cn.oyzh.easyshell.terminal.hsqldb.ShellHsqldbTerminalPane;
import cn.oyzh.easyshell.terminal.derby.ShellDerbyTerminalPane;
import cn.oyzh.easyshell.terminal.mariadb.MariadbTerminalPane;
import cn.oyzh.easyshell.terminal.oceanbase.OceanbaseTerminalPane;
import cn.oyzh.easyshell.terminal.polardbx.PolardbxTerminalPane;
import cn.oyzh.easyshell.terminal.mysql.MysqlTerminalPane;
import cn.oyzh.easyshell.terminal.oracle.OracleTerminalPane;
import cn.oyzh.easyshell.terminal.postgresql.PostgresqlTerminalPane;
import cn.oyzh.easyshell.terminal.opengauss.OpenGaussTerminalPane;
import cn.oyzh.easyshell.terminal.kingbase.KingbaseTerminalPane;
import cn.oyzh.easyshell.terminal.cockroachdb.CockroachDBTerminalPane;
import cn.oyzh.easyshell.terminal.jdbc.ShellJdbcTerminalPane;
import cn.oyzh.easyshell.terminal.sqlite.ShellSqliteTerminalPane;
import cn.oyzh.easyshell.terminal.sqlserver.SqlServerTerminalPane;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBSchemaTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.flex.FlexUtil;

/**
 * 数据库终端目标适配工厂。
 * <p>
 * 将数据库、模式等树节点适配为 {@link ShellTerminalTarget}，
 * 方言终端面板的创建差异收敛在本工厂内。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public final class ShellTerminalTargets {

    /**
     * 构造ShellTerminalTargets实例
     */
    private ShellTerminalTargets() {
    }

    /**
     * 将树节点适配为终端目标。
     *
     * @param treeItem 树节点
     * @return 终端目标，不支持时返回 null
     */
    public static ShellTerminalTarget of(Object treeItem) {
        if (treeItem instanceof ShellDBTreeItem<?, ?> item) {
            return of(item);
        }
        return null;
    }

    /**
     * 将统一树节点适配为终端目标。
     *
     * @param item 统一树节点
     * @return 终端目标
     */
    public static ShellTerminalTarget of(ShellDBTreeItem<?, ?> item) {
        return of(item, null);
    }

    /**
     * 将统一树节点适配为终端目标，并指定作用域名称。
     *
     * @param item   统一树节点
     * @param scope  作用域名称，为空时使用节点默认作用域
     * @return 终端目标
     */
    public static ShellTerminalTarget of(ShellDBTreeItem<?, ?> item, String scope) {
        return new ShellTerminalTarget() {

            @Override
            public Object source() {
                return item;
            }

            @Override
            public DBDialect getDialect() {
                return item.getDialect();
            }

            @Override
            public ShellBaseClient client() {
                return item.client();
            }

            @Override
            public ShellConnect connect() {
                return item.connect();
            }

            @Override
            public String scope() {
                if (scope != null) {
                    return scope;
                }
                // 作用域节点自报本层维度：模式节点报模式名，库节点与根节点报库名。
                // 不能直接取 dbName()：模式节点没有库维度，沿父链拿到的是所属库名，
                // 终端会把库名当成模式名（提示符显示库、语句限定也按库名补模式）。
                String schema = item.schema();
                if (item.getDialect() == DBDialect.TRINO) {
                    return schema != null ? item.dataScope() : item.dbName();
                }
                return schema != null ? schema : item.dbName();
            }

            @Override
            public String database() {
                if (item instanceof ShellDBSchemaTreeItem schemaItem) {
                    return schemaItem.dbName();
                }
                return null;
            }

            @Override
            public String connectName() {
                return item.connectName();
            }

            @SuppressWarnings("unchecked")
            @Override
            public DBTerminalPane newTerminalPane() {
                Object client = item.client();
                String scope = this.scope();
                // 达梦：模式终端
                if (item.getDialect() == DBDialect.DAMENG) {
                    DamengTerminalPane pane = new DamengTerminalPane();
                    pane.init((ShellDamengClient) client, scope);
                    return finish(pane);
                }
                // DB2：模式终端
                if (item.getDialect() == DBDialect.DB2) {
                    Db2TerminalPane pane = new Db2TerminalPane();
                    pane.init((ShellDb2Client) client, scope);
                    return finish(pane);
                }
                // Firebird：模式终端
                if (item.getDialect() == DBDialect.FIREBIRD) {
                    FirebirdTerminalPane pane = new FirebirdTerminalPane();
                    pane.init((ShellFirebirdClient) client, scope);
                    return finish(pane);
                }
                // MariaDB：数据库终端
                if (item.getDialect() == DBDialect.MARIADB) {
                    MariadbTerminalPane pane = new MariadbTerminalPane();
                    pane.init((ShellMariadbClient) client, scope);
                    return finish(pane);
                }
                // TiDB：数据库终端
                if (item.getDialect() == DBDialect.TIDB) {
                    TidbTerminalPane pane = new TidbTerminalPane();
                    pane.init((ShellTidbClient) client, scope);
                    return finish(pane);
                }
                // Dolt：数据库终端
                if (item.getDialect() == DBDialect.DOLT) {
                    DoltTerminalPane pane = new DoltTerminalPane();
                    pane.init((ShellDoltClient) client, scope);
                    return finish(pane);
                }
                // GreatSQL：数据库终端
                if (item.getDialect() == DBDialect.GREATSQL) {
                    GreatsqlTerminalPane pane = new GreatsqlTerminalPane();
                    pane.init((ShellGreatsqlClient) client, scope);
                    return finish(pane);
                }
                // OceanBase：数据库终端
                if (item.getDialect() == DBDialect.OCEANBASE) {
                    OceanbaseTerminalPane pane = new OceanbaseTerminalPane();
                    pane.init((ShellOceanbaseClient) client, scope);
                    return finish(pane);
                }
                // PolarDB-X：数据库终端
                if (item.getDialect() == DBDialect.POLARDBX) {
                    PolardbxTerminalPane pane = new PolardbxTerminalPane();
                    pane.init((ShellPolardbxClient) client, scope);
                    return finish(pane);
                }
                // MySQL：数据库终端
                if (item.getDialect() == DBDialect.MYSQL) {
                    MysqlTerminalPane pane = new MysqlTerminalPane();
                    pane.init((ShellMysqlClient) client, scope);
                    return finish(pane);
                }
                // Oracle：模式终端
                if (item.getDialect() == DBDialect.ORACLE) {
                    OracleTerminalPane pane = new OracleTerminalPane();
                    pane.init((ShellOracleClient) client, scope);
                    return finish(pane);
                }
                // PostgreSQL：模式终端
                if (item.getDialect() == DBDialect.POSTGRESQL) {
                    PostgresqlTerminalPane pane = new PostgresqlTerminalPane();
                    pane.init((ShellPostgresqlClient) client, this.database(), scope);
                    return finish(pane);
                }
                // OpenGauss：模式终端
                if (item.getDialect() == DBDialect.OPENGAUSS) {
                    OpenGaussTerminalPane pane = new OpenGaussTerminalPane();
                    pane.init((ShellOpenGaussClient) client, this.database(), scope);
                    return finish(pane);
                }
                // Kingbase：模式终端
                if (item.getDialect() == DBDialect.KINGBASE) {
                    KingbaseTerminalPane pane = new KingbaseTerminalPane();
                    pane.init((ShellKingbaseClient) client, this.database(), scope);
                    return finish(pane);
                }
                // CockroachDB：模式终端
                if (item.getDialect() == DBDialect.COCKROACHDB) {
                    CockroachDBTerminalPane pane = new CockroachDBTerminalPane();
                    pane.init((ShellCockroachDBClient) client, this.database(), scope);
                    return finish(pane);
                }
                // SQLServer：模式终端
                if (item.getDialect() == DBDialect.IRIS) {
                    IrisTerminalPane pane = new IrisTerminalPane();
                    pane.init((ShellIrisClient) client, this.database(), scope);
                    return finish(pane);
                }
                if (item.getDialect() == DBDialect.SQLSERVER) {
                    SqlServerTerminalPane pane = new SqlServerTerminalPane();
                    // 库与模式分层，且连接按库划分：库用于取连接，模式用于语句限定
                    pane.init((ShellSqlServerClient) client, this.database(), scope);
                    return finish(pane);
                }
                // H2：数据库终端
                if (item.getDialect() == DBDialect.H2) {
                    ShellH2TerminalPane pane = new ShellH2TerminalPane();
                    pane.init((ShellH2Client) client, scope);
                    return finish(pane);
                }
                // HSQLDB：数据库终端
                if (item.getDialect() == DBDialect.HSQLDB) {
                    ShellHsqldbTerminalPane pane = new ShellHsqldbTerminalPane();
                    pane.init((ShellHsqldbClient) client, scope);
                    return finish(pane);
                }
                // Derby：数据库终端
                if (item.getDialect() == DBDialect.DERBY) {
                    ShellDerbyTerminalPane pane = new ShellDerbyTerminalPane();
                    pane.init((ShellDerbyClient) client, scope);
                    return finish(pane);
                }
                // 通用 JDBC：数据库终端
                if (item.getDialect() == DBDialect.JDBC) {
                    ShellJdbcTerminalPane pane = new ShellJdbcTerminalPane();
                    pane.init((ShellJdbcClient) client, item.dbName(), item.schema());
                    return finish(pane);
                }
                // Access：数据库终端
                if (item.getDialect() == DBDialect.ACCESS) {
                    ShellAccessTerminalPane pane = new ShellAccessTerminalPane();
                    pane.init((ShellAccessClient) client, scope);
                    return finish(pane);
                }
                // Phoenix：模式终端
                if (item.getDialect() == DBDialect.PHOENIX) {
                    ShellPhoenixTerminalPane pane = new ShellPhoenixTerminalPane();
                    pane.init((ShellPhoenixClient) client, scope);
                    return finish(pane);
                }
                // CrateDB：模式终端
                if (item.getDialect() == DBDialect.CRATEDB) {
                    ShellCrateDBTerminalPane pane = new ShellCrateDBTerminalPane();
                    pane.init((ShellCrateDBClient) client, scope);
                    return finish(pane);
                }
                // ClickHouse：数据库终端
                if (item.getDialect() == DBDialect.CLICKHOUSE) {
                    ClickhouseTerminalPane pane = new ClickhouseTerminalPane();
                    pane.init((ShellClickhouseClient) client, scope);
                    return finish(pane);
                }
                if (item.getDialect() == DBDialect.TDENGINE) {
                    TdengineTerminalPane pane = new TdengineTerminalPane();
                    pane.init((ShellTdengineClient) client, scope);
                    return finish(pane);
                }
                // InfluxDB：数据库终端
                if (item.getDialect() == DBDialect.INFLUXDB) {
                    ShellInfluxdbTerminalPane pane = new ShellInfluxdbTerminalPane();
                    pane.init((ShellInfluxdbClient) client, scope);
                    return finish(pane);
                }
                // QuestDB：数据库终端
                if (item.getDialect() == DBDialect.QUESTDB) {
                    ShellQuestdbTerminalPane pane = new ShellQuestdbTerminalPane();
                    pane.init((ShellQuestdbClient) client, scope);
                    return finish(pane);
                }
                // Hive：数据库终端
                if (item.getDialect() == DBDialect.HIVE) {
                    ShellHiveTerminalPane pane = new ShellHiveTerminalPane();
                    pane.init((ShellHiveClient) client, scope);
                    return finish(pane);
                }
                // Trino：schema 终端，作用域为 catalog/schema
                if (item.getDialect() == DBDialect.TRINO) {
                    ShellTrinoTerminalPane pane = new ShellTrinoTerminalPane();
                    pane.init((ShellTrinoClient) client, scope);
                    return finish(pane);
                }
                // SQLite：数据库终端
                if (item.getDialect() == DBDialect.DUCKDB) {
                    ShellDuckdbTerminalPane pane = new ShellDuckdbTerminalPane();
                    pane.init((ShellDuckdbClient) client, scope);
                    return finish(pane);
                }
                ShellSqliteTerminalPane pane = new ShellSqliteTerminalPane();
                pane.init((ShellSqliteClient) client, scope);
                return finish(pane);
            }
        };
    }

    /**
     * 初始化终端面板通用属性。
     *
     * @param pane 终端面板
     * @return 终端面板
     */
    private static DBTerminalPane finish(DBTerminalPane pane) {
        pane.setEditable(false);
        FlexUtil.flexWidth(pane, "100%");
        FlexUtil.flexHeight(pane, "100%");
        return pane;
    }
}
