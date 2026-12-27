package cn.oyzh.easyshell.dameng;

import cn.oyzh.easyshell.dameng.object.DamengTable;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryPromptItem;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryToken;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryTokenAnalyzer;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryUtil;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * ShellDamengQueryCompletionTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-24
 */
public class ShellDamengQueryCompletionTest {

    /**
     * 测试连接标识
     */
    private static final String CONNECT_ID = "dameng-query-completion-test";

    /**
     * 测试作用域
     */
    private static final String SCOPE = "TEST_SCHEMA";

    /**
     * 解析器，绑定测试连接与作用域
     */
    private final ShellDamengQueryTokenAnalyzer analyzer = new ShellDamengQueryTokenAnalyzer() {{
        this.context(CONNECT_ID, SCOPE);
    }};

    /**
     * 执行parsesUppercaseIdentifierKeywords处理
     */
    @Test
    public void parsesUppercaseIdentifierAndKeywords() {
        ShellDamengQueryToken token = this.analyzer.currentToken("SEL", 3);

        assertNotNull(token);
        assertEquals("SEL", token.getContent());
        assertTrue(token.isPossibilityKeyword());

        List<ShellDamengQueryPromptItem> prompts = this.analyzer.initPrompts(token, 0.5f);
        assertFalse(prompts.isEmpty());
        assertEquals("SELECT", prompts.getFirst().getContent());
    }

    /**
     * 执行suggestsAfterWhitespaceWithoutTypedIdentifier处理
     */
    @Test
    public void suggestsAfterWhitespaceWithoutTypedIdentifier() {
        ShellDamengQueryToken token = this.analyzer.currentToken("SELECT * FROM ", 14);

        assertNotNull(token);
        assertEquals("", token.getContent());
        assertEquals("FROM", token.getContext());
        assertTrue(token.isPossibilityTable());

        List<ShellDamengQueryPromptItem> prompts = this.analyzer.initPrompts(token, 0.5f);
        assertFalse(prompts.isEmpty());
    }

    /**
     * 执行parsesQualifierBeforeDot处理
     */
    @Test
    public void parsesQualifierBeforeDot() {
        ShellDamengQueryToken token = this.analyzer.currentToken("SELECT * FROM DMHR.", 19);

        assertNotNull(token);
        assertEquals("", token.getContent());
        assertEquals("DMHR", token.getQualifier());
        assertTrue(token.isPossibilityTable());
    }

    /**
     * 执行parses列上下文处理
     */
    @Test
    public void parsesColumnContext() {
        ShellDamengQueryToken token = this.analyzer.currentToken("SELECT * FROM EMP WHERE ", 24);

        assertNotNull(token);
        assertEquals("WHERE", token.getContext());
    }

    /**
     * 执行parsesQuotedQualifier处理
     */
    @Test
    public void parsesQuotedQualifier() {
        ShellDamengQueryToken token = this.analyzer.currentToken("SELECT * FROM \"DMHR\".", 21);

        assertNotNull(token);
        assertEquals("DMHR", token.getQualifier());
    }

    /**
     * 执行excludesShorterUnrelatedCandidates处理
     */
    @Test
    public void excludesShorterAndUnrelatedCandidates() {
        List<DamengTable> added = new ArrayList<>();
        try {
            added.add(this.table("C"));
            added.add(this.table("a2"));
            added.add(this.table("CD_TABLE"));
            ShellDamengQueryUtil.index(CONNECT_ID).use(SCOPE).tables().addAll(added);

            ShellDamengQueryToken token = this.analyzer.currentToken("SELECT * FROM cd", 16);
            List<ShellDamengQueryPromptItem> prompts = this.analyzer.initPrompts(token, 0.5f);
            List<String> contents = prompts.stream().map(ShellDamengQueryPromptItem::getContent).toList();

            assertTrue(contents.contains("CD_TABLE"));
            assertFalse(contents.contains("C"));
            assertFalse(contents.contains("a2"));
        } finally {
            ShellDamengQueryUtil.index(CONNECT_ID).use(SCOPE).tables().removeAll(added);
        }
    }

    /**
     * 执行acceptsPartialSequentialMatches处理
     */
    @Test
    public void acceptsPartialSequentialMatches() {
        List<DamengTable> added = new ArrayList<>();
        try {
            added.add(this.table("CUSTOMER_ID"));
            added.add(this.table("a2"));
            ShellDamengQueryUtil.index(CONNECT_ID).use(SCOPE).tables().addAll(added);

            ShellDamengQueryToken token = this.analyzer.currentToken("SELECT * FROM cusid", 19);
            List<ShellDamengQueryPromptItem> prompts = this.analyzer.initPrompts(token, 0.5f);
            List<String> contents = prompts.stream().map(ShellDamengQueryPromptItem::getContent).toList();

            assertTrue(contents.contains("CUSTOMER_ID"));
            assertFalse(contents.contains("a2"));
        } finally {
            ShellDamengQueryUtil.index(CONNECT_ID).use(SCOPE).tables().removeAll(added);
        }
    }

    /**
     * 获取表
     *
     * @param name 名称
     * @return 处理结果
     */
    private DamengTable table(String name) {
        DamengTable table = new DamengTable();
        table.setSchema("TEST");
        table.setName(name);
        return table;
    }
}
