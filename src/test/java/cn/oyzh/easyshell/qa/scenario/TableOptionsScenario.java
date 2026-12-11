package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 表选项面板场景：H2/SQLite 表级约束文本域、SQLite WITHOUT ROWID / STRICT。
 *
 * <p>选项面板的值直接进入建表/改表参数，与 UI 保存路径一致；断言既看 SQL 预览，
 * 也看真实库里的约束行为与建表语句回读。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class TableOptionsScenario implements Scenario {

    private static final String NAME = "table-options";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        if (!driver.supportsTableConstraints()) {
            ScenarioAssert.skip(driver, matrix, NAME, "capability", driver.id() + " 无表级约束选项面板");
            return;
        }
        String table = context.table("OPTS");
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> columns = this.columns(driver);
            DBTableCreateParam<?> createParam = driver.createParam(table, null, columns);
            String constraint = driver.supportsWithoutRowId()
                    ? "CHECK(\"n\" >= 0)"
                    : "CONSTRAINT ck_opts_n CHECK (\"n\" >= 0)";
            driver.setTableConstraints(createParam.getTable(), constraint);
            if (driver.supportsWithoutRowId()) {
                driver.setWithoutRowId(createParam.getTable(), true);
                driver.setStrictTable(createParam.getTable(), true);
            }

            ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                String sql = driver.previewCreate(createParam);
                ScenarioAssert.isTrue(sql.contains("CHECK"), "表级约束未进入建表 SQL: " + sql);
                if (driver.supportsWithoutRowId()) {
                    ScenarioAssert.isTrue(sql.contains("WITHOUT ROWID"), "WITHOUT ROWID 未进入建表 SQL: " + sql);
                    ScenarioAssert.isTrue(sql.contains("STRICT"), "STRICT 未进入建表 SQL: " + sql);
                }
            });
            driver.saveCreate(createParam);
            ScenarioAssert.check(driver, matrix, NAME, "create-behavior", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"n\",\"label\") VALUES (1,5,'ok')");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"n\",\"label\") VALUES (2,-1,'bad')");
            });
            if (driver.supportsWithoutRowId()) {
                ScenarioAssert.check(driver, matrix, NAME, "options-readback", () -> {
                    String sql = ScenarioAssert.queryString(driver,
                            "SELECT \"sql\" AS \"value\" FROM \"sqlite_master\" WHERE \"name\"='" + table + "'");
                    ScenarioAssert.isTrue(sql != null && sql.toUpperCase().contains("WITHOUT ROWID"),
                            "WITHOUT ROWID 未落到真实表定义");
                    ScenarioAssert.isTrue(sql != null && sql.toUpperCase().contains("STRICT"),
                            "STRICT 未落到真实表定义");
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "options-readback", driver.id() + " 不支持该表选项");
            }

            String relaxed = driver.supportsWithoutRowId()
                    ? "CHECK(\"n\" >= -5)"
                    : "CONSTRAINT ck_opts_n CHECK (\"n\" >= -5)";
            ScenarioAssert.check(driver, matrix, NAME, "alter-modify-sql", () -> {
                DBTableAlertParam<?> alertParam = driver.alertParam(table,
                        new ArrayList<>(driver.readColumns(table)), List.of(), List.of(), List.of(), List.of());
                if (!driver.supportsWithoutRowId()) {
                    // UI 会把库中原始快照带入改表参数，预览据此识别约束变更。
                    alertParam.getTable().originalData().put("constraints",
                            "CONSTRAINT ck_opts_n CHECK (\"n\" >= 0)");
                }
                driver.setTableConstraints(alertParam.getTable(), relaxed);
                if (driver.supportsWithoutRowId()) {
                    driver.setWithoutRowId(alertParam.getTable(), false);
                    driver.setStrictTable(alertParam.getTable(), false);
                }
                String sql = driver.previewAlter(alertParam);
                if (driver.supportsWithoutRowId()) {
                    // SQLite 通过重建表替换约束，不产生 DROP CONSTRAINT 语句。
                    ScenarioAssert.isTrue(sql.contains("CHECK(\"n\" >= -5)"),
                            "重建表未使用新的表级约束: " + sql);
                } else {
                    ScenarioAssert.isTrue(sql.toUpperCase().contains("DROP CONSTRAINT"),
                            "修改表级约束时未生成 DROP CONSTRAINT: " + sql);
                    ScenarioAssert.isTrue(sql.toUpperCase().contains("ADD"),
                            "修改表级约束时未生成 ADD: " + sql);
                }
            });
            ScenarioAssert.check(driver, matrix, NAME, "alter-modify-execute", () -> {
                DBTableAlertParam<?> alertParam = driver.alertParam(table,
                        new ArrayList<>(driver.readColumns(table)), List.of(), List.of(), List.of(), List.of());
                if (!driver.supportsWithoutRowId()) {
                    // UI 会把库中原始快照带入改表参数，预览据此识别约束变更。
                    alertParam.getTable().originalData().put("constraints",
                            "CONSTRAINT ck_opts_n CHECK (\"n\" >= 0)");
                }
                driver.setTableConstraints(alertParam.getTable(), relaxed);
                if (driver.supportsWithoutRowId()) {
                    driver.setWithoutRowId(alertParam.getTable(), false);
                    driver.setStrictTable(alertParam.getTable(), false);
                }
                driver.saveAlter(alertParam, table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "alter-modify-behavior", () -> {
                ScenarioAssert.assertAccepted(driver,
                        "INSERT INTO " + driver.quote(table) + "(\"id\",\"n\",\"label\") VALUES (3,-1,'now ok')");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + driver.quote(table) + "(\"id\",\"n\",\"label\") VALUES (4,-10,'still bad')");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    private List<DBColumn> columns(DbDriver driver) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        DBColumn n = driver.newColumn("n");
        n.setType("INTEGER");
        n.setNullable(false);
        DBColumn label = driver.newColumn("label");
        label.setType(driver.supportsStrictTable() ? "TEXT" : "VARCHAR");
        label.setSize(40);
        return new ArrayList<>(List.of(id, n, label));
    }
}
