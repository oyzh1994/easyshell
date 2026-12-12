package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 精确结构差异场景：变更后的结构 diff 必须与预期逐项一致。
 *
 * <p>快照相等只能说明「有变化」；这里用 {@link SchemaDiff} 把差异拆成
 * added / removed / changed，防止一次 supposedly 只加列+改属性的保存顺手
 * 删掉索引、改掉默认值或引入额外列漂移。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class SchemaDiffExactScenario implements Scenario {

    private static final String NAME = "schema-diff-exact";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("DIFF_EXACT");
        driver.dropTableIfExists(table);
        try {
            createAndSeed(driver, matrix, table);
            String before = SchemaSnapshot.of(driver, table);
            String dataBefore = DataFingerprint.of(driver, table, "id", List.of("id", "code", "amount"));

            List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
            DBColumn code = ScenarioAssert.findColumn(columns, "code");
            ScenarioAssert.isTrue(code != null, "精确差异场景缺少 code 列");
            code.setSize(80);
            if (driver.supportsColumnComment()) {
                DBColumn amount = ScenarioAssert.findColumn(columns, "amount");
                ScenarioAssert.isTrue(amount != null, "精确差异场景缺少 amount 列");
                amount.setComment("amount changed");
            }
            DBColumn tag = driver.newColumn("tag");
            tag.setType("VARCHAR");
            tag.setSize(20);
            tag.setNullable(true);
            tag.setDefaultValue("'T'");
            tag.setCreated(true);
            columns.add(tag);

            String indexName = "UK_" + table + "_CODE";
            List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
            indexes.add(driver.newIndex(table, indexName, "code", true));
            DBTableAlertParam<?> param = driver.alertParam(table, columns, indexes,
                    List.of(), List.of(), List.of());

            ScenarioAssert.check(driver, matrix, NAME, "apply-execute",
                    () -> driver.saveAlter(param, table));

            ScenarioAssert.check(driver, matrix, NAME, "diff-added", () -> {
                SchemaDiff.Diff diff = SchemaDiff.between(before, SchemaSnapshot.of(driver, table));
                ScenarioAssert.isTrue(diff.added().stream()
                                .anyMatch(line -> line.startsWith("column:tag")),
                        "精确差异缺少新增列 tag: " + diff.added());
                ScenarioAssert.isTrue(diff.added().stream()
                                .anyMatch(line -> line.startsWith("index:" + indexName)),
                        "精确差异缺少新增唯一索引: " + diff.added());
                ScenarioAssert.equals(2, diff.added().size(), "出现预期外的新增对象");
            });
            ScenarioAssert.check(driver, matrix, NAME, "diff-removed-empty", () -> {
                SchemaDiff.Diff diff = SchemaDiff.between(before, SchemaSnapshot.of(driver, table));
                ScenarioAssert.isTrue(diff.removed().isEmpty(), "出现预期外删除: " + diff.removed());
            });
            ScenarioAssert.check(driver, matrix, NAME, "diff-changed-exact", () -> {
                SchemaDiff.Diff diff = SchemaDiff.between(before, SchemaSnapshot.of(driver, table));
                Set<String> expected = new LinkedHashSet<>();
                if (driver.supportsColumnSizeReadback()) {
                    expected.add("column:code");
                }
                if (driver.supportsColumnComment()) {
                    expected.add("column:amount");
                }
                Set<String> actual = new TreeSet<>();
                diff.changed().forEach(line -> actual.add(line.substring(0, line.indexOf(": "))));
                ScenarioAssert.equals(new TreeSet<>(expected).toString(), actual.toString(),
                        "变更对象集合与预期不一致: " + diff.changed());
            });
            ScenarioAssert.check(driver, matrix, NAME, "data-unchanged", () -> {
                String dataAfter = DataFingerprint.of(driver, table, "id", List.of("id", "code", "amount"));
                ScenarioAssert.equals(dataBefore, dataAfter, "精确差异场景原始数据被改写");
                String tagValue = ScenarioAssert.queryString(driver,
                        "SELECT \"tag\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
                ScenarioAssert.equals("T", tagValue, "新增列默认值未生效");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 建表并插入两行唯一 code 数据，便于后续加唯一索引。
     */
    private void createAndSeed(DbDriver driver, CoverageMatrix matrix, String table) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setNullable(false);
        id.setPrimaryKey(true);
        DBColumn code = driver.newColumn("code");
        code.setType("VARCHAR");
        code.setSize(40);
        code.setNullable(true);
        DBColumn amount = driver.newColumn("amount");
        amount.setType("INTEGER");
        amount.setNullable(true);
        DBTableCreateParam<?> param = driver.createParam(
                table, null, new ArrayList<>(List.of(id, code, amount)));

        ScenarioAssert.check(driver, matrix, NAME, "fixture-create", () -> driver.saveCreate(param));
        ScenarioAssert.check(driver, matrix, NAME, "fixture-seed", () -> {
            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"code\",\"amount\") VALUES (1,'A',10)");
            driver.execute("INSERT INTO " + q + "(\"id\",\"code\",\"amount\") VALUES (2,'B',20)");
        });
    }
}
