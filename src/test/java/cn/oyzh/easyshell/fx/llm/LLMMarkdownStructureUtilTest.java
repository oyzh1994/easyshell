package cn.oyzh.easyshell.fx.llm;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * {@link LLMMarkdownStructureUtil} 纯逻辑测试，无 JavaFX 依赖。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMMarkdownStructureUtilTest {

    @Test
    public void blankTextIsComplete() {
        assertTrue(LLMMarkdownStructureUtil.isComplete(null));
        assertTrue(LLMMarkdownStructureUtil.isComplete(""));
        assertTrue(LLMMarkdownStructureUtil.isComplete("   "));
    }

    @Test
    public void plainTextIsComplete() {
        assertTrue(LLMMarkdownStructureUtil.isComplete("普通文本 A"));
        assertTrue(LLMMarkdownStructureUtil.isComplete("line one\nline two"));
    }

    @Test
    public void closedFenceIsComplete() {
        assertTrue(LLMMarkdownStructureUtil.isComplete("```java\nint a = 1;\n```"));
        assertTrue(LLMMarkdownStructureUtil.isComplete("~~~\nx\n~~~"));
    }

    @Test
    public void unclosedFenceIsIncomplete() {
        assertFalse(LLMMarkdownStructureUtil.isComplete("```java\nint a = 1;"));
        assertFalse(LLMMarkdownStructureUtil.isComplete("~~~\nx"));
    }

    @Test
    public void unclosedFenceWithIndentIsIncomplete() {
        assertFalse(LLMMarkdownStructureUtil.isComplete("   ```java\nint a = 1;"));
    }

    @Test
    public void closedBoldIsComplete() {
        assertTrue(LLMMarkdownStructureUtil.isComplete("**标题**"));
        assertTrue(LLMMarkdownStructureUtil.isComplete("**甲** 与 **乙**"));
    }

    @Test
    public void unclosedBoldIsIncomplete() {
        assertFalse(LLMMarkdownStructureUtil.isComplete("**标题"));
        assertFalse(LLMMarkdownStructureUtil.isComplete("**甲** 与 **乙"));
    }

    @Test
    public void boldInsideFenceIsCountedToo() {
        // 保守策略：围栏内的 ** 也计入，无法精确解析时以不抖动为先，
        // 由调用方的连续延后上限兜底，保证最终仍渲染。
        assertFalse(LLMMarkdownStructureUtil.isComplete("```\n**in code\n```"));
    }
}
