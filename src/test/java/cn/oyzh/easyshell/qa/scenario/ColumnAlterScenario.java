package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 字段修改场景：覆盖默认值、长度、类型、可空性、注释、重命名的组合变更。
 *
 * <p>每个子场景独立建表，避免前一步变更影响后一步判定。方言不支持回读的能力
 * （如 SQLite 的列注释/长度）显式记 SKIP，数据类断言仍真实执行。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ColumnAlterScenario implements Scenario {

    private static final String NAME = "column-alter";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        alterDefault(driver, matrix, context.table("ALTER_DEFAULT"));
        alterSize(driver, matrix, context.table("ALTER_SIZE"));
        alterType(driver, matrix, context.table("ALTER_TYPE"));
        alterNullable(driver, matrix, context.table("ALTER_NULL"));
        alterComment(driver, matrix, context.table("ALTER_COMMENT"));
        renameColumn(driver, matrix, context.table("ALTER_RENAME"));
    }

    /**
     * 建一张带主键 id 与可变字段 v 的表，返回可继续编辑的列集合。
     */
    private List<DBColumn> createBase(DbDriver driver, CoverageMatrix matrix,
                                      String table, String vType, Integer size, String step,
                                      String defaultValue) {
        DBColumn id = driver.newColumn("id");
        id.setType("INTEGER");
        id.setPrimaryKey(true);
        id.setNullable(false);
        DBColumn v = driver.newColumn("v");
        v.setType(vType);
        if (size != null) {
            v.setSize(size);
        }
        v.setNullable(true);
        if (defaultValue != null) {
            v.setDefaultValue(defaultValue);
        }
        List<DBColumn> columns = new ArrayList<>(List.of(id, v));
        driver.saveCreate(driver.createParam(table, null, columns));
        ScenarioAssert.check(driver, matrix, NAME, step + "-readback", () -> {
            List<DBColumn> loaded = driver.readColumns(table);
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "id") != null, "建表后缺少 id");
            ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "v") != null, "建表后缺少 v");
        });
        return new ArrayList<>(driver.readColumns(table));
    }

    /**
     * 改默认值：为空列补充默认值后，新插入行应取到默认值。
     */
    private void alterDefault(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> base = createBase(driver, matrix, table, "VARCHAR", 30, "default", null);
            DBColumn v = ScenarioAssert.findColumn(base, "v");
            v.setDefaultValue("'SET'");
            driver.saveAlter(driver.alertParam(table, base), table);

            ScenarioAssert.check(driver, matrix, NAME, "default-behavior", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\") VALUES (1)");
                String read = ScenarioAssert.queryString(driver,
                        "SELECT \"v\" AS \"value\" FROM " + q + " WHERE \"id\"=1");
                ScenarioAssert.equals("SET", read, "改默认值未生效");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 改长度：支持长度回读的方言精确断言，否则以数据保留证明重建成功。
     */
    private void alterSize(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> base = createBase(driver, matrix, table, "VARCHAR", 20, "size", null);
            ScenarioAssert.check(driver, matrix, NAME, "size-execute", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"v\") VALUES (1,'keep')");
                DBColumn v = ScenarioAssert.findColumn(base, "v");
                v.setSize(90);
                driver.saveAlter(driver.alertParam(table, base), table);
            });
            if (driver.supportsColumnSizeReadback()) {
                ScenarioAssert.check(driver, matrix, NAME, "size-readback", () -> {
                    DBColumn v = ScenarioAssert.findColumn(driver.readColumns(table), "v");
                    ScenarioAssert.equals(90, v == null ? null : v.getSize(), "改长度未生效");
                });
            } else {
                // 动态类型方言：以数据保留证明改长度重建成功。
                ScenarioAssert.check(driver, matrix, NAME, "size-data", () -> {
                    String read = ScenarioAssert.queryString(driver,
                            "SELECT \"v\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
                    ScenarioAssert.equals("keep", read, "改长度重建后数据丢失");
                });
                ScenarioAssert.skip(driver, matrix, NAME, "size-readback",
                        driver.id() + " 目录不回读列长度，改长度由数据保留验证");
            }
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 改类型：VARCHAR → INTEGER，写入整数并按数值读回。
     */
    private void alterType(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> base = createBase(driver, matrix, table, "VARCHAR", 20, "type", null);
            if (!driver.supportsColumnTypeAlter()) {
                ScenarioAssert.skip(driver, matrix, NAME, "type",
                        driver.id() + " 不支持修改字段基类型");
                return;
            }
            ScenarioAssert.check(driver, matrix, NAME, "type-execute", () -> {
                DBColumn v = ScenarioAssert.findColumn(base, "v");
                v.setType("BIGINT");
                v.setSize(null);
                driver.saveAlter(driver.alertParam(table, base), table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "type-behavior", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"v\") VALUES (1,99)");
                String read = ScenarioAssert.queryString(driver,
                        "SELECT CAST(\"v\" AS VARCHAR(32672)) AS \"value\" FROM " + q + " WHERE \"id\"=1");
                ScenarioAssert.equals("99", read, "改类型未生效");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 改可空性：由可空改为非空后，插入 NULL 应被拒绝。
     */
    private void alterNullable(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> base = createBase(driver, matrix, table, "VARCHAR", 20, "null", null);
            DBColumn v = ScenarioAssert.findColumn(base, "v");
            v.setNullable(false);
            driver.saveAlter(driver.alertParam(table, base), table);
            ScenarioAssert.check(driver, matrix, NAME, "null-not-null", () -> {
                String q = driver.quote(table);
                ScenarioAssert.assertRejected(driver,
                        "INSERT INTO " + q + "(\"id\",\"v\") VALUES (1,NULL)");
                ScenarioAssert.assertAccepted(driver,
                        "INSERT INTO " + q + "(\"id\",\"v\") VALUES (2,'ok')");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 改注释：方言回读注释才断言，否则记 SKIP。
     */
    private void alterComment(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> base = createBase(driver, matrix, table, "VARCHAR", 20, "comment", null);
            if (!driver.supportsColumnComment()) {
                ScenarioAssert.skip(driver, matrix, NAME, "comment",
                        driver.id() + " 目录不回读列注释");
                return;
            }
            DBColumn v = ScenarioAssert.findColumn(base, "v");
            v.setComment("new comment");
            driver.saveAlter(driver.alertParam(table, base), table);
            ScenarioAssert.check(driver, matrix, NAME, "comment-readback", () -> {
                DBColumn loaded = ScenarioAssert.findColumn(driver.readColumns(table), "v");
                ScenarioAssert.equals("new comment", loaded == null ? null : loaded.getComment(), "改注释未生效");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 字段重命名：改后回读应只见新名，数据保留。
     */
    private void renameColumn(DbDriver driver, CoverageMatrix matrix, String table) {
        driver.dropTableIfExists(table);
        try {
            List<DBColumn> base = createBase(driver, matrix, table, "VARCHAR", 20, "rename", null);
            ScenarioAssert.check(driver, matrix, NAME, "rename-execute", () -> {
                String q = driver.quote(table);
                driver.execute("INSERT INTO " + q + "(\"id\",\"v\") VALUES (1,'keep')");
                DBColumn v = ScenarioAssert.findColumn(base, "v");
                v.setName("renamed");
                driver.saveAlter(driver.alertParam(table, base), table);
            });
            ScenarioAssert.check(driver, matrix, NAME, "rename-readback", () -> {
                List<DBColumn> loaded = driver.readColumns(table);
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "v") == null, "重命名后旧名仍存在");
                ScenarioAssert.isTrue(ScenarioAssert.findColumn(loaded, "renamed") != null, "重命名后新名缺失");
                String read = ScenarioAssert.queryString(driver,
                        "SELECT \"renamed\" AS \"value\" FROM " + driver.quote(table) + " WHERE \"id\"=1");
                ScenarioAssert.equals("keep", read, "重命名后数据丢失");
            });
        } finally {
            driver.dropTableIfExists(table);
        }
    }
}
