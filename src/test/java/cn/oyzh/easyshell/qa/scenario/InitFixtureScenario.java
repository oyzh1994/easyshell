package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.SqlScriptSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * docker/init 脚本驱动的场景：从项目 docker/&lt;方言&gt;/init-table-design-deep.sql
 * 初始化复合主键、复合外键、检查、唯一索引和样例数据，再经 UI 表设计页保存路径改表。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class InitFixtureScenario implements Scenario {

    private static final String NAME = "init-fixture";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String prefix = context.table("INIT");
        String parent = prefix + "_PARENT";
        String child = prefix + "_CHILD";
        driver.dropTableIfExists(child);
        driver.dropTableIfExists(parent);
        try {
            Path script = Path.of("docker", driver.id(), "init-table-design-deep.sql");
            ScenarioAssert.check(driver, matrix, NAME, "script-exists", () ->
                    ScenarioAssert.isTrue(Files.exists(script), "缺少初始化脚本: " + script));
            String sql = Files.exists(script) ? this.read(script).replace("@PREFIX@", prefix) : "";
            ScenarioAssert.check(driver, matrix, NAME, "script-execute", () -> {
                List<String> statements = SqlScriptSupport.statements(sql);
                ScenarioAssert.isTrue(statements.size() >= 6, "初始化脚本语句过少: " + statements.size());
                statements.forEach(driver::execute);
            });

            ScenarioAssert.check(driver, matrix, NAME, "fixture-readback", () -> {
                List<DBColumn> columns = driver.readColumns(parent);
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(columns, "tenant_id") != null
                                && ScenarioAssert.findColumn(columns, "code") != null,
                        "复合主键字段缺失");
                ScenarioAssert.isTrue(driver.readIndexes(parent).stream()
                                .anyMatch(item -> ("UK_" + prefix + "_PARENT_NAME")
                                        .equalsIgnoreCase(item.getName())),
                        "初始化唯一索引缺失");
                long count = ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(parent));
                ScenarioAssert.equals(3L, count, "初始化样例数据条数不符");
                String value = ScenarioAssert.queryString(driver,
                        "SELECT \"name\" AS \"value\" FROM " + driver.quote(parent) + " WHERE \"code\"='ROOT'");
                ScenarioAssert.equals("第一行：中文-😀", value, "特殊字符样例数据不符");
            });

            ScenarioAssert.check(driver, matrix, NAME, "fixture-alter", () -> {
                List<DBColumn> columns = new ArrayList<>(driver.readColumns(parent));
                DBColumn name = ScenarioAssert.findColumn(columns, "name");
                ScenarioAssert.isTrue(name != null, "改表前回读字段缺失");
                name.setSize(100);
                DBColumn note = driver.newColumn("note");
                note.setType("VARCHAR");
                note.setSize(50);
                note.setDefaultValue("'init'");
                note.setCreated(true);
                columns.add(note);

                List<DBCheck> checks = new ArrayList<>(driver.readChecks(parent));
                if (driver.supportsCheck()) {
                    checks.forEach(item -> item.setDeleted(true));
                    checks.add(driver.newCheck("ck_init_amount_upper", "\"amount\" <= 100000"));
                }
                List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(parent));
                var alert = driver.alertParam(parent, columns,
                        new ArrayList<>(driver.readIndexes(parent)), List.of(), checks, fks);
                // init 脚本用表级复合主键；回读列带主键标记，重建时必须显式保留表级约束。
                if ("sqlite".equals(driver.id())) {
                    String tablePk = "PRIMARY KEY (\"tenant_id\", \"code\")";
                    String current = alert.getTable() instanceof SQLiteTable sqliteTable
                            ? sqliteTable.getConstraints() : null;
                    driver.setTableConstraints(alert.getTable(), tablePk
                            + (current == null || current.isBlank() ? "" : ",\n" + current));
                }
                driver.saveAlter(alert, parent);
            });

            ScenarioAssert.check(driver, matrix, NAME, "fixture-alter-behavior", () -> {
                String q = driver.quote(parent);
                ScenarioAssert.equals("第一行：中文-😀", ScenarioAssert.queryString(driver,
                        "SELECT \"name\" AS \"value\" FROM " + q + " WHERE \"code\"='ROOT'"),
                        "改表后原数据丢失");
                ScenarioAssert.equals("init", ScenarioAssert.queryString(driver,
                        "SELECT \"note\" AS \"value\" FROM " + q + " WHERE \"code\"='ROOT'"),
                        "新增字段默认值未生效");
                if (driver.supportsCheck()) {
                    ScenarioAssert.assertRejected(driver,
                            "INSERT INTO " + q
                                    + "(\"tenant_id\",\"code\",\"name\",\"amount\") VALUES (9,'BIG','big',100001)");
                }
            });
        } finally {
            driver.dropTableIfExists(child);
            driver.dropTableIfExists(parent);
        }
    }

    private String read(Path path) {
        try {
            return Files.readString(path);
        } catch (Exception ex) {
            throw new IllegalStateException("读取初始化脚本失败: " + path, ex);
        }
    }
}
