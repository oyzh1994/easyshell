package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 字段顺序场景：UI 新建表时「上移/下移」按钮调整列表顺序后保存。
 *
 * <p>现有设计页仅新建表时显示上移/下移，因此这里验证建表顺序与目录回读顺序；
 * 改表阶段验证追加字段不会打乱既有顺序。H2/SQLite 目录按 ordinal 回读。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ColumnOrderScenario implements Scenario {

    private static final String NAME = "column-order";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        if (!driver.supportsColumnPosition()) {
            ScenarioAssert.skip(driver, matrix, NAME, "capability", driver.id() + " 不回读字段顺序");
            return;
        }
        String table = context.table("ORDER");
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> columns = new ArrayList<>();
            columns.add(this.column(driver, "z_last"));
            columns.add(this.column(driver, "a_first"));
            columns.add(this.column(driver, "m_middle"));
            var createParam = driver.createParam(table, null, columns);
            ScenarioAssert.check(driver, matrix, NAME, "create-sql-order", () -> {
                String sql = driver.previewCreate(createParam);
                int z = sql.indexOf("\"z_last\"");
                int a = sql.indexOf("\"a_first\"");
                int m = sql.indexOf("\"m_middle\"");
                ScenarioAssert.isTrue(z >= 0 && a > z && m > a,
                        "建表 SQL 字段顺序与 UI 列表不一致: " + sql);
            });
            driver.saveCreate(createParam);
            this.assertOrder(driver, matrix, table, "create-readback-order", List.of("z_last", "a_first", "m_middle"));
            driver.execute("INSERT INTO " + driver.quote(table)
                    + "(\"z_last\",\"a_first\",\"m_middle\") VALUES ('z','a','m')");

            ScenarioAssert.check(driver, matrix, NAME, "append-column", () -> {
                List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
                DBColumn appended = driver.newColumn("appended");
                appended.setType("VARCHAR");
                appended.setSize(20);
                appended.setCreated(true);
                loaded.add(appended);
                driver.saveAlter(driver.alertParam(table, loaded), table);
                driver.execute("UPDATE " + driver.quote(table) + " SET \"appended\"='ok'");
            });
            this.assertOrder(driver, matrix, table, "alter-readback-order",
                    List.of("z_last", "a_first", "m_middle", "appended"));
            ScenarioAssert.check(driver, matrix, NAME, "data-retention", () ->
                    ScenarioAssert.equals("ok", ScenarioAssert.queryString(driver,
                            "SELECT \"appended\" AS \"value\" FROM " + driver.quote(table)), "追加字段数据丢失"));
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    private DBColumn column(DbDriver driver, String name) {
        DBColumn column = driver.newColumn(name);
        column.setType("VARCHAR");
        column.setSize(20);
        column.setNullable(true);
        return column;
    }

    private void assertOrder(DbDriver driver, CoverageMatrix matrix, String table,
                             String step, List<String> expected) {
        ScenarioAssert.check(driver, matrix, NAME, step, () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            List<String> names = loaded.stream().map(DBColumn::getName).toList();
            ScenarioAssert.equals(expected, names, "字段顺序回读不一致");
        });
    }
}
