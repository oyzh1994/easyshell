package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 列级约束场景：覆盖 UI 字段编辑面板的「唯一」「检查」复选项，
 * 并验证约束在真实数据写入时生效。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ColumnConstraintScenario implements Scenario {

    private static final String NAME = "column-constraint";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        if (!driver.supportsColumnUnique() || !driver.supportsColumnCheck()) {
            ScenarioAssert.skip(driver, matrix, NAME, "capability",
                    driver.id() + " 不支持列级唯一/检查约束");
            return;
        }
        String table = context.table("COLUMN_CONSTRAINT");
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setNullable(false);
            DBColumn code = driver.newColumn("code");
            code.setType("VARCHAR");
            code.setSize(30);
            code.setNullable(true);
            driver.setColumnUnique(code, true);
            driver.setColumnCheck(code, "LENGTH(\"code\") > 1");
            List<DBColumn> columns = new ArrayList<>(List.of(id, code));

            var createParam = driver.createParam(table, null, columns);
            ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                String sql = driver.previewCreate(createParam).toUpperCase();
                ScenarioAssert.isTrue(sql.contains("UNIQUE"), "建表 SQL 缺少列级 UNIQUE: " + sql);
                ScenarioAssert.isTrue(sql.contains("CHECK"), "建表 SQL 缺少列级 CHECK: " + sql);
            });
            driver.saveCreate(createParam);

            String q = driver.quote(table);
            ScenarioAssert.check(driver, matrix, NAME, "unique-behavior", () -> {
                driver.execute("INSERT INTO " + q + "(\"id\",\"code\") VALUES (1,'AB')");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"code\") VALUES (2,'AB')");
            });
            ScenarioAssert.check(driver, matrix, NAME, "check-behavior", () ->
                    ScenarioAssert.assertRejected(driver,
                            "INSERT INTO " + q + "(\"id\",\"code\") VALUES (3,'A')"));

            // 收紧列级检查：旧约束允许长度 2，新约束拒绝长度 2；先清掉不合规数据再 ALTER。
            driver.execute("DELETE FROM " + q);
            List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
            driver.setColumnCheck(ScenarioAssert.findColumn(loaded, "code"), "LENGTH(\"code\") > 2");
            driver.saveAlter(driver.alertParam(table, loaded), table);
            ScenarioAssert.check(driver, matrix, NAME, "check-alter", () -> {
                ScenarioAssert.assertAccepted(driver,
                        "INSERT INTO " + q + "(\"id\",\"code\") VALUES (4,'ABC')");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"code\") VALUES (5,'AB')");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
