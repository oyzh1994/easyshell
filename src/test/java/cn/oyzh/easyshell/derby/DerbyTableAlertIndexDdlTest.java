package cn.oyzh.easyshell.derby;

import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.table.DerbyTableAlertSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.derby.object.DerbyIndex;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.domain.ShellConnect;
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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Derby 改表时索引 DDL 归一化回归测试。
 *
 * <p>设计页索引定义是可编辑文本，可能残留旧表名、大小写不一致或未限定模式。
 * 生成器必须以当前表的模式/名称重写 CREATE INDEX，并把 DROP 放在改字段前、CREATE 放在改名后。</p>
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class DerbyTableAlertIndexDdlTest {

    private static Path tempDir;
    private static ShellDerbyClient client;

    @BeforeClass
    public static void setUp() throws Throwable {
        DbDriverSupport.initializeDriverContext();
        tempDir = Files.createTempDirectory("easyshell-derby-alert-index-");
        ShellConnect connect = new ShellConnect();
        connect.setName("derby-alert-index");
        connect.setType(ShellPrototype.DERBY);
        connect.setOsType(ShellPrototype.DERBY);
        connect.setHost(tempDir.resolve("alert-index").toString());
        connect.setUser("APP");
        connect.setConnectTimeOut(10);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\ncreateIfMissing=true\n");
        client = new ShellDerbyClient(connect);
        client.start(10000);
        client.executeSqlSimple(null, client.schema(), "CREATE SCHEMA IDX_SCHEMA");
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

    private static DBTableCreateParam<DerbyTable> table(String schema, String name, String column) {
        DerbyTable table = new DerbyTable(name);
        table.setSchema(schema);
        DerbyColumn col = new DerbyColumn(column);
        col.setType("INTEGER");
        col.setTableName(name);
        DBTableCreateParam<DerbyTable> param = new DBTableCreateParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(List.of(col)));
        return param;
    }

    private static DBTableAlertParam<DerbyTable> alertParam(String schema, String table, String column,
                                                             String indexName, String indexDef) {
        DerbyTable source = new DerbyTable(table);
        source.setSchema(schema);
        source.setOriginalName(table);
        DerbyColumn col = new DerbyColumn(column);
        col.setType("INTEGER");
        col.setTableName(table);
        DerbyIndex index = new DerbyIndex(indexName);
        index.setTableName(table);
        index.setDefinition(indexDef);
        index.setCreated(true);
        DBTableAlertParam<DerbyTable> param = new DBTableAlertParam<>(source);
        param.setTable(source);
        param.setColumns(DBColumns.of(new ArrayList<>(List.of(col))));
        param.setIndexes(DBIndexs.of(new ArrayList<>(List.of(index))));
        return param;
    }

    @Test
    public void staleTableReferenceIsRewrittenToActualTable() {
        String table = "T_IDX_1";
        client.createTable(table("APP", table, "AA"));
        DBTableAlertParam<DerbyTable> param = alertParam("APP", table, "AA",
                "INDEX_STALE", "CREATE INDEX \"INDEX_STALE\" ON \"t1\" (\"AA\");");
        String generated = DerbyTableAlertSqlGenerator.generateSqlSingle(param, DerbyTableAlertSqlGenerator.class);
        assertTrue(generated, generated.toUpperCase(Locale.ROOT).contains("ON \"APP\".\"T_IDX_1\""));
        assertFalse(generated, generated.endsWith(";;"));

        client.alertTable(param);
        assertFalse(client.selectIndexes(client.indexesParam(null, "APP", table)).isEmpty());
    }

    @Test
    public void indexDdlIsSchemaQualifiedInNonDefaultSchema() {
        String schema = "IDX_SCHEMA";
        String table = "T_IDX_2";
        client.createTable(table(schema, table, "AA"));
        DBTableAlertParam<DerbyTable> param = alertParam(schema, table, "AA",
                "IDX_APP", "CREATE INDEX \"IDX_APP\" ON \"" + table + "\" (\"AA\");");
        String generated = DerbyTableAlertSqlGenerator.generateSqlSingle(param, DerbyTableAlertSqlGenerator.class);
        assertTrue(generated, generated.toUpperCase(Locale.ROOT).contains(
                "ON \"" + schema + "\".\"" + table + "\""));

        client.alertTable(param);
        assertFalse(client.selectIndexes(client.indexesParam(null, schema, table)).isEmpty());
    }

    @Test
    public void triggerDdlIsSchemaQualified() {
        String sql = "CREATE TRIGGER \"trg_a\" AFTER INSERT ON \"T1\" REFERENCING NEW AS N "
                + "FOR EACH ROW INSERT INTO LOG (ID) VALUES (N.ID)";
        String qualified = DerbyGeneratorUtil.qualifyCreateTrigger(sql, "APP");
        assertTrue(qualified, qualified.toUpperCase(Locale.ROOT).contains("TRIGGER \"APP\".\"TRG_A\""));
        assertTrue(qualified, qualified.toUpperCase(Locale.ROOT).contains("ON \"APP\".\"T1\""));
    }

    @Test
    public void indexCreatedAfterTableRenameUsesNewName() {
        String schema = "APP";
        client.createTable(table(schema, "OLD_IDX_NAME", "AA"));
        DBTableAlertParam<DerbyTable> param = alertParam(schema, "OLD_IDX_NAME", "AA",
                "INDEX_RENAMED", "CREATE INDEX \"INDEX_RENAMED\" ON \"OLD_IDX_NAME\" (\"AA\");");
        param.setTableName("NEW_IDX_NAME");
        String generated = DerbyTableAlertSqlGenerator.generateSqlSingle(param, DerbyTableAlertSqlGenerator.class);
        assertTrue(generated, generated.indexOf("RENAME TABLE") < generated.indexOf("CREATE INDEX"));
        assertTrue(generated, generated.toUpperCase(Locale.ROOT).contains("ON \"APP\".\"NEW_IDX_NAME\""));

        client.alertTable(param);
        assertFalse(client.selectIndexes(client.indexesParam(null, schema, "NEW_IDX_NAME")).isEmpty());
    }
}
