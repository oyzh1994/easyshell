package cn.oyzh.easyshell.llm;

import cn.oyzh.i18n.I18nManager;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.Locale;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMLanguageRuleTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMLanguageRuleTest {

    private Locale originalLocale;

    /**
     * 还原测试前的区域设置。
     */
    @Before
    public void setUp() {
        this.originalLocale = I18nManager.currentLocale();
    }

    /**
     * 还原测试前的区域设置。
     */
    @After
    public void tearDown() {
        I18nManager.apply(this.originalLocale);
    }

    /**
     * 验证区域到回复语言的映射。
     */
    @Test
    public void mapsLocaleToReplyLanguage() {
        assertEquals("English", LLMUtil.replyLanguage(null));
        assertEquals("English", LLMUtil.replyLanguage(Locale.ENGLISH));
        assertEquals("Simplified Chinese (简体中文)", LLMUtil.replyLanguage(Locale.PRC));
        assertEquals("Traditional Chinese (繁體中文)", LLMUtil.replyLanguage(Locale.TAIWAN));
        assertEquals("Japanese (日本語)", LLMUtil.replyLanguage(Locale.JAPAN));
        assertEquals("German (Deutsch)", LLMUtil.replyLanguage(Locale.GERMAN));
        assertEquals("Korean (한국어)", LLMUtil.replyLanguage(Locale.KOREA));
        assertEquals("French (Français)", LLMUtil.replyLanguage(Locale.FRANCE));
        assertEquals("Italian (Italiano)", LLMUtil.replyLanguage(Locale.ITALY));
        assertEquals("Traditional Chinese (繁體中文)",
                LLMUtil.replyLanguage(Locale.forLanguageTag("zh-Hant")));
    }

    /**
     * 验证英文区域下系统消息要求使用英文回复。
     */
    @Test
    public void englishLocaleRequiresEnglishReply() {
        I18nManager.apply(Locale.ENGLISH);
        String message = LLMUtil.languageSystemMessage();

        assertTrue(message.contains("## Reply language"));
        assertTrue(message.contains("English"));
        assertTrue(message.contains("default and authoritative reply language"));
        assertTrue(message.contains("explicitly asks"));
        assertFalse(message.contains("{language}"));
        assertFalse(message.contains("same language"));
    }

    /**
     * 验证简体中文区域下系统消息要求使用简体中文回复。
     */
    @Test
    public void chineseLocaleRequiresChineseReply() {
        I18nManager.apply(Locale.PRC);
        String message = LLMUtil.languageSystemMessage();

        assertTrue(message.contains("Simplified Chinese (简体中文)"));
        assertTrue(message.contains("default and authoritative reply language"));
        assertFalse(message.contains("{language}"));
    }

    /**
     * 验证当前配置语言来自项目区域设置。
     */
    @Test
    public void configuredLanguageFollowsProjectLocale() {
        I18nManager.apply(Locale.JAPAN);
        assertEquals("Japanese (日本語)", LLMUtil.configuredReplyLanguage());

        I18nManager.apply(Locale.FRANCE);
        assertEquals("French (Français)", LLMUtil.configuredReplyLanguage());
    }
}
