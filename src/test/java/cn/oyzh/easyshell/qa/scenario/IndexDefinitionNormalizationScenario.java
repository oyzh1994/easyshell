package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.index.DBIndex;

import java.util.ArrayList;
import java.util.List;

/**
 * 索引定义表名归一化场景（H2 改表批次回归）。
 *
 * <p>设计页的索引定义是可编辑文本，改名或手工编辑后可能残留旧表名。
 * H2 改表时若原样执行 {@code CREATE INDEX ... ON "旧表"}，会报
 * {@code Table xxx not found}（42102）。生成器必须以当前表重写 DDL。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class IndexDefinitionNormalizationScenario implements Scenario {

    private static final String NAME = "index-definition-normalization";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        if (driver.dialect() != DBDialect.H2) {
            ScenarioAssert.skip(driver, matrix, NAME, "stale-table-reference",
                    driver.id() + " 不适用：改表批次内索引 DDL 表名归一化仅 H2 支持");
            return;
        }
        String table = context.table("IDX_STALE_REF");
        driver.dropTableIfExists(table);
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            id.setPrimaryKey(true);
            DBColumn name = driver.newColumn("name");
            name.setType("VARCHAR");
            name.setSize(40);
            List<DBColumn> columns = new ArrayList<>(List.of(id, name));
            driver.saveCreate(driver.createParam(table, null, columns,
                    List.of(), List.of(), List.of(), List.of()));

            // 模拟设计页残留旧表名：索引对象属于当前表，定义却仍指向不存在的表。
            DBIndex index = driver.newIndex(table, "idx_stale", "name", false);
            String definition = index.getDefinition();
            String staleDefinition = definition.replace(driver.quote(table), driver.quote("IDX_GONE"));
            ScenarioAssert.isTrue(!definition.equals(staleDefinition), "测试构造失败：未能替换索引定义中的表名");
            index.setDefinition(staleDefinition);
            index.setCreated(true);
            List<DBIndex> indexes = new ArrayList<>(List.of(index));

            ScenarioAssert.check(driver, matrix, NAME, "preview-rewritten", () -> {
                String sql = driver.previewAlter(driver.alertParam(table, columns, indexes,
                        List.of(), List.of(), List.of()));
                ScenarioAssert.isTrue(sql.toUpperCase(java.util.Locale.ROOT)
                                .contains(driver.quote(table).toUpperCase(java.util.Locale.ROOT)),
                        "预览 SQL 未指向真实表 " + table + "：" + sql);
            });

            ScenarioAssert.check(driver, matrix, NAME, "stale-table-reference", () ->
                    driver.saveAlter(driver.alertParam(table, columns, indexes,
                            List.of(), List.of(), List.of()), table));

            ScenarioAssert.check(driver, matrix, NAME, "readback", () -> {
                DBIndex loaded = ScenarioAssert.findIndex(driver.readIndexes(table), "idx_stale");
                ScenarioAssert.isTrue(loaded != null, "索引未创建在真实表 " + table + " 上");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
