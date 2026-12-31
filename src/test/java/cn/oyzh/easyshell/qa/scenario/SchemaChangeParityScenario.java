package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 结构变更数据保全场景，借鉴 Alembic / django-test-migrations 的「旧形状进、新形状出」，
 * 以及 SQLite batch 重建静默丢匿名 CHECK、迁移幂等重跑的实测案例。
 *
 * <p>与 {@link RoundTripAlterScenario} 不同：这里先用旧 schema 插入「不规整行」
 * （NULL、单词、超长值），再做结构变更并逐行断言；同时验证重建后命名/匿名 CHECK
 * 的约束清单和行为、依赖视图仍然可用、重复 DDL 被显式拒绝且不破坏已建对象。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class SchemaChangeParityScenario implements Scenario {

    private static final String NAME = "schema-change-parity";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        awkwardRowsPreserved(driver, matrix, context.table("PARITY_ROWS"));
        unnamedCheckSurvivesRebuild(driver, matrix, context.table("PARITY_CHECK"));
        dependentViewAfterChange(driver, matrix, context.table("PARITY_VIEW"));
        idempotentReapply(driver, matrix, context.table("PARITY_IDEMP"));
    }

    /**
     * 与 UI 表设计页的 load→save 全量语义一致：回读现存 CHECK/FK 并原样传回，
     * 否则 SQLite 重建表时会把未传入的约束视为删除。
     */
    private static DBTableAlertParam<?> alertWithConstraints(DbDriver driver, String table,
                                                             List<DBColumn> columns) {
        return driver.alertParam(table, columns, List.of(), List.of(),
                driver.readChecks(table), driver.readForeignKeys(table));
    }

    /**
     * 旧形状的不规整行在加列/改长度后必须逐行保全，不能只断言行数。
     */
    private void awkwardRowsPreserved(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            DBColumn fullName = driver.newColumn("full_name");
            fullName.setType("VARCHAR");
            fullName.setSize(60);
            fullName.setNullable(true);
            DBColumn age = driver.newColumn("age");
            age.setType("INTEGER");
            age.setNullable(true);
            String longName = "x".repeat(55);

            ScenarioAssert.check(driver, matrix, NAME, "awkward-baseline-create", () ->
                    driver.saveCreate(driver.createParam(table, null,
                            new ArrayList<>(List.of(id, fullName, age)))));
            ScenarioAssert.check(driver, matrix, NAME, "awkward-baseline-seed", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"full_name\",\"age\") VALUES (1,'Ada Lovelace',30)");
                driver.execute("INSERT INTO " + q + "(\"id\",\"full_name\",\"age\") VALUES (2,'Plato',NULL)");
                driver.execute("INSERT INTO " + q + "(\"id\",\"full_name\",\"age\") VALUES (3,NULL,200)");
                driver.execute("INSERT INTO " + q + "(\"id\",\"full_name\",\"age\") VALUES (4,'" + longName + "',1)");
            });

            ScenarioAssert.check(driver, matrix, NAME, "awkward-alter-execute", () -> {
                List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
                DBColumn nameColumn = ScenarioAssert.findColumn(columns, "full_name");
                ScenarioAssert.isTrue(nameColumn != null, "变更前缺少 full_name 列");
                if (driver.supportsColumnSizeReadback()) {
                    nameColumn.setSize(120);
                }
                DBColumn first = driver.newColumn("first_name");
                first.setType("VARCHAR");
                first.setSize(40);
                first.setNullable(true);
                first.setCreated(true);
                columns.add(first);
                driver.saveAlter(alertWithConstraints(driver, table, columns), table);
            });

            ScenarioAssert.check(driver, matrix, NAME, "awkward-rows-preserved", () -> {
                String q = driver.quote(table);
                ScenarioAssert.equals("Ada Lovelace", ScenarioAssert.queryString(driver,
                        "SELECT \"full_name\" AS \"value\" FROM " + q + " WHERE \"id\"=1"),
                        "多段姓名被结构变更改写");
                ScenarioAssert.equals("Plato", ScenarioAssert.queryString(driver,
                        "SELECT \"full_name\" AS \"value\" FROM " + q + " WHERE \"id\"=2"),
                        "单词姓名被结构变更改写");
                ScenarioAssert.equals(null, ScenarioAssert.queryString(driver,
                        "SELECT \"full_name\" AS \"value\" FROM " + q + " WHERE \"id\"=3"),
                        "NULL 姓名被结构变更改写");
                ScenarioAssert.equals(longName, ScenarioAssert.queryString(driver,
                        "SELECT \"full_name\" AS \"value\" FROM " + q + " WHERE \"id\"=4"),
                        "超长值被结构变更截断");
                for (int rowId : new int[]{1, 2, 3, 4}) {
                    ScenarioAssert.equals(null, ScenarioAssert.queryString(driver,
                            "SELECT \"first_name\" AS \"value\" FROM " + q + " WHERE \"id\"=" + rowId),
                            "新增列意外回填了旧数据: id=" + rowId);
                }
                ScenarioAssert.equals(4L, ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + q), "结构变更后行数变化");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * SQLite 重建表时必须保留匿名 CHECK：断言约束清单与真实拒绝行为，而不是只看表存在。
     */
    private void unnamedCheckSurvivesRebuild(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            String q = driver.quote(table);
            ScenarioAssert.check(driver, matrix, NAME, "check-baseline-create", () -> {
                driver.execute("CREATE TABLE " + q + " (\"id\" INTEGER NOT NULL PRIMARY KEY, "
                        + "\"age\" INTEGER, CONSTRAINT ck_parity_positive CHECK (\"age\" >= 0), "
                        + "CHECK (\"age\" < 100))");
                driver.execute("INSERT INTO " + q + "(\"id\",\"age\") VALUES (1,5)");
            });

            ScenarioAssert.check(driver, matrix, NAME, "check-rebuild-execute", () -> {
                List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
                DBColumn note = driver.newColumn("note");
                note.setType("VARCHAR");
                note.setSize(20);
                note.setNullable(true);
                note.setCreated(true);
                columns.add(note);
                driver.saveAlter(alertWithConstraints(driver, table, columns), table);
            });

            ScenarioAssert.check(driver, matrix, NAME, "check-inventory-after-rebuild", () ->
                    ScenarioAssert.isTrue(driver.readChecks(table).size() >= 2,
                            "重建后约束清单少于 2 条（命名 CHECK 或匿名 CHECK 丢失）"));

            ScenarioAssert.check(driver, matrix, NAME, "check-behavior-after-rebuild", () -> {
                ScenarioAssert.assertAccepted(driver,
                        "INSERT INTO " + q + "(\"id\",\"age\") VALUES (2,20)");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"age\") VALUES (3,-1)");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"age\") VALUES (4,1000)");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 依赖视图在表加列/改长度后必须仍可查询，且原有数据不变。
     */
    private void dependentViewAfterChange(DbDriver driver, CoverageMatrix matrix, String table) {
        String view = table + "_VIEW";
        driver.dropTableIfExists(table);
        try {
            String q = driver.quote(table);
            String vq = driver.quote(view);
            String viewDefinition = "SELECT \"id\", \"name\" AS \"value\" FROM " + q;
            ScenarioAssert.check(driver, matrix, NAME, "dependent-view-baseline", () -> {
                DBColumn id = driver.newColumn("id");
                id.setType("INTEGER");
                id.setPrimaryKey(true);
                DBColumn name = driver.newColumn("name");
                name.setType("VARCHAR");
                name.setSize(40);
                name.setNullable(true);
                driver.saveCreate(driver.createParam(table, null, new ArrayList<>(List.of(id, name))));
                driver.execute("INSERT INTO " + q + "(\"id\",\"name\") VALUES (1,'alpha')");
                driver.execute("INSERT INTO " + q + "(\"id\",\"name\") VALUES (2,'beta')");
                driver.execute("CREATE VIEW " + vq + " AS " + viewDefinition);
            });

            // SQLite 重建表时若依赖视图仍在，DROP TABLE 后的 RENAME 阶段会校验视图并报
            // 「no such table」。UI 侧的稳妥顺序是先摘视图、改表、再按原定义恢复。
            ScenarioAssert.check(driver, matrix, NAME, "dependent-view-alter-execute", () -> {
                // Derby 等方言不支持 DROP VIEW IF EXISTS，先按存在清理：视图由本场景刚建，直接 DROP
                try {
                    driver.execute("DROP VIEW " + vq);
                } catch (Exception ignored) {
                    // 视图不存在时忽略
                }
                List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
                DBColumn extra = driver.newColumn("extra");
                extra.setType("VARCHAR");
                extra.setSize(20);
                extra.setNullable(true);
                extra.setCreated(true);
                columns.add(extra);
                driver.saveAlter(alertWithConstraints(driver, table, columns), table);
                driver.execute("CREATE VIEW " + vq + " AS " + viewDefinition);
            });

            ScenarioAssert.check(driver, matrix, NAME, "dependent-view-after-change", () -> {
                ScenarioAssert.equals(2L, ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + vq), "变更后视图行数变化");
                ScenarioAssert.equals("alpha", ScenarioAssert.queryString(driver,
                        "SELECT \"value\" AS \"value\" FROM " + vq + " WHERE \"id\"=1"),
                        "变更后视图值变化");
            });
        } finally {
            try {
                driver.execute("DROP VIEW " + driver.quote(view));
            } catch (Exception ignored) {
                // 清理失败不掩盖测试结论
            }
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 幂等重跑：重复创建同一唯一索引必须被显式拒绝，且已建索引的约束仍然生效。
     */
    private void idempotentReapply(DbDriver driver, CoverageMatrix matrix, String table) {
        String index = table + "_IDX";
        driver.dropTableIfExists(table);
        try {
            String q = driver.quote(table);
            ScenarioAssert.check(driver, matrix, NAME, "idempotent-baseline", () -> {
                DBColumn id = driver.newColumn("id");
                id.setType("INTEGER");
                id.setPrimaryKey(true);
                DBColumn code = driver.newColumn("code");
                code.setType("VARCHAR");
                code.setSize(20);
                code.setNullable(true);
                driver.saveCreate(driver.createParam(table, null, new ArrayList<>(List.of(id, code))));
                driver.execute("CREATE UNIQUE INDEX " + driver.quote(index) + " ON " + q + "(\"code\")");
                driver.execute("INSERT INTO " + q + "(\"id\",\"code\") VALUES (1,'A')");
            });

            if (driver.supportsDuplicateIndexRejection()) {
                ScenarioAssert.check(driver, matrix, NAME, "idempotent-duplicate-ddl-rejected", () ->
                        ScenarioAssert.assertRejected(driver,
                                "CREATE UNIQUE INDEX " + driver.quote(index) + " ON " + q + "(\"code\")"));
            } else {
                ScenarioAssert.skip(driver, matrix, NAME, "idempotent-duplicate-ddl-rejected",
                        driver.id() + " 允许重复创建同名索引");
            }

            ScenarioAssert.check(driver, matrix, NAME, "idempotent-original-index-still-enforces", () -> {
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"code\") VALUES (2,'A')");
                ScenarioAssert.equals(1L, ScenarioAssert.queryLong(driver,
                        "SELECT COUNT(*) AS \"value\" FROM " + q), "重复 DDL 破坏了原有数据");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
