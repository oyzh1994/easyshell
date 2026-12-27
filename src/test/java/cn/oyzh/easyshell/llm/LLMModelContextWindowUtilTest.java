package cn.oyzh.easyshell.llm;

import cn.oyzh.easyshell.llm.model.LLMModelContextWindowUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * LLMModelContextWindowUtilTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class LLMModelContextWindowUtilTest {

    /**
     * 执行defaultsTo256KSupportsExpectedOptions处理
     */
    @Test
    public void defaultsTo256KAndSupportsExpectedOptions() {
        assertEquals(256 * 1024, LLMModelContextWindowUtil.DEFAULT_TOKENS);
        assertEquals(256 * 1024, LLMModelContextWindowUtil.normalize(0));
        assertEquals(256 * 1024, LLMModelContextWindowUtil.normalize(100));
        assertEquals(64 * 1024, LLMModelContextWindowUtil.normalize(64 * 1024));
        assertTrue(LLMModelContextWindowUtil.OPTIONS.containsAll(
                java.util.List.of(
                        32 * 1024,
                        64 * 1024,
                        128 * 1024,
                        256 * 1024,
                        384 * 1024,
                        512 * 1024,
                        1024 * 1024)));
        assertEquals("1M", LLMModelContextWindowUtil.label(1024 * 1024));
        assertEquals("256K", LLMModelContextWindowUtil.formatTokens(256 * 1024));
        assertEquals("12.5K", LLMModelContextWindowUtil.formatTokens(12_800));
    }
}
