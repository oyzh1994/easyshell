package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 批量数据重建场景：带 NULL 与中文/emoji 的多行数据在重建式 ALTER 后必须原样保留。
 *
 * <p>H2 多数 ALTER 是原地执行，SQLite 的加列/删列会走临时表重建。这个场景用
 * 一批异构数据压到同一条 UI 保存路径上，专门抓「结构对了、数据被悄悄截断或
 * 编码错乱」这一类缺陷。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LargeDataRebuildScenario implements Scenario {

    private static final String NAME = "large-data-rebuild";
    private static final int ROWS = 60;

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("LARGE_REBUILD");
        driver.dropTableIfExists(table);
        try {
            createAndSeed(driver, matrix, table);
            String schemaBefore = SchemaSnapshot.of(driver, table);
            String dataBefore = DataFingerprint.of(driver, table, "id",
                    List.of("id", "name", "payload"));

            List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
            DBColumn name = ScenarioAssert.findColumn(columns, "name");
            ScenarioAssert.isTrue(name != null, "批量重建前缺少 name 列");
            name.setSize(120);
            DBColumn tag = driver.newColumn("tag");
            tag.setType("VARCHAR");
            tag.setSize(20);
            tag.setNullable(true);
            tag.setDefaultValue("'BULK'");
            tag.setCreated(true);
            columns.add(tag);
            DBTableAlertParam<?> param = driver.alertParam(table, columns);

            ScenarioAssert.check(driver, matrix, NAME, "rebuild-execute",
                    () -> driver.saveAlter(param, table));
            ScenarioAssert.check(driver, matrix, NAME, "schema-changed", () -> {
                String schemaAfter = SchemaSnapshot.of(driver, table);
                ScenarioAssert.isTrue(!schemaBefore.equals(schemaAfter), "批量重建未产生结构差异");
                ScenarioAssert.isTrue(schemaAfter.contains("tag"), "批量重建缺少新增列 tag");
            });
            ScenarioAssert.check(driver, matrix, NAME, "rows-preserved", () -> {
                long count = ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + driver.quote(table));
                ScenarioAssert.equals(ROWS, count, "批量重建后行数不符");
            });
            ScenarioAssert.check(driver, matrix, NAME, "data-preserved", () -> {
                String dataAfter = DataFingerprint.of(driver, table, "id",
                        List.of("id", "name", "payload"));
                ScenarioAssert.equals(dataBefore, dataAfter, "批量重建后原有数据被改写");
                String special = ScenarioAssert.queryString(driver,
                        "SELECT \"name\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
                ScenarioAssert.equals("第一行：中文-😀", special, "特殊字符数据在重建后损坏");
            });
            ScenarioAssert.check(driver, matrix, NAME, "default-applied", () -> {
                String value = ScenarioAssert.queryString(driver,
                        "SELECT \"tag\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
                ScenarioAssert.equals("BULK", value, "批量重建后新增列默认值未生效");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 建表并批量插入混合 NULL、中文与 emoji 的数据。
     */
    private void createAndSeed(DbDriver driver, CoverageMatrix matrix, String table) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setNullable(false);
        id.setPrimaryKey(true);
        DBColumn name = driver.newColumn("name");
        name.setType("VARCHAR");
        name.setSize(80);
        name.setNullable(true);
        DBColumn payload = driver.newColumn("payload");
        payload.setType("VARCHAR");
        payload.setSize(50);
        payload.setNullable(true);
        DBTableCreateParam<?> param = driver.createParam(
                table, null, new ArrayList<>(List.of(id, name, payload)));

        ScenarioAssert.check(driver, matrix, NAME, "fixture-create", () -> driver.saveCreate(param));
        ScenarioAssert.check(driver, matrix, NAME, "fixture-bulk-insert", () -> {
            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"name\",\"payload\") "
                    + "VALUES (1,'第一行：中文-😀','keep')");
            for (int i = 2; i <= ROWS; i++) {
                if (i % 3 == 0) {
                    driver.execute("INSERT INTO " + q + "(\"id\",\"name\",\"payload\") "
                            + "VALUES (" + i + ",'行-" + i + "',NULL)");
                } else {
                    driver.execute("INSERT INTO " + q + "(\"id\",\"name\",\"payload\") "
                            + "VALUES (" + i + ",'行-" + i + "','p" + i + "')");
                }
            }
        });
    }
}
