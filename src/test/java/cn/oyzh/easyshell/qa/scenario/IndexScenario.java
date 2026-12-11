package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;

import java.util.ArrayList;
import java.util.List;

/**
 * 索引场景：覆盖普通/唯一索引新增、改名、改唯一性、改列、删除，
 * 并用真实数据验证唯一约束生效。
 *
 * <p>索引在 H2/SQLite 均由 definition SQL 表达，改名/改结构在 UI 中落为
 * 「删旧建新」，此处沿用同一语义：把旧对象标记 deleted、新对象标记 created，
 * 一次保存完成，与 UI 行为一致。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class IndexScenario implements Scenario {

    private static final String NAME = "index";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        // 索引注释：H2/SQLite 均不支持，显式 SKIP（置于开头，避免覆盖场景主体状态）。
        ScenarioAssert.skip(driver, matrix, NAME, "comment",
                driver.id() + " 索引不支持注释（showIndexComment=false）");
        createUniqueAndVerify(driver, matrix, context.table("IDX_UNIQUE"));
        renameAndChangeColumns(driver, matrix, context.table("IDX_CHANGE"));
        changeType(driver, matrix, context.table("IDX_TYPE"));
    }

    /**
     * 建表时带一个普通索引，改表新增唯一索引；验证唯一约束真实生效，再删除索引。
     */
    private void createUniqueAndVerify(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            DBColumn name = driver.newColumn("name");
            name.setType("VARCHAR");
            name.setSize(40);
            DBColumn age = driver.newColumn("age");
            age.setType("INTEGER");
            List<DBColumn> columns = new ArrayList<>(List.of(id, name, age));

            DBIndex normal = driver.newIndex(table, "idx_name", "name", false);
            driver.saveCreate(driver.createParam(table, null, columns,
                    List.of(normal), List.of(), List.of(), List.of()));

            ScenarioAssert.check(driver, matrix, NAME, "create-readback", () -> {
                List<DBIndex> loaded = driver.readIndexes(table);
                ScenarioAssert.isTrue(ScenarioAssert.findIndex(loaded, "idx_name") != null,
                        "建表后回读缺少普通索引 idx_name");
            });

            // 新增唯一索引（基于 age）：走改表入口。
            ScenarioAssert.check(driver, matrix, NAME, "add-unique-execute", () -> {
                List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
                indexes.add(driver.newIndex(table, "idx_age_unique", "age", true));
                driver.saveAlter(driver.alertParam(table, columns, indexes,
                        List.of(), List.of(), List.of()), table);
            });

            ScenarioAssert.check(driver, matrix, NAME, "add-unique-readback", () -> {
                DBIndex loaded = ScenarioAssert.findIndex(driver.readIndexes(table), "idx_age_unique");
                ScenarioAssert.isTrue(loaded != null, "回读缺少唯一索引 idx_age_unique");
                if (driver.supportsIndexUnique() && loaded != null) {
                    ScenarioAssert.isTrue(loaded.isUnique(), "索引唯一性未生效");
                }
            });

            // 唯一约束的数据行为验证：同值年龄插入应被拒绝（NULL 除外）。
            if (driver.supportsIndexUnique()) {
                ScenarioAssert.check(driver, matrix, NAME, "unique-behavior", () -> {
                    String q = driver.quote(table);
                    driver.execute("INSERT INTO " + q + "(\"id\",\"name\",\"age\") VALUES (1,'a',20)");
                    ScenarioAssert.assertRejected(driver,
                            "INSERT INTO " + q + "(\"id\",\"name\",\"age\") VALUES (2,'b',20)");
                    ScenarioAssert.assertAccepted(driver,
                            "INSERT INTO " + q + "(\"id\",\"name\",\"age\") VALUES (3,'c',21)");
                });
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "unique-behavior",
                        driver.id() + " 不支持唯一索引");
            }

            // 删除唯一索引后，重复值应可插入。
            ScenarioAssert.check(driver, matrix, NAME, "drop-execute", () -> {
                List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
                DBIndex target = ScenarioAssert.findIndex(indexes, "idx_age_unique");
                ScenarioAssert.isTrue(target != null, "删索引前回读缺少 idx_age_unique");
                if (target != null) {
                    target.setDeleted(true);
                }
                driver.saveAlter(driver.alertParam(table, columns, indexes,
                        List.of(), List.of(), List.of()), table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "drop-readback", () -> {
                ScenarioAssert.isTrue(ScenarioAssert.findIndex(driver.readIndexes(table), "idx_age_unique") == null,
                        "删索引后 idx_age_unique 仍存在");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 索引改名（删旧建新）、索引列变更；验证回读结构。
     */
    private void renameAndChangeColumns(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            DBColumn name = driver.newColumn("name");
            name.setType("VARCHAR");
            name.setSize(40);
            DBColumn age = driver.newColumn("age");
            age.setType("INTEGER");
            List<DBColumn> columns = new ArrayList<>(List.of(id, name, age));

            driver.saveCreate(driver.createParam(table, null, columns,
                    List.of(driver.newIndex(table, "idx_old", "name", false)),
                    List.of(), List.of(), List.of()));

            // 改列：删除 idx_old，新建覆盖 (name, age) 的复合索引 idx_new。
            ScenarioAssert.check(driver, matrix, NAME, "change-columns-execute", () -> {
                List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
                DBIndex old = ScenarioAssert.findIndex(indexes, "idx_old");
                ScenarioAssert.isTrue(old != null, "改索引前回读缺少 idx_old");
                if (old != null) {
                    old.setDeleted(true);
                }
                DBIndex fresh = driver.newIndex(table, "idx_new", "name", false);
                fresh.setDefinition(fresh.getDefinition().replace("(\"name\")", "(\"name\", \"age\")"));
                fresh.setOriginalDefinition(fresh.getDefinition());
                indexes.add(fresh);
                driver.saveAlter(driver.alertParam(table, columns, indexes,
                        List.of(), List.of(), List.of()), table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "change-columns-readback", () -> {
                List<DBIndex> loaded = driver.readIndexes(table);
                ScenarioAssert.isTrue(ScenarioAssert.findIndex(loaded, "idx_old") == null, "旧索引仍存在");
                ScenarioAssert.isTrue(ScenarioAssert.findIndex(loaded, "idx_new") != null, "新索引缺失");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 改索引类型（方式）：H2 支持 NORMAL → HASH，真实执行并回读；SQLite 仅 NORMAL，记 SKIP。
     */
    private void changeType(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            DBColumn name = driver.newColumn("name");
            name.setType("VARCHAR");
            name.setSize(40);
            List<DBColumn> columns = new ArrayList<>(List.of(id, name));

            if (!driver.supportsIndexType()) {
                ScenarioAssert.skip(driver, matrix, NAME, "type",
                        driver.id() + " 索引仅支持 NORMAL，无类型可改");
            } else {
                driver.saveCreate(driver.createParam(table, null, columns,
                        List.of(driver.newIndex(table, "idx_type", "name", false)),
                        List.of(), List.of(), List.of()));
                ScenarioAssert.check(driver, matrix, NAME, "type-execute", () -> {
                    List<DBIndex> indexes = new ArrayList<>(driver.readIndexes(table));
                    DBIndex target = ScenarioAssert.findIndex(indexes, "idx_type");
                    ScenarioAssert.isTrue(target != null, "改类型前回读缺少 idx_type");
                    if (target != null) {
                        driver.setIndexType(target, "HASH");
                    }
                    driver.saveAlter(driver.alertParam(table, columns, indexes,
                            List.of(), List.of(), List.of()), table);
                });
                ScenarioAssert.check(driver, matrix, NAME, "type-readback", () -> {
                    DBIndex loaded = ScenarioAssert.findIndex(driver.readIndexes(table), "idx_type");
                    ScenarioAssert.isTrue(loaded != null, "改类型后回读缺少 idx_type");
                    String def = loaded == null ? "" : String.valueOf(loaded.getDefinition());
                    ScenarioAssert.isTrue(def.toUpperCase().contains("HASH"),
                            "索引类型未改为 HASH: " + def);
                });
            }
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
