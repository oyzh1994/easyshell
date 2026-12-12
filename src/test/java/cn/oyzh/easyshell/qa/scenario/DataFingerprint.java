package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;

import java.util.List;

/**
 * 数据指纹：按固定列顺序与主键排序，把表数据折叠成可比较的字符串。
 *
 * <p>借鉴迁移测试里的 fingerprint 做法：结构变更前后不只断言 DDL 成功，还要
 * 证明未涉及的数据没有被静默改写。方言差异通过显式列名 + 别名规避，避免在
 * 场景里依赖数据库特有的聚合函数。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class DataFingerprint {

    private DataFingerprint() {
    }

    /**
     * 计算数据指纹。
     *
     * @param driver      方言驱动
     * @param table       表名
     * @param orderColumn 排序列（通常为主键）
     * @param columns     参与指纹的列，按传入顺序参与比较
     * @return 指纹字符串；无数据返回空串
     */
    public static String of(DbDriver driver, String table, String orderColumn, List<String> columns) {
        StringBuilder sql = new StringBuilder("SELECT ");
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sql.append(", ");
            }
            sql.append(driver.quote(columns.get(i)))
                    .append(" AS ")
                    .append(driver.quote("c" + i));
        }
        sql.append(" FROM ").append(driver.quote(table))
                .append(" ORDER BY ").append(driver.quote(orderColumn));
        String query = sql.toString();
        DBQueryResults<? extends DBQueryResult> results =
                driver.client().executeSql(driver.dbName(), driver.schema(), query);
        ScenarioAssert.isTrue(results != null && results.isSuccess(),
                "数据指纹查询失败: " + query + " -> "
                        + (results == null ? "null results" : results.getErrMsg()));
        List<? extends DBQueryResult> resultList = results.getResults();
        ScenarioAssert.isTrue(resultList != null && !resultList.isEmpty(),
                "数据指纹查询无结果集: " + query);
        List<? extends DBRecord> records = resultList.getFirst().getRecords();
        if (records == null || records.isEmpty()) {
            return "";
        }
        StringBuilder fingerprint = new StringBuilder();
        for (DBRecord record : records) {
            for (int i = 0; i < columns.size(); i++) {
                Object value = record.getValue("c" + i);
                fingerprint.append(value == null ? "\u0000" : String.valueOf(value)).append('\u001f');
            }
            fingerprint.append('\u001e');
        }
        return fingerprint.toString();
    }
}
