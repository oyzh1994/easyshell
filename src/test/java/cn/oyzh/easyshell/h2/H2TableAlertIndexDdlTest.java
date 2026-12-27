package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.generator.table.H2TableAlertSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2Index;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.driver.DbDriverSupport;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;

/**
 * H2 改表时索引 DDL 归一化回归测试。
 *
 * <p>设计页索引定义是可编辑文本，可能残留旧表名、大小写不一致或未限定模式。
 * 原样拼进改表批次会报 {@code Table xxx not found}（H2 error 42102）。
 * 生成器必须以当前表的模式/名称重写 CREATE INDEX，并把 DROP 放在改字段前、CREATE 放在改名后。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class H2TableAlertIndexDdlTest {

    private static Path tempDir;
    private static ShellH2Client client;

    @BeforeClass
    public static void setUp() throws Throwable {
        DbDriverSupport.initializeDriverContext();
        tempDir = Files.createTempDirectory("easyshell-h2-alert-index-");
        ShellConnect connect = new ShellConnect();
        connect.setName("alert-index");
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(tempDir.resolve("alert-index.db").toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        client = new ShellH2Client(connect);
        client.start(5);
        client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA APP");
    }

    @AfterClass
    public static void tearDown() throws Throwable {
        try {
            if (client != null) {
                client.close();
            }
        } finally {
            if (tempDir != null && Files.exists(tempDir)) {
                Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
            }
        }
    }

    private static DBTableCreateParam<H2Table> table(String schema, String name, String column) {
        H2Table table = new H2Table(name);
        table.setDbName(schema);
        H2Column col = new H2Column(column);
        col.setType("INTEGER");
        col.setTableName(name);
        DBTableCreateParam<H2Table> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(col)));
        return param;
    }

    private static DBTableAlertParam<H2Table> alertParam(String schema, String table, String column,
                                                          String indexName, String indexDef) {
        H2Table source = new H2Table(table);
        source.setDbName(schema);
        source.setOriginalName(table);
        H2Column col = new H2Column(column);
        col.setType("INTEGER");
        col.setTableName(table);
        H2Index index = new H2Index(indexName);
        index.setTableName(table);
        index.setDefinition(indexDef);
        index.setCreated(true);
        DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(source);
        param.setTable(source);
        param.setColumns(DBColumns.of(new ArrayList<>(List.of(col))));
        param.setIndexes(DBIndexs.of(new ArrayList<>(List.of(index))));
        return param;
    }

    /**
     * 索引定义残留大小写不一致的旧表名时，改表仍按真实表创建索引。
     */
    @Test
    public void staleLowercaseTableReferenceIsRewrittenToActualTable() {
        String table = "T1";
        client.createTable(table("PUBLIC", table, "AA"));
        DBTableAlertParam<H2Table> param = alertParam("PUBLIC", table, "AA",
                "index_aeb4f", "CREATE INDEX \"index_aeb4f\" ON \"t1\" (\"AA\");");
        String generated = DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
        assertTrue(generated, generated.toUpperCase(Locale.ROOT).contains("ON \"PUBLIC\".\"T1\""));
        assertFalse(generated, generated.endsWith(";;"));

        client.alertTable(param);
        assertFalse(client.selectIndexes(client.indexesParam(null, "PUBLIC", table)).isEmpty());
    }

    /**
     * 非默认模式下的索引创建必须限定模式，不能落到 PUBLIC。
     */
    @Test
    public void indexDdlIsSchemaQualifiedInNonDefaultSchema() {
        String table = "APP_INDEX_TABLE";
        client.createTable(table("APP", table, "AA"));
        DBTableAlertParam<H2Table> param = alertParam("APP", table, "AA",
                "idx_app", "CREATE INDEX \"idx_app\" ON \"APP_INDEX_TABLE\" (\"AA\");");
        String generated = DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
        assertTrue(generated, generated.toUpperCase(Locale.ROOT).contains("ON \"APP\".\"APP_INDEX_TABLE\""));

        client.alertTable(param);
        assertFalse(client.selectIndexes(client.indexesParam(null, "APP", table)).isEmpty());
    }

    /**
     * 改表批次内创建触发器时，触发器名与表名都要限定模式。
     */
    @Test
    public void triggerDdlIsSchemaQualified() {
        String sql = "CREATE TRIGGER \"trg_a\" AFTER INSERT ON \"T1\" AS CALL \"java.lang.Object\"";
        String qualified = H2GeneratorUtil.qualifyCreateTrigger(sql, "APP");
        assertTrue(qualified, qualified.toUpperCase(Locale.ROOT).contains("TRIGGER \"APP\".\"TRG_A\""));
        assertTrue(qualified, qualified.toUpperCase(Locale.ROOT).contains("ON \"APP\".\"T1\""));
    }

    /**
     * 同一次改表重命名并新增索引时，CREATE INDEX 必须排在 RENAME 之后并指向新表名。
     */
    @Test
    public void indexCreatedAfterTableRenameUsesNewName() {
        client.createTable(table("PUBLIC", "OLD_NAME", "AA"));
        DBTableAlertParam<H2Table> param = alertParam("PUBLIC", "OLD_NAME", "AA",
                "index_renamed", "CREATE INDEX \"index_renamed\" ON \"t1\" (\"AA\");");
        param.setTableName("t1");
        String generated = DBTableAlertSqlGenerator.generateSqlSingle(param, H2TableAlertSqlGenerator.class);
        assertTrue(generated, generated.indexOf("RENAME TO \"t1\"") < generated.indexOf("CREATE INDEX"));
        assertTrue(generated, generated.toUpperCase(Locale.ROOT).contains("ON \"PUBLIC\".\"T1\""));

        client.alertTable(param);
        assertFalse(client.selectIndexes(client.indexesParam(null, "PUBLIC", "t1")).isEmpty());
    }
}
