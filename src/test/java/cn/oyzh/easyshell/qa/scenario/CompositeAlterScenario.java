package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;

import java.util.ArrayList;
import java.util.List;

/**
 * 组合改表场景：一次 UI 保存里同时完成字段改名、删除、新增、表注释修改和唯一索引新增。
 *
 * <p>重点验证各生成器在多种变更叠加时仍输出正确顺序的 SQL，且已有数据不丢失。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class CompositeAlterScenario implements Scenario {

    private static final String NAME = "composite-alter";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("COMPOSITE");
        String indexName = context.table("COMPOSITE_D_UNIQUE");
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setNullable(false);
            DBColumn a = driver.newColumn("a");
            a.setType("VARCHAR");
            a.setSize(30);
            a.setNullable(true);
            DBColumn b = driver.newColumn("b");
            b.setType("VARCHAR");
            b.setSize(30);
            b.setNullable(true);
            DBColumn c = driver.newColumn("c");
            c.setType("INTEGER");
            c.setNullable(true);
            driver.saveCreate(driver.createParam(table, "before composite", new ArrayList<>(List.of(id, a, b, c))));

            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"a\",\"b\",\"c\") VALUES (1,'keep','stable',7)");

            List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
            ScenarioAssert.findColumn(columns, "a").setName("a2");
            ScenarioAssert.findColumn(columns, "c").setDeleted(true);
            DBColumn d = driver.newColumn("d");
            d.setType("VARCHAR");
            d.setSize(30);
            d.setNullable(true);
            d.setCreated(true);
            columns.add(d);

            List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
            indexes.add(driver.newIndex(table, indexName, "d", true));
            var alertParam = driver.alertParam(table, columns, indexes, List.of(), List.of(), List.of());
            driver.setAlertComment(alertParam, "after composite");
            driver.saveAlter(alertParam, table);

            ScenarioAssert.check(driver, matrix, NAME, "structure", () -> {
                List<DBColumn> loaded = driver.readColumns(table);
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "a") == null, "旧字段名仍存在");
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "a2") != null, "改名后字段缺失");
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "c") == null, "删除字段仍存在");
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "d") != null, "新增字段缺失");
                ScenarioAssert.isTrue(ScenarioAssert.findIndex(driver.readIndexes(table), indexName) != null,
                        "组合变更中新增的唯一索引缺失");
            });
            ScenarioAssert.check(driver, matrix, NAME, "data-retention", () -> {
                String a2 = ScenarioAssert.queryString(driver,
                        "SELECT \"a2\" AS \"value\" FROM " + q + " WHERE \"id\"=1");
                String bValue = ScenarioAssert.queryString(driver,
                        "SELECT \"b\" AS \"value\" FROM " + q + " WHERE \"id\"=1");
                ScenarioAssert.equals("keep", a2, "改名后数据丢失");
                ScenarioAssert.equals("stable", bValue, "组合变更误伤未改字段");
            });
            ScenarioAssert.check(driver, matrix, NAME, "index-behavior", () -> {
                driver.execute("UPDATE " + q + " SET \"d\"='X' WHERE \"id\"=1");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"d\") VALUES (2,'X')");
            });
            if (driver.supportsTableComment()) {
                ScenarioAssert.check(driver, matrix, NAME, "table-comment", () ->
                        ScenarioAssert.equals("after composite",
                                driver.readTableComment(table), "组合变更中表注释未生效"));
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "table-comment",
                        driver.id() + " 目录不回读表注释");
            }
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
