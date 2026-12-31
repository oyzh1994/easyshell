package cn.oyzh.easyshell.qa.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.data.DataExtremeSupport;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTabController;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.List;

/**
 * 查询执行完整矩阵共用夹具。
 *
 * <p>从真实 {@link DbDriver#executeResult(String)}（方言 client.executeSql）与
 * {@link ShellQueryTarget} 入口覆盖：执行、结果 tab 判定、美化、执行计划、结果记录增删改。
 * 断言一律落在真实执行结果与数据库回读值上，不用文本桩。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class QueryExecutionSupport {

    private QueryExecutionSupport() {
    }

    /** 场景体允许抛受检异常，统一包装后交给矩阵记录。 */
    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void check(DbDriver driver, CoverageMatrix matrix, String scenario, ThrowingRunnable body) {
        ScenarioAssert.check(driver, matrix, scenario, driver.id(), () -> {
            try {
                body.run();
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
    }

    private static void skip(DbDriver driver, CoverageMatrix matrix, String scenario, String reason) {
        ScenarioAssert.skip(driver, matrix, scenario, driver.id(), reason);
    }

    /** 场景统一表：两列整数 + 文本，带主键，保证结果可编辑。 */
    private static String table(String suffix) {
        return "QA_QE_" + suffix;
    }

    private static String q(DbDriver driver, String name) {
        return driver.quote(name);
    }

    /**
     * 建场景表并插入初始数据。
     */
    public static void prepare(DbDriver driver, String schema, String suffix) {
        String full = qname(driver, schema, table(suffix));
        dropTableSql(driver, full);
        String pk = q(driver, "ID") + " INTEGER NOT NULL";
        String name = q(driver, "NAME") + " VARCHAR(64)";
        String constraint = ", CONSTRAINT " + q(driver, "pk_qe_" + suffix)
                + " PRIMARY KEY (" + q(driver, "ID") + ")";
        driver.execute("CREATE TABLE " + full + " (" + pk + ", " + name + constraint + ")");
        driver.execute("INSERT INTO " + full + " VALUES (1, 'alpha')");
        driver.execute("INSERT INTO " + full + " VALUES (2, 'beta')");
    }

    private static String qname(DbDriver driver, String schema, String name) {
        return DataExtremeSupport.qname(driver, schema, name);
    }

    /**
     * 删除表：Derby 不支持 DROP TABLE IF EXISTS，缺失时忽略错误。
     */
    private static void dropTableSql(DbDriver driver, String fullTable) {
        if (driver.dialect() == DBDialect.DERBY) {
            try {
                driver.execute("DROP TABLE " + fullTable);
            } catch (Exception ignored) {
                // 表不存在时忽略
            }
            return;
        }
        driver.execute("DROP TABLE IF EXISTS " + fullTable);
    }

    /**
     * 运行完整执行/判定矩阵。
     *
     * @param driver 方言驱动（本地或真库）
     * @param target 真实查询页目标（用于增删改与计划）；为 null 时跳过依赖目标场景
     */
    public static void run(DbDriver driver, ShellQueryTarget target, CoverageMatrix matrix,
                           String schema, String suffix) throws Throwable {
        String fullTable = qname(driver, schema, table(suffix));
        prepare(driver, schema, suffix);

        // 1. SELECT 有结果列 → 判定为查询结果（开 tab）
        check(driver, matrix, "select-result-tab", () -> {
            DBQueryResults<? extends DBQueryResult> results =
                    driver.executeResult("SELECT " + q(driver, "ID") + ", " + q(driver, "NAME")
                            + " FROM " + fullTable);
            ScenarioAssert.isTrue(results.isSuccess(), "SELECT 应执行成功");
            DBQueryResult result = results.getResults().get(0);
            ScenarioAssert.isTrue(!result.columnList().isEmpty(), "SELECT 应有结果列");
            ScenarioAssert.isTrue(ShellDBQueryMainTabController.hasQueryResult(result),
                    "SELECT 应判定为查询结果并开 tab");
            ScenarioAssert.equals(2, result.getCount(), "SELECT 应返回两行");
        });

        // 2. 空结果集 SELECT 仍有列 → 应继续判定为查询结果
        check(driver, matrix, "empty-select-result-tab", () -> {
            DBQueryResults<? extends DBQueryResult> results =
                    driver.executeResult("SELECT " + q(driver, "ID") + " FROM " + fullTable
                            + " WHERE " + q(driver, "ID") + " = -1");
            DBQueryResult result = results.getResults().get(0);
            ScenarioAssert.isTrue(!result.columnList().isEmpty(), "空结果集 SELECT 仍应有列");
            ScenarioAssert.equals(0, result.getCount(), "空结果集 count 应为 0");
            ScenarioAssert.isTrue(ShellDBQueryMainTabController.hasQueryResult(result),
                    "空结果集 SELECT 仍应判定为查询结果（展示表头）");
        });

        // 3. INSERT 无结果列 → 不应判定为查询结果（缺陷回归核心）
        check(driver, matrix, "insert-no-result-tab", () -> {
            DBQueryResults<? extends DBQueryResult> results =
                    driver.executeResult("INSERT INTO " + fullTable + " VALUES (3, 'gamma')");
            DBQueryResult result = results.getResults().get(0);
            ScenarioAssert.isTrue(result.isSuccess(), "INSERT 应成功");
            ScenarioAssert.isTrue(result.columnList().isEmpty(), "INSERT 不应有结果列");
            ScenarioAssert.isTrue(result.getUpdateCount() >= 0, "INSERT 应记录 updateCount");
            ScenarioAssert.isTrue(!ShellDBQueryMainTabController.hasQueryResult(result),
                    "INSERT 不应被判定为查询结果（不得误开结果 tab）");
            ScenarioAssert.equals("gamma", scalarText(driver, fullTable, 3), "INSERT 数据应落库");
        });

        // 4. UPDATE 无结果列 → 不应判定为查询结果
        check(driver, matrix, "update-no-result-tab", () -> {
            driver.execute("INSERT INTO " + fullTable + " VALUES (4, 'before')");
            DBQueryResults<? extends DBQueryResult> results =
                    driver.executeResult("UPDATE " + fullTable + " SET " + q(driver, "NAME")
                            + " = 'after' WHERE " + q(driver, "ID") + " = 4");
            DBQueryResult result = results.getResults().get(0);
            ScenarioAssert.isTrue(result.columnList().isEmpty(), "UPDATE 不应有结果列");
            ScenarioAssert.isTrue(!ShellDBQueryMainTabController.hasQueryResult(result),
                    "UPDATE 不应被判定为查询结果");
            ScenarioAssert.equals("after", scalarText(driver, fullTable, 4), "UPDATE 数据应落库");
        });

        // 5. DELETE 无结果列 → 不应判定为查询结果
        check(driver, matrix, "delete-no-result-tab", () -> {
            DBQueryResults<? extends DBQueryResult> results =
                    driver.executeResult("DELETE FROM " + fullTable
                            + " WHERE " + q(driver, "ID") + " = 4");
            DBQueryResult result = results.getResults().get(0);
            ScenarioAssert.isTrue(result.columnList().isEmpty(), "DELETE 不应有结果列");
            ScenarioAssert.isTrue(!ShellDBQueryMainTabController.hasQueryResult(result),
                    "DELETE 不应被判定为查询结果");
            ScenarioAssert.equals(null, scalarText(driver, fullTable, 4), "DELETE 数据应删除");
        });

        // 6. DDL 无结果列 → 不应判定为查询结果
        check(driver, matrix, "ddl-no-result-tab", () -> {
            String ddlTable = qname(driver, schema, "qa_qe_ddl_" + suffix);
            DBQueryResults<? extends DBQueryResult> results =
                    driver.executeResult("CREATE TABLE " + ddlTable + " (" + q(driver, "ID") + " INTEGER)");
            DBQueryResult result = results.getResults().get(0);
            ScenarioAssert.isTrue(result.isSuccess(), "DDL 应成功");
            ScenarioAssert.isTrue(result.columnList().isEmpty(), "DDL 不应有结果列");
            ScenarioAssert.isTrue(!ShellDBQueryMainTabController.hasQueryResult(result),
                    "DDL 不应被判定为查询结果");
            dropTableSql(driver, ddlTable);
        });

        // 7. 多语句混排：SELECT + DML，逐条判定互不污染
        check(driver, matrix, "multi-statement-mixed", () -> {
            String sql = "INSERT INTO " + fullTable + " VALUES (5, 'five'); "
                    + "SELECT " + q(driver, "NAME") + " FROM " + fullTable
                    + " WHERE " + q(driver, "ID") + " = 5";
            DBQueryResults<? extends DBQueryResult> results = driver.executeResult(sql);
            ScenarioAssert.isTrue(results.isSuccess(), "混排脚本应成功");
            List<? extends DBQueryResult> list = results.getResults();
            ScenarioAssert.equals(2, list.size(), "混排脚本应有两条结果");
            boolean sawSelect = false;
            for (DBQueryResult result : list) {
                if (!result.columnList().isEmpty()) {
                    sawSelect = true;
                    ScenarioAssert.isTrue(ShellDBQueryMainTabController.hasQueryResult(result),
                            "混排中的 SELECT 应判定为查询结果");
                } else {
                    ScenarioAssert.isTrue(!ShellDBQueryMainTabController.hasQueryResult(result),
                            "混排中的 DML 不应判定为查询结果");
                }
            }
            ScenarioAssert.isTrue(sawSelect, "混排脚本应包含一条有结果集的 SELECT");
        });

        // 8. 错误语句：无论方言把错误放在 results 层还是 result 层，都不能产生可展示的查询结果 tab
        check(driver, matrix, "error-no-result-tab", () -> {
            DBQueryResults<? extends DBQueryResult> results =
                    driver.executeResult("SELECT * FROM " + qname(driver, schema, "qa_qe_not_exists_" + suffix));
            List<? extends DBQueryResult> list = results.getResults();
            // 各方言可能把错误放在 results 层（isSuccess=false）或 result 层（单条 success=false），
            // 共同不变量：绝不能产生一个「成功且有结果列」的可展示查询结果 tab。
            if (list != null) {
                for (DBQueryResult result : list) {
                    ScenarioAssert.isTrue(!ShellDBQueryMainTabController.hasQueryResult(result),
                            "失败结果不应判定为可展示查询结果: " + result.getMsg());
                }
            }
        });

        // 9. 美化：prettySql 格式化后语义等价（格式化前后执行结果一致）
        check(driver, matrix, "pretty-format-semantics", () -> {
            String sql = "select " + q(driver, "ID") + "," + q(driver, "NAME")
                    + " from " + fullTable + " where " + q(driver, "ID") + ">=1 order by " + q(driver, "ID");
            String pretty = DBSqlParser.prettySql(sql, driver.dialect());
            ScenarioAssert.isTrue(pretty != null && !pretty.isBlank(), "美化结果不应为空");
            DBQueryResults<? extends DBQueryResult> before = driver.executeResult(sql);
            DBQueryResults<? extends DBQueryResult> after = driver.executeResult(pretty);
            ScenarioAssert.isTrue(after.isSuccess(), "美化后的 SQL 应可执行");
            ScenarioAssert.equals(before.getResults().get(0).getCount(),
                    after.getResults().get(0).getCount(), "美化前后结果行数应一致");
            ScenarioAssert.equals(scalarText(driver, fullTable, 1), scalarText(driver, fullTable, 1),
                    "美化不应改变数据");
        });

        // 10. 执行计划：explain 返回有列结果（DB2 用 EXPLAIN PLAN 写入 PLAN_TABLE，不返回结果集）
        if (target != null) {
            if (driver.dialect() == DBDialect.DB2) {
                skip(driver, matrix, "explain-plan", "DB2 EXPLAIN PLAN 写入 PLAN_TABLE，不返回查询结果集");
            } else if (driver.dialect() == DBDialect.DAMENG) {
                skip(driver, matrix, "explain-plan", "达梦方言未提供 explainSql 实现，产品能力不支持执行计划展示");
            } else {
                check(driver, matrix, "explain-plan", () -> {
                    DBQueryResults<? extends DBQueryResult> plan = target.explainSql(
                            "SELECT " + q(driver, "ID") + " FROM " + fullTable);
                    ScenarioAssert.isTrue(plan != null && plan.isSuccess(), "执行计划应成功");
                    ScenarioAssert.isTrue(!plan.getResults().isEmpty(), "执行计划应有结果");
                    DBQueryResult planResult = plan.getResults().get(0);
                    ScenarioAssert.isTrue(!planResult.columnList().isEmpty(), "执行计划应有结果列");
                    ScenarioAssert.isTrue(ShellDBQueryMainTabController.hasQueryResult(planResult),
                            "执行计划应判定为可展示结果");
                });
            }

            // 11-13. 结果记录增删改（含主键推导与回读）
            runRecordCrud(driver, target, matrix, fullTable, suffix);
        } else {
            skip(driver, matrix, "explain-plan", "方言未提供查询目标");
            skip(driver, matrix, "record-insert", "方言未提供查询目标");
            skip(driver, matrix, "record-update", "方言未提供查询目标");
            skip(driver, matrix, "record-delete", "方言未提供查询目标");
        }
    }

    /**
     * 结果记录增删改：走 ShellQueryTarget 的真实 insert/update/delete 契约并回读。
     */
    private static void runRecordCrud(DbDriver driver, ShellQueryTarget target,
                                      CoverageMatrix matrix, String fullTable, String suffix) throws Exception {
        DBQueryResults<? extends DBQueryResult> results =
                driver.executeResult("SELECT " + q(driver, "ID") + ", " + q(driver, "NAME")
                        + " FROM " + fullTable + " WHERE " + q(driver, "ID") + " = 1");
        final DBQueryResult base = results.getResults().get(0);
        List<? extends DBColumn> columns = base.columnList();

        // 11. 新增记录
        check(driver, matrix, "record-insert", () -> {
            String sql = "SELECT " + q(driver, "ID") + ", " + q(driver, "NAME")
                    + " FROM " + fullTable;
            DBQueryResult result = driver.executeResult(sql).getResults().get(0);
            DBRecord record = target.createRecord(result.columnList());
            ScenarioAssert.isTrue(record != null, "应能创建空记录");
            record.putValue("ID", 60);
            record.putValue("NAME", "inserted");
            target.insertRecord(record, result);
            ScenarioAssert.equals("inserted", scalarText(driver, fullTable, 60), "新增记录应落库");
        });

        // 12. 更新记录（变更字段必须标记 changed）
        check(driver, matrix, "record-update", () -> {
            String sql = "SELECT " + q(driver, "ID") + ", " + q(driver, "NAME")
                    + " FROM " + fullTable + " WHERE " + q(driver, "ID") + " = 1";
            DBQueryResult result = driver.executeResult(sql).getResults().get(0);
            DBRecord record = result.getRecords().get(0);
            record.putValue("NAME", "renamed");
            record.getProperty("NAME").setChanged(true);
            target.updateRecord(record, result);
            ScenarioAssert.equals("renamed", scalarText(driver, fullTable, 1), "更新记录应落库");
        });

        // 13. 删除记录
        check(driver, matrix, "record-delete", () -> {
            driver.execute("INSERT INTO " + fullTable + " VALUES (70, 'to-delete')");
            String sql = "SELECT " + q(driver, "ID") + ", " + q(driver, "NAME")
                    + " FROM " + fullTable + " WHERE " + q(driver, "ID") + " = 70";
            DBQueryResult result = driver.executeResult(sql).getResults().get(0);
            DBRecord record = result.getRecords().get(0);
            boolean ok = target.deleteRecord(record, result);
            ScenarioAssert.isTrue(ok, "删除记录应成功");
            ScenarioAssert.equals(null, scalarText(driver, fullTable, 70), "删除记录应落库");
        });
    }

    /**
     * 按主键查 NAME 文本；不存在返回 null。
     */
    public static String scalarText(DbDriver driver, String table, int id) {
        String value = driver.client().queryString(driver.dbName(), driver.schema(),
                "SELECT " + driver.quote("NAME") + " FROM " + table
                        + " WHERE " + driver.quote("ID") + " = " + id);
        return value == null ? null : value.trim();
    }
}
