package cn.oyzh.easyshell.postgresql;

import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.data.postgresql.handler.ShellPostgresqlDataDumpHandler;
import cn.oyzh.easyshell.data.postgresql.handler.ShellPostgresqlDataRunSqlFileHandler;
import cn.oyzh.fx.db.param.DBRecordSelectParam;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.object.PostgresqlRecordPrimaryKey;
import cn.oyzh.easyshell.postgresql.object.PostgresqlSchema;
import cn.oyzh.easyshell.postgresql.object.PostgresqlTypeDefinition;
import org.junit.AfterClass;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.param.DBTypeSelectParam;

/**
 * PostgreSQL 自定义类型转储集成测试。
 *
 * @author oyzh
 * @since 2026-11-25
 */
public class PostgresqlCustomTypeIntegrationTest {

    private static final String SOURCE_SCHEMA = "EASYSHELL_PG_TYPE_SRC";
    private static final String TARGET_SCHEMA = "EASYSHELL_PG_TYPE_DST";
    private static final String TABLE = "CUSTOM_TYPE_TABLE";

    private static ShellPostgresqlClient client;

    /**
     * 初始化测试环境
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        String host = System.getProperty("pg.host", System.getenv().getOrDefault("PG_HOST", "127.0.0.1"));
        int port = Integer.parseInt(System.getProperty("pg.port", System.getenv().getOrDefault("PG_PORT", "15432")));
        String user = System.getProperty("pg.user", System.getenv().getOrDefault("PG_USER", "postgres"));
        String password = System.getProperty("pg.password", System.getenv().getOrDefault("PG_PASSWORD", "postgres@2026"));
        Assume.assumeTrue("PostgreSQL endpoint is not reachable", isReachable(host, port));
        Assume.assumeFalse("PostgreSQL password was not provided", password.isBlank());
        ShellJdbcDriverContext.initialize();

        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.POSTGRESQL);
        connect.setHost(host + ":" + port);
        connect.setUser(user);
        connect.setPassword(password);
        connect.setConnectTimeOut(5);
        client = new ShellPostgresqlClient(connect);
        client.start(5000);
        assertTrue(client.isConnected());
        recreateSchema(SOURCE_SCHEMA);
        recreateSchema(TARGET_SCHEMA);
    }

    /**
     * 清理测试环境
     */
    @AfterClass
    public static void tearDown() {
        if (client != null) {
            for (String schema : List.of(SOURCE_SCHEMA, TARGET_SCHEMA)) {
                if (client.existSchema(null, schema)) {
                    client.dropSchema(null, schema);
                }
            }
            client.close();
        }
    }

    /**
     * 执行dumps范围OrderedCompositeTypes处理
     *
     * @throws Exception 异常
     */
    @Test
    public void dumpsRangeAndOrderedCompositeTypes() throws Exception {
        client.executeSqlSimple(null, SOURCE_SCHEMA, """
                CREATE TYPE "mood" AS ENUM ('happy', 'sad');
                CREATE DOMAIN "positive_int" AS int CHECK (VALUE > 0);
                CREATE TYPE "address" AS (street text, zip int);
                CREATE TYPE "price_range" AS RANGE (subtype = numeric);
                CREATE TYPE "order_line" AS (price "price_range", addr "address");
                CREATE TABLE "CUSTOM_TYPE_TABLE" (
                    id int PRIMARY KEY,
                    mood "mood",
                    pos "positive_int",
                    addr "address",
                    price "price_range",
                    line "order_line"
                );
                INSERT INTO "CUSTOM_TYPE_TABLE" VALUES
                    (1, 'happy', 5, ROW('Main St', 10001),
                     '[1.5,2.5)'::"price_range",
                     ROW('[1.5,2.5)'::"price_range", ROW('Main St', 10001)::"address"));
                """);

                List<PostgresqlTypeDefinition> types = client.selectTypes(new DBTypeSelectParam(null, SOURCE_SCHEMA));
        String sourceDdl = String.join("\n", types.stream()
                .map(PostgresqlTypeDefinition::getCreateDefinition).toList());
        assertTrue(sourceDdl, sourceDdl.contains("AS ENUM"));
        assertTrue(sourceDdl, sourceDdl.contains("CREATE DOMAIN"));
        assertTrue(sourceDdl, sourceDdl.contains("AS RANGE (SUBTYPE = numeric)"));
        assertTrue(types.stream().anyMatch(type -> PostgresqlTypeDefinition.OBJECT_TYPE_RANGE
                .equals(type.getObjectType())));
        int priceRangeIndex = sourceDdl.indexOf("AS RANGE (SUBTYPE = numeric)");
        int orderLineIndex = sourceDdl.indexOf(
                "CREATE TYPE \"" + SOURCE_SCHEMA + "\".\"order_line\"");
        assertTrue(sourceDdl, priceRangeIndex >= 0);
        assertTrue(sourceDdl, orderLineIndex > priceRangeIndex);

        Path dumpFile = Files.createTempFile("easyshell-pg-custom-type-", ".sql");
        ShellPostgresqlDataDumpHandler dumpHandler =
                new ShellPostgresqlDataDumpHandler(client, SOURCE_SCHEMA);
        dumpHandler.setDumpType((byte) 1);
        dumpHandler.setDataType((byte) 0);
        dumpHandler.dumpFile(dumpFile.toFile());
        dumpHandler.setContinueWithErrors(false);
        dumpHandler.doAction();

        ShellPostgresqlDataRunSqlFileHandler runHandler =
                new ShellPostgresqlDataRunSqlFileHandler(client, TARGET_SCHEMA);
        runHandler.setContinueWithErrors(false);
        runHandler.setFile(dumpFile.toFile());
        runHandler.doAction();

        String dump = Files.readString(dumpFile, StandardCharsets.UTF_8);
        assertTrue(dump, dump.contains("-- Custom types"));
        assertTrue(dump, dump.contains("AS RANGE"));
        List<PostgresqlTypeDefinition> targetTypes = client.selectTypes(new DBTypeSelectParam(null, TARGET_SCHEMA));
        assertTrue(targetTypes.stream().anyMatch(type -> type.getCreateDefinition().contains("AS RANGE")));
        assertTrue(client.selectFunctions(null, TARGET_SCHEMA).stream()
                .noneMatch(function -> function.getName().startsWith("price_")));
        assertEquals(1, client.selectRecordCount(selectParamFor(TARGET_SCHEMA, TABLE)));
    }

    /**
     * 执行recreateSchema处理
     *
     * @param schema 参数
     */
    private static void recreateSchema(String schema) {
        if (client.existSchema(null, schema)) {
            client.dropSchema(null, schema);
        }
        PostgresqlSchema postgresqlSchema = new PostgresqlSchema();
        postgresqlSchema.setName(schema);
        client.createSchema(postgresqlSchema);
    }

    /**
     * 查询参数For
     *
     * @param schema 参数
     * @param table 表
     * @return 处理结果
     */
    private static DBRecordSelectParam<PostgresqlColumn, PostgresqlRecordPrimaryKey> selectParamFor(String schema, String table) {
        DBRecordSelectParam<PostgresqlColumn, PostgresqlRecordPrimaryKey> param = new DBRecordSelectParam<>(null, schema);
        param.setSchema(schema);
        param.setTableName(table);
        param.setStart(0L);
        param.setLimit(10L);
        return param;
    }

    /**
     * 判断是否为Reachable
     *
     * @param host 主机
     * @param port 端口
     * @return 是否满足条件
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
