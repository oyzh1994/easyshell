package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.fx.db.ShellDBSelectTextField;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.h2.object.H2ForeignKey;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.table.DBTableComboBox;
import javafx.application.Platform;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * H2 非默认模式下新增外键的引用表作用域场景。
 *
 * <p>H2 没有“引用库”，外键设计页隐藏了该列；若模型不把引用模式落库，
 * 引用表下拉会固定查询连接默认模式（PUBLIC），非默认模式父表不可见，
 * 用户看到的现象就是“新增外键时表是空的”。本场景锁定模式回退、
 * 下拉查询作用域、DDL 限定与空子表 ALTER 回读四个环节。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ForeignKeySchemaScopeScenario implements Scenario {

    private static final String NAME = "foreign-key-schema-scope";

    private static final String SCHEMA = "QA_FK_SCOPE";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        if (driver.dialect() != DBDialect.H2) {
            ScenarioAssert.skip(driver, matrix, NAME, "scope-fallback",
                    driver.id() + " 不适用：H2 单库多模式外键作用域");
            return;
        }
        JavaFxToolkitSupport.ensureStarted();
        String parent = context.table("FK_SCOPE_PARENT");
        String child = context.table("FK_SCOPE_CHILD");
        String qualifiedParent = driver.quote(SCHEMA) + "." + driver.quote(parent);
        String qualifiedChild = driver.quote(SCHEMA) + "." + driver.quote(child);
        driver.execute("CREATE SCHEMA IF NOT EXISTS " + driver.quote(SCHEMA));
        driver.execute("DROP TABLE IF EXISTS " + qualifiedChild);
        driver.execute("DROP TABLE IF EXISTS " + qualifiedParent);
        try {
            driver.execute("CREATE TABLE " + qualifiedParent + " (\"ID\" INTEGER PRIMARY KEY)");
            // 子表刻意不插入任何数据，锁定“空表新增外键”路径。
            driver.execute("CREATE TABLE " + qualifiedChild
                    + " (\"ID\" INTEGER PRIMARY KEY, \"PARENT_ID\" INTEGER)");

            ScenarioAssert.check(driver, matrix, NAME, "scope-fallback", () -> {
                H2ForeignKey foreignKey = new H2ForeignKey("fk_scope");
                foreignKey.setDbName(SCHEMA);
                ScenarioAssert.equals(SCHEMA, foreignKey.getReferencedDatabase(),
                        "新增外键未回退到当前模式");
                foreignKey.setReferencedDatabase("OTHER");
                ScenarioAssert.equals("OTHER", foreignKey.getReferencedDatabase(),
                        "显式引用模式未保留");
            });

            ScenarioAssert.checkThrows(driver.id(), matrix, NAME, "dropdown-scope", () ->
                    this.assertDropdownScope(parent));

            DBTableAlertParam<H2Table> param = this.alertParam(child, parent);
            ScenarioAssert.check(driver, matrix, NAME, "preview-qualified", () -> {
                String sql = driver.previewAlter(param);
                ScenarioAssert.isTrue(sql.contains(driver.quote(SCHEMA) + "." + driver.quote(parent)),
                        "外键 DDL 未限定引用模式: " + sql);
            });

            ScenarioAssert.check(driver, matrix, NAME, "empty-child-alter", () ->
                    driver.saveAlter(param, child));

            ScenarioAssert.check(driver, matrix, NAME, "readback", () -> {
                List<DBForeignKey> loaded = driver.client().selectForeignKeys(
                        new DBForeignKeySelectParam(null, SCHEMA, child));
                H2ForeignKey foreignKey = loaded.stream()
                        .filter(item -> "fk_scope_empty".equalsIgnoreCase(item.getName()))
                        .filter(H2ForeignKey.class::isInstance)
                        .map(H2ForeignKey.class::cast)
                        .findFirst()
                        .orElse(null);
                ScenarioAssert.isTrue(foreignKey != null, "空子表新增外键后回读缺失");
                if (foreignKey != null) {
                    ScenarioAssert.equals(SCHEMA, foreignKey.explicitReferencedSchema(),
                            "回读外键丢失引用模式");
                    ScenarioAssert.equals(parent, foreignKey.getReferencedTable(),
                            "回读外键引用表不正确");
                }
            });
        } finally {
            driver.execute("DROP TABLE IF EXISTS " + qualifiedChild);
            driver.execute("DROP TABLE IF EXISTS " + qualifiedParent);
        }
    }

    /**
     * 引用表下拉必须按当前模式查询，而不是连接默认模式。
     *
     * @param parent 父表名
     */
    private void assertDropdownScope(String parent) throws Throwable {
        runFx(() -> {
            List<String[]> calls = new ArrayList<>();
            DBClient trackingClient = (DBClient) Proxy.newProxyInstance(
                    DBClient.class.getClassLoader(), new Class[]{DBClient.class},
                    (proxy, method, args) -> {
                        if ("selectTablesSimple".equals(method.getName())) {
                            calls.add(new String[]{(String) args[0], (String) args[1]});
                            return List.of(new H2Table(parent));
                        }
                        if ("getDialect".equals(method.getName())) {
                            return DBDialect.H2;
                        }
                        return null;
                    });
            H2ForeignKey foreignKey = new H2ForeignKey();
            foreignKey.setDbName(SCHEMA);
            ShellDBSelectTextField field = ShellDBForeignKeyControlHelper.referencedTableControl(
                    foreignKey, trackingClient);
            ScenarioAssert.isTrue(field.getAllItems().contains(parent),
                    "引用表下拉未列出当前模式下的父表: " + field.getAllItems());
            ScenarioAssert.equals(1, calls.size(), "引用表下拉查询次数不正确");
            ScenarioAssert.isTrue(calls.get(0)[0] == null, "H2 不应传数据库名查询表");
            ScenarioAssert.equals(SCHEMA, calls.get(0)[1], "引用表下拉未按当前模式查询");
        });
    }

    /**
     * 构造非默认模式下空子表新增外键的改表参数。
     *
     * @param child  子表名
     * @param parent 父表名
     * @return 改表参数
     */
    private DBTableAlertParam<H2Table> alertParam(String child, String parent) {
        H2Table table = new H2Table(child);
        table.setSchema(SCHEMA);
        table.setDbName(SCHEMA);
        table.setOriginalName(child);
        H2Column column = new H2Column("PARENT_ID");
        column.setSchema(SCHEMA);
        column.setDbName(SCHEMA);
        column.setTableName(child);
        column.setType("INTEGER");

        H2ForeignKey foreignKey = new H2ForeignKey("fk_scope_empty");
        foreignKey.setSchema(SCHEMA);
        foreignKey.setDbName(SCHEMA);
        foreignKey.setCreated(true);
        foreignKey.setColumns(List.of("PARENT_ID"));
        foreignKey.setReferencedDatabase(SCHEMA);
        foreignKey.setReferencedTable(parent);
        foreignKey.setReferencedColumns(List.of("ID"));

        DBTableAlertParam<H2Table> param = new DBTableAlertParam<>(table);
        param.setTable(table);
        param.setColumns(DBColumns.of(new ArrayList<>(List.of(column))));
        param.setForeignKeys(DBForeignKeys.of(new ArrayList<>(List.of(foreignKey))));
        return param;
    }

    /**
     * 在 FX 线程执行断言。
     *
     * @param action 断言动作
     * @throws Throwable 断言异常
     */
    private static void runFx(ScenarioAssert.ThrowingRunnable action) throws Throwable {
        CountDownLatch latch = new CountDownLatch(1);
        Throwable[] error = new Throwable[1];
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error[0] = ex;
            } finally {
                latch.countDown();
            }
        });
        if (!latch.await(20, TimeUnit.SECONDS)) {
            throw new IllegalStateException("JavaFX 断言超时");
        }
        if (error[0] != null) {
            throw error[0];
        }
    }
}
