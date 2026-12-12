package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 表注释场景：验证 UI 表设计页建表注释与改表注释可完整落库并回读。
 *
 * <p>不回读注释的方言仍会真实执行 CREATE/ALTER，只把回读断言记为 SKIP，
 * 避免把数据库能力差异当成产品缺陷。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class TableCommentScenario implements Scenario {

    private static final String NAME = "table-comment";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("TABLE_COMMENT");
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            id.setNullable(false);
            List<DBColumn> columns = new ArrayList<>(List.of(id));

            DBTableCreateParam<?> createParam = driver.createParam(table, "created table comment", columns);
            if (driver.supportsTableComment()) {
                ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                    String sql = driver.previewCreate(createParam);
                    ScenarioAssert.isTrue(sql.toUpperCase().contains("COMMENT"),
                            "建表 SQL 未包含表注释: " + sql);
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "create-sql",
                        driver.id() + " 不支持表注释 SQL");
            }
            driver.saveCreate(createParam);

            if (driver.supportsTableComment()) {
                ScenarioAssert.check(driver, matrix, NAME, "create-readback", () ->
                        ScenarioAssert.equals("created table comment",
                                driver.readTableComment(table), "建表注释回读不一致"));
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "create-readback",
                        driver.id() + " 目录不回读表注释，已执行建表 SQL");
            }

            List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
            DBTableAlertParam<?> alertParam = driver.alertParam(table, loaded);
            driver.setAlertComment(alertParam, "updated table comment");
            if (driver.supportsTableComment()) {
                ScenarioAssert.check(driver, matrix, NAME, "alter-sql", () -> {
                    String sql = driver.previewAlter(alertParam);
                    ScenarioAssert.isTrue(sql.toUpperCase().contains("COMMENT"),
                            "改表 SQL 未包含表注释: " + sql);
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "alter-sql",
                        driver.id() + " 不支持表注释 SQL");
            }
            driver.saveAlter(alertParam, table);

            if (driver.supportsTableComment()) {
                ScenarioAssert.check(driver, matrix, NAME, "alter-readback", () ->
                        ScenarioAssert.equals("updated table comment",
                                driver.readTableComment(table), "改表注释回读不一致"));
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "alter-readback",
                        driver.id() + " 目录不回读表注释，已执行改表 SQL");
            }
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
