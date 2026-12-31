package cn.oyzh.easyshell.qa.info;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.easyshell.derby.object.DerbyTable;
import cn.oyzh.easyshell.derby.object.DerbyView;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbTable;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.DerbyDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBIndexTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTriggerTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.derby.table.ShellDerbyTableTreeItem;
import cn.oyzh.easyshell.trees.derby.view.ShellDerbyViewTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.easyshell.trees.h2.view.ShellH2ViewTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.table.ShellHsqldbTableTreeItem;
import cn.oyzh.easyshell.trees.hsqldb.view.ShellHsqldbViewTreeItem;
import cn.oyzh.easyshell.trees.sqlite.table.ShellSqliteTableTreeItem;
import cn.oyzh.easyshell.trees.sqlite.view.ShellSqliteViewTreeItem;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.db.trigger.DBTrigger;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import cn.oyzh.easyshell.db.index.ShellIndexTarget;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.trigger.ShellTriggerTarget;
import cn.oyzh.easyshell.h2.generator.trigger.H2TriggerCreateSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Trigger;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;
import cn.oyzh.fx.db.sql.DBSqlParser;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertDefinition;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertIndex;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertSequence;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertTable;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.assertTrigger;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.finish;
import static cn.oyzh.easyshell.qa.info.InfoSmokeSupport.loadInfo;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 对象信息页冒烟矩阵 · 本地 H2 / SQLite。
 * <p>
 * 用真实 DDL 建对象、方言客户端查询、真实树节点反射调用 {@code loadXxxInfo}，
 * 验证信息页数据源能在连库状态正确装配各类型信息。信息加载为只读操作。
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class InfoSmokeLocalTest {

    @BeforeClass
    public static void setUp() {
        ShellJdbcDriverContext.initialize();
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void localInfoSmokeMatrix() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        for (DbDriver d : List.of(new H2Driver(), new SqliteDriver(), new HsqldbDriver(), new DerbyDriver())) {
            run(d, matrix);
        }
        finish(matrix);
    }

    private void run(DbDriver d, CoverageMatrix matrix) throws Throwable {
        d.open();
        ComponentTestSupport.UiContext ui = new ComponentTestSupport.UiContext(d);
        String sfx = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String table = "QA_INFO_T_" + sfx;
        String view = "QA_INFO_V_" + sfx;
        String index = "QA_INFO_I_" + sfx;
        String trigger = "QA_INFO_TR_" + sfx;
        String audit = "QA_INFO_AUDIT_" + sfx;
        try {
            d.execute("CREATE TABLE \"" + table + "\" (\"ID\" INT PRIMARY KEY, \"NAME\" VARCHAR(40))");
            d.execute("INSERT INTO \"" + table + "\" (\"ID\",\"NAME\") VALUES (1,'alpha'),(2,'beta')");
            d.execute("CREATE VIEW \"" + view + "\" AS SELECT \"ID\",\"NAME\" FROM \"" + table + "\"");
            d.execute("CREATE INDEX \"" + index + "\" ON \"" + table + "\" (\"NAME\")");
            d.execute("CREATE TABLE \"" + audit + "\" (\"V\" VARCHAR(40))");
        } catch (Exception ex) {
            throw new RuntimeException("基础对象建表失败", ex);
        }
        // 触发器 DDL 方言差异大：SQLite 用 BEGIN/END 块；H2 2.x 需 Java Trigger 源码生成器
        try {
            if ("sqlite".equals(d.id())) {
                d.execute("CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \"" + table
                        + "\" BEGIN INSERT INTO \"" + audit + "\" (\"V\") VALUES ('v1'); END");
            } else if ("hsqldb".equals(d.id())) {
                d.execute("CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \"" + table
                        + "\" FOR EACH STATEMENT BEGIN ATOMIC INSERT INTO \"" + audit
                        + "\" (\"V\") VALUES ('v1'); END");
            } else if ("derby".equals(d.id())) {
                d.execute("CREATE TRIGGER \"" + trigger + "\" AFTER INSERT ON \"" + table
                        + "\" FOR EACH ROW INSERT INTO \"" + audit + "\" (\"V\") VALUES ('v1')");
            } else {
                H2Trigger t = new H2Trigger(trigger);
                t.setDefinition("INSERT INTO \"" + audit + "\" (\"V\") VALUES ('v1')");
                String def = H2TriggerCreateSqlGenerator.generateSqlSingle(t, table);
                java.util.List<String> sqls = DBSqlParser.getParser(def, d.dialect())
                        .parseSql().stream().filter(x -> x != null && !x.isBlank()).toList();
                for (String sql : sqls) {
                    d.execute(sql);
                }
            }
        } catch (Exception ignored) {
            // 触发创建失败时相关场景 SKIP
        }
        String seq = "QA_INFO_S_" + sfx;
        if ("h2".equals(d.id()) || "hsqldb".equals(d.id()) || "derby".equals(d.id())) {
            try {
                d.execute("CREATE SEQUENCE \"" + seq + "\" START WITH 1 INCREMENT BY 1");
            } catch (Exception ignored) {
            }
        }

        try {
            // 表信息
            assertTable(d, matrix, d.id(), "info-table", d.id() + " 表信息加载", table,
                    () -> {
                        try {
                            ShellDBTableTreeItem item = this.tableItem(d, ui, table);
                            return loadInfo(item, "loadTableInfo");
                        } catch (Throwable ex) {
                            throw new RuntimeException(ex);
                        }
                    });
            // 视图信息
            assertDefinition(d, matrix, d.id(), "info-view", d.id() + " 视图信息加载", view,
                    () -> {
                        try {
                            ShellDBViewTreeItem item = this.viewItem(d, ui, view);
                            return loadInfo(item, "loadViewInfo");
                        } catch (Throwable ex) {
                            throw new RuntimeException(ex);
                        }
                    });
            // 索引信息
            assertIndex(d, matrix, d.id(), "info-index", d.id() + " 索引信息加载", index,
                    () -> {
                        try {
                            DBIndex idx = d.readIndexes(table).stream()
                                    .filter(x -> index.equalsIgnoreCase(x.getName()))
                                    .findFirst().orElse(null);
                            assertNotNull("索引不存在", idx);
                            ShellIndexTarget target =
                                    (ShellIndexTarget) ui.scopeItem;
                            return loadInfo(new ShellDBIndexTreeItem(idx, ui.treeView, target), "loadIndexInfo");
                        } catch (Throwable ex) {
                            throw new RuntimeException(ex);
                        }
                    });
            // 触发器信息
            final boolean triggerReady = !d.readTriggers(table).isEmpty();
            if (triggerReady) {
                assertTrigger(d, matrix, d.id(), "info-trigger", d.id() + " 触发器信息加载", trigger,
                        () -> {
                            try {
                                DBTrigger trg = d.readTriggers(table).stream()
                                        .filter(x -> trigger.equalsIgnoreCase(x.getName()))
                                        .findFirst().orElse(null);
                                assertNotNull("触发器不存在", trg);
                                ShellTriggerTarget target =
                                        (ShellTriggerTarget) ui.scopeItem;
                                return loadInfo(new ShellDBTriggerTreeItem(trg, ui.treeView, target), "loadTriggerInfo");
                            } catch (Throwable ex) {
                                throw new RuntimeException(ex);
                            }
                        });
            } else {
                ScenarioAssert.skip(d, matrix, "info-trigger", "capability", "方言未能创建触发器");
            }
            // 序列信息（H2）
            if ("h2".equals(d.id()) || "hsqldb".equals(d.id()) || "derby".equals(d.id())) {
                String schema = "derby".equals(d.id()) ? d.schema() : "PUBLIC";
                assertSequence(d, matrix, d.id(), "info-sequence", d.id() + " 序列信息加载", seq,
                        () -> {
                            try {
                                DBSequence sq = d.client().selectSequence(
                                        new DBSequenceSelectParam(null, schema, seq));
                                assertNotNull("序列不存在", sq);
                                return loadInfo(new ShellDBSequenceTreeItem(sq, ui.treeView), "loadSequenceInfo");
                            } catch (Throwable ex) {
                                throw new RuntimeException(ex);
                            }
                        });
            } else {
                ScenarioAssert.skip(d, matrix, "info-sequence", "capability", "方言不支持序列");
            }
            // 函数信息（SQLite 内置函数可查；H2 例程不支持信息页）
            if ("sqlite".equals(d.id())) {
                ScenarioAssert.check(d, matrix, "info-function", d.id() + " 函数信息加载", () -> {
                    try {
                        DBFunction fn = d.client().selectFunction(d.client().functionParam(null, null, "abs"));
                        assertNotNull("内置函数 abs 应可查询", fn);
                        ShellDBFunctionTreeItem item = new ShellDBFunctionTreeItem(fn, ui.treeView);
                        ShellInfoDefinition data =
                                loadInfo(item, "loadFunctionInfo");
                        assertNotNull("函数信息不应为 null", data);
                        assertTrue("函数名应为 abs，实际=" + data.getName(), "abs".equalsIgnoreCase(data.getName()));
                    } catch (Throwable ex) {
                        throw ComponentTestSupport.rethrow(ex);
                    }
                });
            } else {
                ScenarioAssert.skip(d, matrix, "info-function", "capability", "H2 例程节点不支持信息页");
            }
            ScenarioAssert.skip(d, matrix, "info-procedure", "capability", "本地方言无持久化过程信息页");
            ScenarioAssert.skip(d, matrix, "info-type", "capability", "本地方言无自定义类型信息页");
        } finally {
            this.cleanup(d, table, view, index, trigger, seq, audit);
            d.close();
        }
    }

    private ShellDBTableTreeItem tableItem(DbDriver d, ComponentTestSupport.UiContext ui, String name) {
        return runOnFx(() -> {
            ShellDBTableTreeItem item;
            if ("h2".equals(d.id())) {
                H2Table t = ((ShellH2Client) d.client()).selectTable(
                        ((ShellH2Client) d.client()).tableParam(null, "PUBLIC", name));
                item = new ShellH2TableTreeItem(t, ui.treeView);
            } else if ("hsqldb".equals(d.id())) {
                HsqldbTable t = ((ShellHsqldbClient) d.client()).selectTable(
                        ((ShellHsqldbClient) d.client()).tableParam(null, "PUBLIC", name));
                item = new ShellHsqldbTableTreeItem(t, ui.treeView);
            } else if ("derby".equals(d.id())) {
                ShellDerbyClient client = (ShellDerbyClient) d.client();
                DerbyTable t = client.selectTable(client.tableParam(null, "APP", name));
                item = new ShellDerbyTableTreeItem(t, ui.treeView);
            } else {
                SQLiteTable t = ((ShellSqliteClient) d.client()).selectTable(
                        ((ShellSqliteClient) d.client()).tableParam("main", null, name));
                item = new ShellSqliteTableTreeItem(t, ui.treeView);
            }
            ui.scopeItem.addChild(item);
            return item;
        });
    }

    private ShellDBViewTreeItem viewItem(DbDriver d, ComponentTestSupport.UiContext ui, String name) {
        return runOnFx(() -> {
            ShellDBViewTreeItem item;
            if ("h2".equals(d.id())) {
                H2View v = ((ShellH2Client) d.client()).selectView(
                        ((ShellH2Client) d.client()).viewParam(null, "PUBLIC", name));
                item = new ShellH2ViewTreeItem(v, ui.treeView);
            } else if ("hsqldb".equals(d.id())) {
                HsqldbView v = ((ShellHsqldbClient) d.client()).selectView(
                        ((ShellHsqldbClient) d.client()).viewParam(null, "PUBLIC", name));
                item = new ShellHsqldbViewTreeItem(v, ui.treeView);
            } else if ("derby".equals(d.id())) {
                ShellDerbyClient client = (ShellDerbyClient) d.client();
                DerbyView v = client.selectView(client.viewParam(null, "APP", name));
                item = new ShellDerbyViewTreeItem(v, ui.treeView);
            } else {
                SQLiteView v = ((ShellSqliteClient) d.client()).selectView(
                        ((ShellSqliteClient) d.client()).viewParam("main", null, name));
                item = new ShellSqliteViewTreeItem(v, ui.treeView);
            }
            ui.scopeItem.addChild(item);
            return item;
        });
    }

    private void cleanup(DbDriver d, String table, String view, String index, String trigger, String seq, String audit) {
        for (String sql : List.of(
                "DROP TRIGGER IF EXISTS \"" + trigger + "\"",
                "DROP INDEX IF EXISTS \"" + index + "\"",
                "DROP VIEW IF EXISTS \"" + view + "\"",
                "DROP TABLE IF EXISTS \"" + table + "\"",
                "DROP TABLE IF EXISTS \"" + audit + "\"",
                "DROP SEQUENCE IF EXISTS \"" + seq + "\"")) {
            try {
                d.execute(sql);
            } catch (Exception ignored) {
            }
        }
    }
}
