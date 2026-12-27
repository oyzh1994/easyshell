package cn.oyzh.easyshell.query;

import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.sqlserver.ShellSqlServerQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptItem;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * SqlQueryCompletionParityTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-24
 */
public class SqlQueryCompletionParityTest {

    /**
     * 执行uppercaseKeywordsAreSuggested处理
     */
    @Test
    public void uppercaseKeywordsAreSuggested() {
        String sql = "SEL";
        this.assertContains(new ShellMysqlQueryTokenAnalyzer().initPrompts(
                new ShellMysqlQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f), "SELECT");
        this.assertContains(new ShellMariadbQueryTokenAnalyzer().initPrompts(
                new ShellMariadbQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f), "SELECT");
        this.assertContains(new ShellPostgresqlQueryTokenAnalyzer().initPrompts(
                new ShellPostgresqlQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f), "SELECT");
        this.assertContains(new ShellOracleQueryTokenAnalyzer().initPrompts(
                new ShellOracleQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f), "SELECT");
        this.assertContains(new ShellSqlServerQueryTokenAnalyzer().initPrompts(
                new ShellSqlServerQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f), "SELECT");
        this.assertContains(new ShellSqliteQueryTokenAnalyzer().initPrompts(
                new ShellSqliteQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f), "SELECT");
    }

    /**
     * 执行promptsAreAvailableAfterWhitespace处理
     */
    @Test
    public void promptsAreAvailableAfterWhitespace() {
        String sql = "SELECT * FROM ";
        this.assertNotEmpty(new ShellMysqlQueryTokenAnalyzer().initPrompts(
                new ShellMysqlQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f));
        this.assertNotEmpty(new ShellMariadbQueryTokenAnalyzer().initPrompts(
                new ShellMariadbQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f));
        this.assertNotEmpty(new ShellPostgresqlQueryTokenAnalyzer().initPrompts(
                new ShellPostgresqlQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f));
        this.assertNotEmpty(new ShellOracleQueryTokenAnalyzer().initPrompts(
                new ShellOracleQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f));
        this.assertNotEmpty(new ShellSqlServerQueryTokenAnalyzer().initPrompts(
                new ShellSqlServerQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f));
        this.assertNotEmpty(new ShellSqliteQueryTokenAnalyzer().initPrompts(
                new ShellSqliteQueryTokenAnalyzer().currentToken(sql, sql.length()), 0.5f));
    }

    /**
     * 断言Contains
     *
     * @param items 参数
     * @param content 参数
     */
    private void assertContains(List<? extends DBQueryPromptItem> items, String content) {
        assertTrue(items.stream().anyMatch(item -> content.equals(item.getContent())));
    }

    /**
     * 断言NotEmpty
     *
     * @param items 参数
     */
    private void assertNotEmpty(List<? extends DBQueryPromptItem> items) {
        assertFalse(items.isEmpty());
    }
}
