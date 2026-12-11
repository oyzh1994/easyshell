package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;

import java.util.ArrayList;
import java.util.List;

/**
 * SQL 预览风险扫描场景：把「能保存」与「保存是否安全」拆成两个断言集。
 *
 * <p>不执行危险 DDL，只对表设计页生成的 SQL 做 lint：删列/删表要被标记，
 * 重命名要被标记，新增 NOT NULL 无默认值要被标记或走重建路径，混用 DDL/DML
 * 不应出现；PostgreSQL 专项规则用合成 SQL 自检，避免 H2/SQLite 假失败。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class SqlRiskScenario implements Scenario {

    private static final String NAME = "sql-risk-lint";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(DbDriver driver, CoverageMatrix matrix, ScenarioContext context) {
        String table = context.table("RISK_LINT");
        driver.dropTableIfExists(table);
        try {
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
            DBTableCreateParam<?> createParam =
                    driver.createParam(table, null, new ArrayList<>(List.of(id, name, note)));
            driver.saveCreate(createParam);

            String dropSql = checkDropRisk(driver, matrix, table);
            String renameSql = checkRenameRisk(driver, matrix, table);
            String notNullSql = checkNotNullRisk(driver, matrix, table);
            checkNoMixedDdlDml(driver, matrix, dropSql, renameSql, notNullSql);
            checkPostgresRule(driver, matrix);
        } finally {
            driver.dropTableIfExists(table);
        }
    }

    /**
     * 删列：DROP COLUMN 或重建表的 DROP TABLE 都应被扫描为高风险。
     */
    private String checkDropRisk(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        DBColumn note = ScenarioAssert.findColumn(columns, "note");
        ScenarioAssert.isTrue(note != null, "删列风险扫描前缺少 note 列");
        note.setDeleted(true);
        DBTableAlertParam<?> param = driver.alertParam(table, columns);
        String sql = driver.previewAlter(param);
        ScenarioAssert.check(driver, matrix, NAME, "drop-flagged", () -> {
            List<SqlRiskScanner.Finding> findings = SqlRiskScanner.scan(sql, false);
            ScenarioAssert.isTrue(SqlRiskScanner.hasCode(findings, "DS103"),
                    "删列预览未被标记为高风险: " + sql);
        });
        return sql;
    }

    /**
     * 字段重命名：直接 RENAME 或整表重建都应被扫描为破坏性变更。
     */
    private String checkRenameRisk(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        DBColumn name = ScenarioAssert.findColumn(columns, "name");
        ScenarioAssert.isTrue(name != null, "重命名风险扫描前缺少 name 列");
        name.setName("renamed");
        String sql = driver.previewAlter(driver.alertParam(table, columns));
        ScenarioAssert.check(driver, matrix, NAME, "rename-flagged", () -> {
            List<SqlRiskScanner.Finding> findings = SqlRiskScanner.scan(sql, false);
            ScenarioAssert.isTrue(SqlRiskScanner.hasCode(findings, "BC101")
                            || SqlRiskScanner.hasCode(findings, "DS103"),
                    "重命名预览未被标记为破坏性变更: " + sql);
        });
        return sql;
    }

    /**
     * 新增 NOT NULL 无默认值：直接 ADD 要被标记；整表重建路径单独记录说明。
     */
    private String checkNotNullRisk(DbDriver driver, CoverageMatrix matrix, String table) {
        List<DBColumn> columns = new ArrayList<>(driver.readColumns(table));
        DBColumn strict = driver.newColumn("strict_col");
        strict.setType("VARCHAR");
        strict.setSize(20);
        strict.setNullable(false);
        strict.setCreated(true);
        columns.add(strict);
        String sql = driver.previewAlter(driver.alertParam(table, columns));
        ScenarioAssert.check(driver, matrix, NAME, "not-null-flagged", () -> {
            List<SqlRiskScanner.Finding> findings = SqlRiskScanner.scan(sql, false);
            boolean rebuild = sql != null && sql.toUpperCase().contains("CREATE TABLE");
            ScenarioAssert.isTrue(SqlRiskScanner.hasCode(findings, "MF103") || rebuild,
                    "新增 NOT NULL 无默认值既未标记风险也未走重建路径: " + sql);
        });
        return sql == null ? "" : sql;
    }

    /**
     * 表设计预览不应混用 DDL 与 DML（MySQL 等引擎不具备事务性 DDL）。
     */
    private void checkNoMixedDdlDml(DbDriver driver, CoverageMatrix matrix,
                                    String dropSql, String renameSql, String notNullSql) {
        ScenarioAssert.check(driver, matrix, NAME, "no-mixed-ddl-dml", () -> {
            String all = dropSql + "\n" + renameSql + "\n" + notNullSql;
            List<SqlRiskScanner.Finding> findings = SqlRiskScanner.scan(all, false);
            ScenarioAssert.isTrue(!SqlRiskScanner.hasCode(findings, "TX101"),
                    "表设计预览混用了 DDL 与 DML: " + all);
        });
    }

    /**
     * PostgreSQL 专项规则自检：合成 SQL 验证开关生效，不依赖当前方言能力。
     */
    private void checkPostgresRule(DbDriver driver, CoverageMatrix matrix) {
        ScenarioAssert.check(driver, matrix, NAME, "postgres-rule-self-check", () -> {
            String sql = "CREATE INDEX \"idx\" ON \"t\" (\"c\");";
            ScenarioAssert.isTrue(SqlRiskScanner.hasCode(SqlRiskScanner.scan(sql, true), "PG101"),
                    "PostgreSQL 模式未识别非 CONCURRENTLY 建索引");
            ScenarioAssert.isTrue(!SqlRiskScanner.hasCode(SqlRiskScanner.scan(sql, false), "PG101"),
                    "非 PostgreSQL 模式不应启用 PG101 规则");
        });
    }
}
