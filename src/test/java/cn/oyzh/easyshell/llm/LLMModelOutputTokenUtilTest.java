package cn.oyzh.easyshell.llm;

import cn.oyzh.easyshell.llm.model.LLMModelOutputTokenUtil;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * LLMModelOutputTokenUtilTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMModelOutputTokenUtilTest {

    /**
     * 执行defaultsTo8KAndSupportsExpectedOptions处理
     */
    @Test
    public void defaultsTo8KAndSupportsExpectedOptions() {
        assertEquals(8 * 1024, LLMModelOutputTokenUtil.DEFAULT_TOKENS);
        assertEquals(8 * 1024, LLMModelOutputTokenUtil.normalize(0));
        assertEquals(8 * 1024, LLMModelOutputTokenUtil.normalize(100));
        assertEquals(2 * 1024, LLMModelOutputTokenUtil.normalize(2 * 1024));
        assertTrue(LLMModelOutputTokenUtil.OPTIONS.containsAll(List.of(
                2 * 1024,
                4 * 1024,
                8 * 1024,
                16 * 1024,
                32 * 1024,
                64 * 1024,
                128 * 1024)));
        assertEquals("2K", LLMModelOutputTokenUtil.label(2 * 1024));
        assertEquals("8K", LLMModelOutputTokenUtil.label(8 * 1024));
        assertEquals("128K", LLMModelOutputTokenUtil.label(128 * 1024));
    }
}
