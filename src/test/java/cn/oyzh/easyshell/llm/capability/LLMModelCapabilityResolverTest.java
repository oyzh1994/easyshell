package cn.oyzh.easyshell.llm.capability;

import cn.oyzh.easyshell.llm.LLMApiType;
import cn.oyzh.easyshell.llm.model.LLMModelContextWindowUtil;
import cn.oyzh.easyshell.llm.model.LLMModelOutputTokenUtil;
import cn.oyzh.easyshell.llm.provider.LLMProvider;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMModelCapabilityResolverTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public class LLMModelCapabilityResolverTest {

    /**
     * 执行builtInDefaultsUse256K上下文处理
     */
    @Test
    public void builtInDefaultsUse256KContext() {
        LLMModelCapability capability = LLMModelCapabilityResolver.builtIn(
                provider(LLMApiType.OPENAI), "custom-model");

        assertEquals(LLMModelContextWindowUtil.DEFAULT_TOKENS,
                capability.getContextWindowTokens());
        assertEquals(LLMModelOutputTokenUtil.DEFAULT_TOKENS,
                capability.getMaxOutputTokens());
        assertTrue(capability.isTools());
        assertTrue(capability.isImage());
        assertTrue(capability.isThinking());
    }

    /**
     * 执行builtInCapabilitiesCoverKnownProviderFamilies处理
     */
    @Test
    public void builtInCapabilitiesCoverKnownProviderFamilies() {
        LLMModelCapability openAi = LLMModelCapabilityResolver.builtIn(
                provider(LLMApiType.OPENAI), "o3-mini");
        assertTrue(openAi.isImage());
        assertTrue(openAi.isThinking());

        LLMModelCapability gemini = LLMModelCapabilityResolver.builtIn(
                provider(LLMApiType.GEMINI), "gemini-2.5-pro");
        assertTrue(gemini.isImage());
        assertTrue(gemini.isPdf());
        assertTrue(gemini.isAudio());
        assertTrue(gemini.isVideo());
        assertTrue(gemini.isThinking());
    }

    /**
     * 执行embeddingModelsDoNotExposeToolCalling处理
     */
    @Test
    public void embeddingModelsDoNotExposeToolCalling() {
        LLMModelCapability capability = LLMModelCapabilityResolver.builtIn(
                provider(LLMApiType.OPENAI), "text-embedding-3-small");
        assertFalse(capability.isTools());
        assertFalse(capability.isThinking());
    }

    /**
     * 获取provider
     *
     * @param type 类型
     * @return 处理结果
     */
    private static LLMProvider provider(LLMApiType type) {
        LLMProvider provider = new LLMProvider();
        provider.setUid("provider-1");
        provider.setApiType(type.ordinal());
        return provider;
    }
}
