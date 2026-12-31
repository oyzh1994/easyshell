package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 表编辑往返场景：正向变更 → 校验 → 逆向恢复 → 校验 → 再次正向。
 *
 * <p>借鉴 Liquibase updateTestingRollback 与迁移回滚门禁：不为没有回滚脚本的
 * 表设计器假造“可回滚”，而是用一次逆向 UI 保存验证结构可精确还原、数据未被
 * 静默改写，并证明还原后还能再次正向应用。结构用 {@link SchemaSnapshot} 比对，
 * 数据用 {@link DataFingerprint} 比对。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class RoundTripAlterScenario implements Scenario {

    private static final String NAME = "round-trip-alter";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("ROUND_TRIP");
        driver.dropTableIfExists(table);
        try {
            createAndSeed(driver, matrix, table);
            String baselineSchema = SchemaSnapshot.of(driver, table);
            String baselineData = DataFingerprint.of(driver, table, "id", List.of("id", "name", "note"));

            String forwardSchema = applyForward(driver, matrix, table, baselineSchema, baselineData);
            if (!driver.supportsColumnSizeShrink()) {
                String reason = driver.id() + " 不支持缩短字段长度，跳过逆向恢复往返";
                ScenarioAssert.skip(driver, matrix, NAME, "inverse-execute", reason);
                ScenarioAssert.skip(driver, matrix, NAME, "inverse-schema-restored", reason);
                ScenarioAssert.skip(driver, matrix, NAME, "inverse-data-restored", reason);
                ScenarioAssert.skip(driver, matrix, NAME, "reapply-execute", reason);
                ScenarioAssert.skip(driver, matrix, NAME, "reapply-schema-matched", reason);
                ScenarioAssert.skip(driver, matrix, NAME, "reapply-data-matched", reason);
                return;
            }
            applyInverse(driver, matrix, table, baselineSchema, baselineData);
            reapplyForward(driver, matrix, table, forwardSchema, baselineData);
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 建表并插入两行，作为往返校验的数据基线。
     */
    private void createAndSeed(DbDriver driver, CoverageMatrix matrix, String table) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setNullable(false);
        id.setPrimaryKey(true);
        DBColumn name = driver.newColumn("name");
        name.setType("VARCHAR");
        name.setSize(40);
        name.setNullable(true);
        DBColumn note = driver.newColumn("note");
        note.setType("VARCHAR");
        note.setSize(60);
        note.setNullable(true);
        DBTableCreateParam<?> param = driver.createParam(table, null, new ArrayList<>(List.of(id, name, note)));

        ScenarioAssert.check(driver, matrix, NAME, "baseline-create", () -> driver.saveCreate(param));
        ScenarioAssert.check(driver, matrix, NAME, "baseline-seed", () -> {
            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"name\",\"note\") VALUES (1,'alice','n1')");
            driver.execute("INSERT INTO " + q + "(\"id\",\"name\",\"note\") VALUES (2,'bob','n2')");
        });
    }

    /**
     * 正向变更：加列 + 改长度 + 改列注释。返回正向结构快照。
     */
    private String applyForward(DbDriver driver, CoverageMatrix matrix, String table,
                                String baselineSchema, String baselineData) {
        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        DBColumn name = ScenarioAssert.findColumn(columns, "name");
        ScenarioAssert.isTrue(name != null, "正向变更前缺少 name 列");
        name.setSize(80);
        if (driver.supportsColumnComment()) {
            DBColumn note = ScenarioAssert.findColumn(columns, "note");
            ScenarioAssert.isTrue(note != null, "正向变更前缺少 note 列");
            note.setComment("roundtrip note");
        }
        DBColumn extra = driver.newColumn("extra");
        extra.setType("VARCHAR");
        extra.setSize(20);
        extra.setNullable(true);
        extra.setDefaultValue("'x'");
        extra.setCreated(true);
        columns.add(extra);
        DBTableAlertParam<?> param = driver.alertParam(table, columns);

        ScenarioAssert.check(driver, matrix, NAME, "forward-execute",
                () -> driver.saveAlter(param, table));
        ScenarioAssert.check(driver, matrix, NAME, "forward-schema-changed", () -> {
            String snapshot = SchemaSnapshot.of(driver, table);
            ScenarioAssert.isTrue(!baselineSchema.equals(snapshot), "正向变更未产生结构差异");
            ScenarioAssert.isTrue(snapshot.contains("extra"), "正向变更缺少新增列 extra");
        });
        ScenarioAssert.check(driver, matrix, NAME, "forward-data-preserved", () -> {
            String actual = DataFingerprint.of(driver, table, "id", List.of("id", "name", "note"));
            ScenarioAssert.equals(baselineData, actual, "正向变更后原始列数据被改写");
            String extraValue = ScenarioAssert.queryString(driver,
                    "SELECT \"extra\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
            ScenarioAssert.equals("x", extraValue, "新增列默认值未生效");
        });
        return SchemaSnapshot.of(driver, table);
    }

    /**
     * 逆向恢复：删除新增列、还原长度与注释，结构/数据都应回到基线。
     */
    private void applyInverse(DbDriver driver, CoverageMatrix matrix, String table,
                              String baselineSchema, String baselineData) {
        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        DBColumn extra = ScenarioAssert.findColumn(columns, "extra");
        ScenarioAssert.isTrue(extra != null, "逆向恢复前缺少 extra 列");
        extra.setDeleted(true);
        DBColumn name = ScenarioAssert.findColumn(columns, "name");
        ScenarioAssert.isTrue(name != null, "逆向恢复前缺少 name 列");
        name.setSize(40);
        if (driver.supportsColumnComment()) {
            DBColumn note = ScenarioAssert.findColumn(columns, "note");
            ScenarioAssert.isTrue(note != null, "逆向恢复前缺少 note 列");
            note.setComment(null);
        }
        DBTableAlertParam<?> param = driver.alertParam(table, columns);

        ScenarioAssert.check(driver, matrix, NAME, "inverse-execute",
                () -> driver.saveAlter(param, table));
        ScenarioAssert.check(driver, matrix, NAME, "inverse-schema-restored", () -> {
            String snapshot = SchemaSnapshot.of(driver, table);
            ScenarioAssert.equals(baselineSchema, snapshot, "逆向恢复后结构未回到基线");
        });
        ScenarioAssert.check(driver, matrix, NAME, "inverse-data-restored", () -> {
            String actual = DataFingerprint.of(driver, table, "id", List.of("id", "name", "note"));
            ScenarioAssert.equals(baselineData, actual, "逆向恢复后数据被改写");
        });
    }

    /**
     * 还原后再次正向应用：证明恢复不是一次性破坏性操作。
     */
    private void reapplyForward(DbDriver driver, CoverageMatrix matrix, String table,
                                String forwardSchema, String baselineData) {
        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        DBColumn name = ScenarioAssert.findColumn(columns, "name");
        ScenarioAssert.isTrue(name != null, "再次正向前缺少 name 列");
        name.setSize(80);
        if (driver.supportsColumnComment()) {
            DBColumn note = ScenarioAssert.findColumn(columns, "note");
            ScenarioAssert.isTrue(note != null, "再次正向前缺少 note 列");
            note.setComment("roundtrip note");
        }
        DBColumn extra = driver.newColumn("extra");
        extra.setType("VARCHAR");
        extra.setSize(20);
        extra.setNullable(true);
        extra.setDefaultValue("'x'");
        extra.setCreated(true);
        columns.add(extra);

        ScenarioAssert.check(driver, matrix, NAME, "reapply-execute",
                () -> driver.saveAlter(driver.alertParam(table, columns), table));
        ScenarioAssert.check(driver, matrix, NAME, "reapply-schema-matched", () -> {
            String snapshot = SchemaSnapshot.of(driver, table);
            ScenarioAssert.equals(forwardSchema, snapshot, "再次正向后结构与首次正向不一致");
        });
        ScenarioAssert.check(driver, matrix, NAME, "reapply-data-matched", () -> {
            String original = DataFingerprint.of(driver, table, "id", List.of("id", "name", "note"));
            ScenarioAssert.equals(baselineData, original, "再次正向后原始列数据被改写");
            String withExtra = DataFingerprint.of(driver, table, "id",
                    List.of("id", "name", "note", "extra"));
            ScenarioAssert.isTrue(!withExtra.isEmpty(), "再次正向后数据指纹为空");
        });
    }
}
