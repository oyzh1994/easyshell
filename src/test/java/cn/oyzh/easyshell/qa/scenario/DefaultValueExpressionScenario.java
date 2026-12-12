package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 默认值表达式场景：覆盖 UI 字段默认值输入框中的函数表达式与字面量，
 * 以及改表时默认值表达式的切换。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class DefaultValueExpressionScenario implements Scenario {

    private static final String NAME = "default-expression";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("DEFAULT_EXPR");
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setNullable(false);
            DBColumn createdAt = driver.newColumn("created_at");
            createdAt.setType("TIMESTAMP");
            createdAt.setNullable(true);
            createdAt.setDefaultValue("CURRENT_TIMESTAMP");
            DBColumn status = driver.newColumn("status");
            status.setType("VARCHAR");
            status.setSize(10);
            status.setNullable(true);
            status.setDefaultValue("'N'");

            var createParam = driver.createParam(table, null, new ArrayList<>(List.of(id, createdAt, status)));
            ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                String sql = driver.previewCreate(createParam).toUpperCase();
                ScenarioAssert.isTrue(sql.contains("CURRENT_TIMESTAMP"), "建表 SQL 缺少默认值表达式");
            });
            driver.saveCreate(createParam);

            String q = driver.quote(table);
            ScenarioAssert.check(driver, matrix, NAME, "expression-behavior", () -> {
                driver.execute("INSERT INTO " + q + "(\"id\") VALUES (1)");
                String created = ScenarioAssert.queryString(driver,
                        "SELECT \"created_at\" AS \"value\" FROM " + q + " WHERE \"id\"=1");
                ScenarioAssert.isTrue(created != null && !created.isBlank(), "默认值表达式未生成值");
                String value = ScenarioAssert.queryString(driver,
                        "SELECT \"status\" AS \"value\" FROM " + q + " WHERE \"id\"=1");
                ScenarioAssert.equals("N", value, "默认值字面量未生效");
            });

            List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
            ScenarioAssert.findColumn(loaded, "status").setDefaultValue("'Y'");
            driver.saveAlter(driver.alertParam(table, loaded), table);
            ScenarioAssert.check(driver, matrix, NAME, "alter-behavior", () -> {
                driver.execute("INSERT INTO " + q + "(\"id\") VALUES (2)");
                String value = ScenarioAssert.queryString(driver,
                        "SELECT \"status\" AS \"value\" FROM " + q + " WHERE \"id\"=2");
                ScenarioAssert.equals("Y", value, "修改默认值后新行未采用新默认值");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
