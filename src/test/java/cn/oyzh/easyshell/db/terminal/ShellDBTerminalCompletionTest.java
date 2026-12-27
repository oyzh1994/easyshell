package cn.oyzh.easyshell.db.terminal;

import cn.oyzh.easyshell.db.terminal.ShellDBTerminalCompletion.Candidate;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.query.DBSqlQueryToken;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * 数据库终端 Tab 补全逻辑测试。
 *
 * @since 2026-12-09
 *
 * @author oyzh
 */
public class ShellDBTerminalCompletionTest {

    /**
     * 关键字按前缀补全，比同类关键字更长的候选不抢优先
     */
    @Test
    public void completesKeywordByPrefix() {
        String best = ShellDBTerminalCompletion.best("SEL", null, List.of(
                new Candidate("SET", DBSqlQueryPromptCategory.KEYWORD),
                new Candidate("SELECT", DBSqlQueryPromptCategory.KEYWORD),
                new Candidate("demo2", DBSqlQueryPromptCategory.DATABASE)));
        assertEquals("SELECT", best);
    }

    /**
     * 库/视图/表按前缀匹配，相同前缀时取更接近输入的名字
     */
    @Test
    public void completesClosestObjectName() {
        String best = ShellDBTerminalCompletion.best("t_l", null, List.of(
                new Candidate("t_log_old", DBSqlQueryPromptCategory.TABLE),
                new Candidate("v_user", DBSqlQueryPromptCategory.VIEW),
                new Candidate("t_log", DBSqlQueryPromptCategory.TABLE)));
        assertEquals("t_log", best);
    }

    /**
     * 终端补全要求候选以输入开头：se 不能补成仅含 s/e 字符的 test2_clone_79f9b
     */
    @Test
    public void rejectsNonPrefixCandidates() {
        String best = ShellDBTerminalCompletion.best("se", null, List.of(
                new Candidate("test2_clone_79f9b", DBSqlQueryPromptCategory.DATABASE),
                new Candidate("SELECT", DBSqlQueryPromptCategory.KEYWORD)));
        assertEquals("SELECT", best);
        assertNull(ShellDBTerminalCompletion.best("se", null, List.of(
                new Candidate("test2_clone_79f9b", DBSqlQueryPromptCategory.TABLE))));
        assertNull(ShellDBTerminalCompletion.best("tlog", null, List.of(
                new Candidate("t_log", DBSqlQueryPromptCategory.TABLE))));
    }

    /**
     * FROM 之后表候选的上下文加权应压过关键字
     */
    @Test
    public void tableWinsInFromContext() {
        String best = ShellDBTerminalCompletion.best("t", "FROM", List.of(
                new Candidate("TRUE", DBSqlQueryPromptCategory.KEYWORD),
                new Candidate("t_log", DBSqlQueryPromptCategory.TABLE)));
        assertEquals("t_log", best);
    }

    /**
     * 短输入时优先补对象名，不补单个字母的关键字
     */
    @Test
    public void shortInputPrefersObjectOverKeyword() {
        String best = ShellDBTerminalCompletion.best("t", null, List.of(
                new Candidate("TRUE", DBSqlQueryPromptCategory.KEYWORD),
                new Candidate("t_log", DBSqlQueryPromptCategory.TABLE)));
        assertEquals("t_log", best);
    }

    /**
     * 没有足够相关的候选时不改写输入
     */
    @Test
    public void noMatchReturnsNull() {
        assertNull(ShellDBTerminalCompletion.best("zzzz", null, List.of(
                new Candidate("t_log", DBSqlQueryPromptCategory.TABLE),
                new Candidate("SELECT", DBSqlQueryPromptCategory.KEYWORD))));
    }

    /**
     * 光标处的词元边界与查询页一致
     */
    @Test
    public void tokenAtCaretKeepsSqlPrefix() {
        String input = "SELECT * FROM t_log";
        DBSqlQueryToken token = ShellDBTerminalCompletion.token(input, input.length());
        assertEquals("t_log", token.getContent());
        assertEquals("FROM", token.getContext());
        assertEquals(input.length(), ShellDBTerminalCompletion.tokenEnd(input, token.getStartIndex()));
    }

    /**
     * 替换词元时保留 SQL 前缀与后缀，光标位于词元中间时整词替换
     */
    @Test
    public void replaceTokenKeepsSurroundingText() {
        String input = "SELECT * FROM t_log WHERE id = 1";
        int start = "SELECT * FROM ".length();
        int end = ShellDBTerminalCompletion.tokenEnd(input, start);
        assertEquals("SELECT * FROM t_logs WHERE id = 1",
                ShellDBTerminalCompletion.replace(input, start, end, "t_logs"));
    }
}
