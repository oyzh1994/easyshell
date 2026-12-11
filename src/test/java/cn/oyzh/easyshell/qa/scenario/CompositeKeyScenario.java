package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * 复合主键场景：按 UI 的「表级主键约束」表达方式覆盖建表复合主键、
 * 主键数据约束、改表保留主键、以及给已有表追加复合主键。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class CompositeKeyScenario implements Scenario {

    private static final String NAME = "composite-key";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("COMPOSITE_PK");
        driver.dropTableIfExists(table);
        String pk = "PRIMARY KEY (\"tenant_id\", \"code\")";
        try {
            var createParam = driver.createParam(table, null, this.compositeColumns(driver));
            driver.setTableConstraints(createParam.getTable(), pk);
            ScenarioAssert.check(driver, matrix, NAME, "create-sql", () -> {
                String sql = driver.previewCreate(createParam).toUpperCase();
                ScenarioAssert.isTrue(sql.contains("PRIMARY KEY"), "表级复合主键未进入建表 SQL: " + sql);
            });
            driver.saveCreate(createParam);

            String q = driver.quote(table);
            ScenarioAssert.check(driver, matrix, NAME, "pk-behavior", () -> {
                driver.execute("INSERT INTO " + q + "(\"tenant_id\",\"code\",\"name\") VALUES (1,'A','a')");
                driver.execute("INSERT INTO " + q + "(\"tenant_id\",\"code\",\"name\") VALUES (1,'B','b')");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"tenant_id\",\"code\",\"name\") VALUES (1,'A','dup')");
            });

            ScenarioAssert.check(driver, matrix, NAME, "alter-keeps-pk", () -> {
                List<DBColumn> loaded = new ArrayList<>(driver.readColumns(table));
                DBColumn name = ScenarioAssert.findColumn(loaded, "name");
                ScenarioAssert.isTrue(name != null, "改表前回读字段缺失");
                name.setSize(80);
                DBTableAlertParam<?> alert = driver.alertParam(table, loaded);
                if ("sqlite".equals(driver.id())) {
                    // SQLite 改表重建时必须把表级主键写回，否则只剩列级 PK 会超过一个。
                    driver.setTableConstraints(alert.getTable(), pk);
                }
                driver.saveAlter(alert, table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "alter-pk-behavior", () -> {
                String before = ScenarioAssert.queryString(driver,
                        "SELECT \"name\" AS \"value\" FROM " + q + " WHERE \"tenant_id\"=1 AND \"code\"='A'");
                ScenarioAssert.equals("a", before, "改表后原数据丢失");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"tenant_id\",\"code\",\"name\") VALUES (1,'A','dup2')");
            });
        } finally {
            driver.dropTableIfExists(table);
        }

        String toggle = context.table("PK_TOGGLE");
        driver.dropTableIfExists(toggle);
        String togglePk = "PRIMARY KEY (\"id\", \"code\")";
        try {
            DBColumn id = driver.newColumn("id");
            id.setType("INTEGER");
            DBColumn code = driver.newColumn("code");
            code.setType("VARCHAR");
            code.setSize(20);
            DBColumn val = driver.newColumn("val");
            val.setType("INTEGER");
            driver.saveCreate(driver.createParam(toggle, null, new ArrayList<>(List.of(id, code, val))));

            ScenarioAssert.check(driver, matrix, NAME, "add-pk-column-execute", () -> {
                List<DBColumn> loaded = new ArrayList<>(driver.readColumns(toggle));
                DBColumn loadedId = ScenarioAssert.findColumn(loaded, "id");
                DBColumn loadedCode = ScenarioAssert.findColumn(loaded, "code");
                ScenarioAssert.isTrue(loadedId != null && loadedCode != null, "追加主键前回读字段缺失");
                loadedId.setNullable(false);
                loadedCode.setNullable(false);
                DBTableAlertParam<?> alert = driver.alertParam(toggle, loaded);
                driver.setTableConstraints(alert.getTable(), togglePk);
                driver.saveAlter(alert, toggle);
            });
            ScenarioAssert.check(driver, matrix, NAME, "add-pk-column-behavior", () -> {
                String tq = driver.quote(toggle);
                driver.execute("INSERT INTO " + tq + "(\"id\",\"code\",\"val\") VALUES (1,'A',10)");
                driver.execute("INSERT INTO " + tq + "(\"id\",\"code\",\"val\") VALUES (1,'B',20)");
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + tq + "(\"id\",\"code\",\"val\") VALUES (1,'A',99)");
            });
        } finally {
            driver.dropTableIfExists(toggle);
        }
    }

    private List<DBColumn> compositeColumns(DbDriver driver) {
        DBColumn tenant = driver.newColumn("tenant_id");
        tenant.setType("INTEGER");
        tenant.setNullable(false);
        DBColumn code = driver.newColumn("code");
        code.setType("VARCHAR");
        code.setSize(32);
        code.setNullable(false);
        DBColumn name = driver.newColumn("name");
        name.setType("VARCHAR");
        name.setSize(40);
        return new ArrayList<>(List.of(tenant, code, name));
    }
}
