package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.ArrayList;
import java.util.List;

/**
 * UI 校验场景：无效行不得进入保存参数。
 *
 * <p>表设计页的 validate() 会拦截无效字段/索引/外键/触发器/检查，items()
 * 也会把无效行从保存集合里剔除。这里先断言这些对象的 isInvalid() 被正确识别，
 * 再按 UI 的过滤语义构造参数，确认生成的 SQL 不含无效对象且可真实执行。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class InvalidDesignItemScenario implements Scenario {

    private static final String NAME = "invalid-design-items";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("INVALID");
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            DBColumn valid = driver.newColumn("valid_col");
            valid.setType("VARCHAR");
            valid.setSize(20);

            DBColumn badColumn = driver.newColumn("");
            badColumn.setType("VARCHAR");
            badColumn.setSize(10);
            DBIndex badIndex = driver.newIndex(table, "", "valid_col", false);
            badIndex.setDefinition("");
            DBForeignKey badFk = driver.newForeignKey("", "valid_col", "missing_parent", "id", "NO ACTION");
            DBTrigger badTrigger = driver.newTrigger(table, "bad_trigger", "AFTER INSERT", "");
            DBCheck badCheck = driver.newCheck("bad_check", "");

            ScenarioAssert.check(driver, matrix, NAME, "invalid-flags", () -> {
                ScenarioAssert.isTrue(!id.isInvalid() && !valid.isInvalid(), "合法字段被误判为无效");
                ScenarioAssert.isTrue(badColumn.isInvalid(), "空名称字段未标记为无效");
                ScenarioAssert.isTrue(badIndex.isInvalid(), "空字段索引未标记为无效");
                ScenarioAssert.isTrue(badFk.isInvalid(), "空字段外键未标记为无效");
                ScenarioAssert.isTrue(badTrigger.isInvalid(), "空定义触发器未标记为无效");
                ScenarioAssert.isTrue(badCheck.isInvalid(), "空定义检查未标记为无效");
            });

            // UI items() 过滤无效行；deleted 行仍保留供生成器处理删除。
            List<DBColumn> columns = new ArrayList<>(List.of(id, valid));
            DBColumn deletedColumn = driver.newColumn("deleted_col");
            deletedColumn.setType("VARCHAR");
            deletedColumn.setSize(10);
            deletedColumn.setDeleted(true);
            columns.add(deletedColumn);

            var param = driver.createParam(table, null, columns,
                    List.of(), List.of(), List.of(), List.of());
            ScenarioAssert.check(driver, matrix, NAME, "filtered-sql", () -> {
                String sql = driver.previewCreate(param);
                String upper = sql.toUpperCase();
                ScenarioAssert.isTrue(!upper.contains("BAD_INDEX") && !upper.contains("BAD_FK")
                                && !upper.contains("BAD_TRIGGER") && !upper.contains("BAD_CHECK"),
                        "无效对象进入了 SQL 预览: " + sql);
                ScenarioAssert.isTrue(!upper.contains("DELETED_COL"), "删除行进入了建表定义: " + sql);
            });
            ScenarioAssert.check(driver, matrix, NAME, "filtered-execute", () -> {
                driver.saveCreate(param);
                List<DBColumn> loaded = driver.readColumns(table);
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "valid_col") != null, "有效字段缺失");
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "deleted_col") == null, "删除字段仍存在");
                ScenarioAssert.isTrue(driver.readIndexes(table).stream()
                                .noneMatch(item -> "bad_index".equalsIgnoreCase(item.getName())),
                        "无效索引仍存在");
                ScenarioAssert.isTrue(driver.readTriggers(table).stream()
                                .noneMatch(item -> "bad_trigger".equalsIgnoreCase(item.getName())),
                        "无效触发器仍存在");
                ScenarioAssert.isTrue(driver.readChecks(table).stream()
                                .noneMatch(item -> "bad_check".equalsIgnoreCase(item.getName())),
                        "无效检查仍存在");
                ScenarioAssert.isTrue(driver.readForeignKeys(table).stream()
                                .noneMatch(item -> "bad_fk".equalsIgnoreCase(item.getName())),
                        "无效外键仍存在");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
