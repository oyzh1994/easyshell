package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * 影子重放场景：同一初态经「一次合并保存」与「两次拆分保存」应收敛到同一终态。
 *
 * <p>借鉴 Prisma shadow database 的身份校验：不把目标库当自己的对照，而是用
 * 两张同构表互为影子。最终结构快照（表名归一化后）与数据指纹必须一致；再做
 * 一次无变更保存，验证终态不会被二次保存悄悄改写。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class ShadowReplayScenario implements Scenario {

    private static final String NAME = "shadow-replay";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String direct = context.table("SHADOW_A");
        String split = context.table("SHADOW_B");
        driver.dropTableIfExists(direct);
        driver.dropTableIfExists(split);
        try {
            createAndSeed(driver, matrix, direct);
            createAndSeed(driver, matrix, split);
            applyDirect(driver, matrix, direct);
            applySplit(driver, matrix, split);

            ScenarioAssert.check(driver, matrix, NAME, "schema-converged", () -> {
                String a = normalize(SchemaSnapshot.of(driver, direct), direct);
                String b = normalize(SchemaSnapshot.of(driver, split), split);
                ScenarioAssert.equals(a, b, "两条保存路径的结构终态不一致");
            });
            ScenarioAssert.check(driver, matrix, NAME, "data-converged", () -> {
                String a = DataFingerprint.of(driver, direct, "id",
                        List.of("id", "code", "amount", "tag"));
                String b = DataFingerprint.of(driver, split, "id",
                        List.of("id", "code", "amount", "tag"));
                ScenarioAssert.equals(a, b, "两条保存路径的数据终态不一致");
                ScenarioAssert.isTrue(!a.isEmpty(), "影子重放后数据指纹为空");
            });
            checkNoOpReplay(driver, matrix, direct);
        } finally {
            driver.dropTableIfExists(direct);
            driver.dropTableIfExists(split);
        }
    }

    /**
     * 路径 A：加列 + 改长度 + 加唯一索引一次保存。
     */
    private void applyDirect(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        DBColumn code = ScenarioAssert.findColumn(columns, "code");
        ScenarioAssert.isTrue(code != null, "合并保存前缺少 code 列");
        code.setSize(80);
        columns.add(newTag(driver, table));
        List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
        indexes.add(newIndex(driver, table));
        DBTableAlertParam<?> param = fullAlertParam(driver, table, columns, indexes);
        ScenarioAssert.check(driver, matrix, NAME, "direct-apply",
                () -> driver.saveAlter(param, table));
    }

    /**
     * 路径 B：先加列，再改长度 + 加唯一索引，分两次保存。
     */
    private void applySplit(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> firstColumns = new ArrayList<>(driver.readColumns(table));
        firstColumns.add(newTag(driver, table));
        DBTableAlertParam<?> first = fullAlertParam(driver, table, firstColumns,
                new ArrayList<>(driver.readIndexes(table)));
        ScenarioAssert.check(driver, matrix, NAME, "split-add-column",
                () -> driver.saveAlter(first, table));

        List<DBColumn> secondColumns = new ArrayList<>(driver.readColumns(table));
        DBColumn code = ScenarioAssert.findColumn(secondColumns, "code");
        ScenarioAssert.isTrue(code != null, "拆分保存第二步缺少 code 列");
        code.setSize(80);
        List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
        indexes.add(newIndex(driver, table));
        DBTableAlertParam<?> second = fullAlertParam(driver, table, secondColumns, indexes);
        ScenarioAssert.check(driver, matrix, NAME, "split-alter-and-index",
                () -> driver.saveAlter(second, table));
    }

    /**
     * 对已达终态的表再做一次无变更保存，结构/数据都不应漂移。
     */
    private void checkNoOpReplay(DbDriver driver, CoverageMatrix matrix, String table) {
        String schemaBefore = SchemaSnapshot.of(driver, table);
        String dataBefore = DataFingerprint.of(driver, table, "id",
                List.of("id", "code", "amount", "tag"));
        DBTableAlertParam<?> param = fullAlertParam(driver, table,
                new ArrayList<>(driver.readColumns(table)),
                new ArrayList<>(driver.readIndexes(table)));
        ScenarioAssert.check(driver, matrix, NAME, "no-op-replay",
                () -> driver.saveAlter(param, table));
        ScenarioAssert.check(driver, matrix, NAME, "no-op-schema-stable", () ->
                ScenarioAssert.equals(schemaBefore, SchemaSnapshot.of(driver, table),
                        "无变更保存后结构漂移"));
        ScenarioAssert.check(driver, matrix, NAME, "no-op-data-stable", () ->
                ScenarioAssert.equals(dataBefore, DataFingerprint.of(driver, table, "id",
                                List.of("id", "code", "amount", "tag")),
                        "无变更保存后数据漂移"));
    }

    /**
     * 保留索引/触发器/检查/外键原状的改表参数，避免「只传列」被误判为删除其他对象。
     */
    private DBTableAlertParam<?> fullAlertParam(DbDriver driver, String table,
                                                List<DBColumn> columns, List<DBIndex> indexes) {
        List<DBTrigger> triggers = new ArrayList<>(driver.readTriggers(table));
        List<DBCheck> checks = new ArrayList<>(driver.readChecks(table));
        List<DBForeignKey> fks = new ArrayList<>(driver.readForeignKeys(table));
        return driver.alertParam(table, columns, indexes, triggers, checks, fks);
    }

    private DBColumn newTag(DbDriver driver, String table) {
        DBColumn tag = driver.newColumn("tag");
        tag.setType("VARCHAR");
        tag.setSize(20);
        tag.setNullable(true);
        tag.setDefaultValue("'T'");
        tag.setCreated(true);
        return tag;
    }

    private DBIndex newIndex(DbDriver driver, String table) {
        return driver.newIndex(table, "UK_" + table + "_CODE", "code", true);
    }

    private String normalize(String snapshot, String table) {
        return snapshot == null ? "" : snapshot.replace(table, "@T@");
    }

    /**
     * 建表并插入两行同构数据。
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

        ScenarioAssert.check(driver, matrix, NAME, "fixture-create-" + table, () -> driver.saveCreate(param));
        ScenarioAssert.check(driver, matrix, NAME, "fixture-seed-" + table, () -> {
            String q = driver.quote(table);
            driver.execute("INSERT INTO " + q + "(\"id\",\"code\",\"amount\") VALUES (1,'A',10)");
            driver.execute("INSERT INTO " + q + "(\"id\",\"code\",\"amount\") VALUES (2,'B',20)");
        });
    }
}
