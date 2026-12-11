package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 失败注入场景：在历史 NULL 数据上收紧 NOT NULL，验证整次保存失败后无残留变更。
 *
 * <p>这是技能文档 §11「recovery layer」的可执行版本：不只断言 SQL 会报错，
 * 还要用结构快照与数据指纹证明失败没有留下半截 DDL 或被重建过程改写的数据。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class FailedAlterAtomicityScenario implements Scenario {

    private static final String NAME = "failed-alter-atomicity";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("FAIL_ATOMIC");
        driver.dropTableIfExists(table);
        try {
            createTableWithNullRow(driver, matrix, table);
            String schemaBefore = SchemaSnapshot.of(driver, table);
            String dataBefore = DataFingerprint.of(driver, table, "id", List.of("id", "payload"));

            List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
            DBColumn payload = ScenarioAssert.findColumn(columns, "payload");
            ScenarioAssert.isTrue(payload != null, "失败注入前缺少 payload 列");
            payload.setNullable(false);
            DBTableAlertParam<?> param = driver.alertParam(table, columns);

            ScenarioAssert.check(driver, matrix, NAME, "preview-flags-risk", () -> {
                String sql = driver.previewAlter(param);
                List<SqlRiskScanner.Finding> findings = SqlRiskScanner.scan(sql, false);
                ScenarioAssert.isTrue(SqlRiskScanner.hasCode(findings, "MF103")
                                || (sql != null && sql.toUpperCase().contains("CREATE TABLE")),
                        "收紧 NOT NULL 的预览既未标记风险也未走重建路径: " + sql);
            });

            ScenarioAssert.check(driver, matrix, NAME, "save-rejected", () -> {
                Throwable failure = null;
                try {
                    driver.saveAlter(param, table);
                } catch (Throwable ex) {
                    failure = ex;
                }
                ScenarioAssert.isTrue(failure != null, "历史 NULL 存在时收紧 NOT NULL 应失败，但保存成功");
            });

            ScenarioAssert.check(driver, matrix, NAME, "schema-unchanged", () -> {
                String schemaAfter = SchemaSnapshot.of(driver, table);
                ScenarioAssert.equals(schemaBefore, schemaAfter, "失败保存后结构发生残留变更");
            });
            ScenarioAssert.check(driver, matrix, NAME, "data-unchanged", () -> {
                String dataAfter = DataFingerprint.of(driver, table, "id", List.of("id", "payload"));
                ScenarioAssert.equals(dataBefore, dataAfter, "失败保存后数据被改写");
                long count = ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(table));
                ScenarioAssert.equals(2L, count, "失败保存后行数变化");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 建表并插入一行含 NULL 的历史数据。
     */
    private void createTableWithNullRow(DbDriver driver, CoverageMatrix matrix, String table) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setNullable(false);
        id.setPrimaryKey(true);
        DBColumn payload = driver.newColumn("payload");
        payload.setType("VARCHAR");
        payload.setSize(30);
        payload.setNullable(true);
        DBTableCreateParam<?> param =
                driver.createParam(table, null, new ArrayList<>(List.of(id, payload)));

        ScenarioAssert.check(driver, matrix, NAME, "fixture-create", () -> driver.saveCreate(param));
        ScenarioAssert.check(driver, matrix, NAME, "fixture-null-row", () -> {
            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"payload\") VALUES (1,'kept')");
            driver.execute("INSERT INTO " + q + "(\"id\") VALUES (2)");
        });
    }
}
