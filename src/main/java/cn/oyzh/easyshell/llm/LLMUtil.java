package cn.oyzh.easyshell.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.i18n.I18nManager;
import cn.oyzh.easyshell.llm.provider.LLMProvider;
import cn.oyzh.easyshell.store.ShellSettingStore;
import dev.langchain4j.model.anthropic.AnthropicChatModel;
import dev.langchain4j.model.anthropic.AnthropicStreamingChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.googleai.GeminiThinkingConfig;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiStreamingChatModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.ollama.OllamaStreamingChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import dev.langchain4j.http.client.HttpClientBuilder;
import dev.langchain4j.http.client.HttpClientBuilderLoader;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * LLMUtil 类。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public final class LLMUtil {

    /**
     * Default maximum number of output tokens per model response.
     */
    public static final int DEFAULT_MAX_OUTPUT_TOKENS =
            LLMParameterUtil.DEFAULT_MAX_OUTPUT_TOKENS;

    /**
     * 大模型聊天连接超时时间。
     */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(15);

    /**
     * 大模型文本资源缓存
     */
    private static final Map<String, String> LLM_TEXT_CACHE = new ConcurrentHashMap<>();

    /**
     * 构造LLMUtil实例
     */
    private LLMUtil() {
    }

    /**
     * 创建Chat模型
     *
     * @param provider 参数
     * @param thinkingLevel thinking级别
     * @return 处理结果
     */
    public static ChatModel createChatModel(LLMProvider provider, LLMThinkingLevel thinkingLevel) {
        return createChatModel(provider, null, thinkingLevel, DEFAULT_MAX_OUTPUT_TOKENS);
    }

    /**
     * 创建Chat模型
     *
     * @param provider 参数
     * @param modelName 模型名称
     * @param thinkingLevel thinking级别
     * @param maxOutputTokens 最大值输出Tokens
     * @return 处理结果
     */
    public static ChatModel createChatModel(LLMProvider provider,
                                            String modelName,
                                            LLMThinkingLevel thinkingLevel,
                                            int maxOutputTokens) {
        return createChatModel(provider, modelName, thinkingLevel, maxOutputTokens,
                configuredRequestTimeout());
    }

    /**
     * 创建Chat模型
     *
     * @param provider 参数
     * @param modelName 模型名称
     * @param thinkingLevel thinking级别
     * @param maxOutputTokens 最大值输出Tokens
     * @param requestTimeout 请求超时时间
     * @return 处理结果
     */
    public static ChatModel createChatModel(LLMProvider provider,
                                            String modelName,
                                            LLMThinkingLevel thinkingLevel,
                                            int maxOutputTokens,
                                            Duration requestTimeout) {
        return createChatModel(provider, modelName, thinkingLevel,
                maxOutputTokens, requestTimeout, null);
    }

    /**
     * 创建Chat模型，可指定提示词缓存键。
     *
     * @param provider 参数
     * @param modelName 模型名称
     * @param thinkingLevel thinking级别
     * @param maxOutputTokens 最大值输出Tokens
     * @param requestTimeout 请求超时时间
     * @param cacheKey 提示词缓存键，可为 null
     * @return 处理结果
     */
    public static ChatModel createChatModel(LLMProvider provider,
                                            String modelName,
                                            LLMThinkingLevel thinkingLevel,
                                            int maxOutputTokens,
                                            Duration requestTimeout,
                                            String cacheKey) {
        validateProvider(provider);
        String model = resolveModel(provider, modelName);
        LLMThinkingLevel level = normalizeLevel(thinkingLevel);
        int maxTokens = normalizeMaxOutputTokens(maxOutputTokens);
        return switch (LLMApiType.fromOrdinal(provider.getApiType())) {
            case OPENAI -> {
                OpenAiChatModel.OpenAiChatModelBuilder builder =
                        new OpenAiChatModel.OpenAiChatModelBuilder()
                                .apiKey(provider.getSk())
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .maxTokens(maxTokens);
                applyOpenAiThinking(builder, level);
                applyOpenAiCache(builder, cacheKey);
                yield new OpenAiChatModel(builder);
            }
            case ANTHROPIC -> {
                AnthropicChatModel.AnthropicChatModelBuilder builder =
                        new AnthropicChatModel.AnthropicChatModelBuilder()
                                .apiKey(provider.getSk())
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .maxTokens(maxTokens);
                applyAnthropicThinking(builder, level, maxTokens);
                applyAnthropicCache(builder);
                yield new AnthropicChatModel(builder);
            }
            case GEMINI -> {
                GoogleAiGeminiChatModel.GoogleAiGeminiChatModelBuilder builder =
                        GoogleAiGeminiChatModel.builder()
                                .apiKey(provider.getSk())
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .maxOutputTokens(maxTokens);
                applyGeminiThinking(builder, level);
                yield new GoogleAiGeminiChatModel(builder);
            }
            case OLLAMA -> {
                OllamaChatModel.OllamaChatModelBuilder builder =
                        new OllamaChatModel.OllamaChatModelBuilder()
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .numPredict(maxTokens);
                if (level != LLMThinkingLevel.OFF) {
                    builder.returnThinking(true);
                }
                yield new OllamaChatModel(builder);
            }
        };
    }

    /**
     * 创建StreamingChat模型
     *
     * @param provider 参数
     * @param thinkingLevel thinking级别
     * @return 处理结果
     */
    public static StreamingChatModel createStreamingChatModel(LLMProvider provider,
                                                              LLMThinkingLevel thinkingLevel) {
        return createStreamingChatModel(provider, null, thinkingLevel, DEFAULT_MAX_OUTPUT_TOKENS);
    }

    /**
     * 创建StreamingChat模型
     *
     * @param provider 参数
     * @param modelName 模型名称
     * @param thinkingLevel thinking级别
     * @param maxOutputTokens 最大值输出Tokens
     * @return 处理结果
     */
    public static StreamingChatModel createStreamingChatModel(LLMProvider provider,
                                                              String modelName,
                                                              LLMThinkingLevel thinkingLevel,
                                                              int maxOutputTokens) {
        return createStreamingChatModel(provider, modelName, thinkingLevel,
                maxOutputTokens, configuredRequestTimeout());
    }

    /**
     * 创建StreamingChat模型
     *
     * @param provider 参数
     * @param modelName 模型名称
     * @param thinkingLevel thinking级别
     * @param maxOutputTokens 最大值输出Tokens
     * @param requestTimeout 请求超时时间
     * @return 处理结果
     */
    public static StreamingChatModel createStreamingChatModel(LLMProvider provider,
                                                              String modelName,
                                                              LLMThinkingLevel thinkingLevel,
                                                              int maxOutputTokens,
                                                              Duration requestTimeout) {
        return createStreamingChatModel(provider, modelName, thinkingLevel,
                maxOutputTokens, requestTimeout, null);
    }

    /**
     * 创建StreamingChat模型，可指定提示词缓存键。
     *
     * @param provider 参数
     * @param modelName 模型名称
     * @param thinkingLevel thinking级别
     * @param maxOutputTokens 最大值输出Tokens
     * @param requestTimeout 请求超时时间
     * @param cacheKey 提示词缓存键，可为 null
     * @return 处理结果
     */
    public static StreamingChatModel createStreamingChatModel(LLMProvider provider,
                                                              String modelName,
                                                              LLMThinkingLevel thinkingLevel,
                                                              int maxOutputTokens,
                                                              Duration requestTimeout,
                                                              String cacheKey) {
        validateProvider(provider);
        String model = resolveModel(provider, modelName);
        LLMThinkingLevel level = normalizeLevel(thinkingLevel);
        int maxTokens = normalizeMaxOutputTokens(maxOutputTokens);
        return switch (LLMApiType.fromOrdinal(provider.getApiType())) {
            case OPENAI -> {
                OpenAiStreamingChatModel.OpenAiStreamingChatModelBuilder builder =
                        new OpenAiStreamingChatModel.OpenAiStreamingChatModelBuilder()
                                .apiKey(provider.getSk())
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .maxTokens(maxTokens);
                applyOpenAiThinking(builder, level);
                applyOpenAiCache(builder, cacheKey);
                yield new OpenAiStreamingChatModel(builder);
            }
            case ANTHROPIC -> {
                AnthropicStreamingChatModel.AnthropicStreamingChatModelBuilder builder =
                        new AnthropicStreamingChatModel.AnthropicStreamingChatModelBuilder()
                                .apiKey(provider.getSk())
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .maxTokens(maxTokens);
                applyAnthropicThinking(builder, level, maxTokens);
                applyAnthropicCache(builder);
                yield new AnthropicStreamingChatModel(builder);
            }
            case GEMINI -> {
                GoogleAiGeminiStreamingChatModel.GoogleAiGeminiStreamingChatModelBuilder builder =
                        GoogleAiGeminiStreamingChatModel.builder()
                                .apiKey(provider.getSk())
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .maxOutputTokens(maxTokens);
                applyGeminiThinking(builder, level);
                yield new GoogleAiGeminiStreamingChatModel(builder);
            }
            case OLLAMA -> {
                OllamaStreamingChatModel.OllamaStreamingChatModelBuilder builder =
                        new OllamaStreamingChatModel.OllamaStreamingChatModelBuilder()
                                .modelName(model)
                                .baseUrl(provider.getBaseUrl())
                                .httpClientBuilder(createHttpClientBuilder(requestTimeout))
                                .numPredict(maxTokens);
                if (level != LLMThinkingLevel.OFF) {
                    builder.returnThinking(true);
                }
                yield new OllamaStreamingChatModel(builder);
            }
        };
    }

    /**
     *
     * @param provider 参数
     * @param thinkingLevel thinking级别
     * @deprecated use {@link #createStreamingChatModel(LLMProvider, LLMThinkingLevel)}.
     */
    @Deprecated
    public static StreamingChatModel crateStreamingChatModel(LLMProvider provider,
                                                              LLMThinkingLevel thinkingLevel) {
        return createStreamingChatModel(provider, thinkingLevel);
    }

    /**
     * 解析模型
     *
     * @param provider 参数
     * @param modelName 模型名称
     * @return 结果字符串
     */
    public static String resolveModel(LLMProvider provider, String modelName) {
        validateProvider(provider);
        String model = StringUtil.isBlank(modelName)
                ? provider.getDefaultModel()
                : modelName.trim();
        if (StringUtil.isBlank(model)) {
            throw new IllegalArgumentException("LLM model name is required.");
        }
        return model;
    }

    /**
     * Selects a model without retaining a stale selection after switching providers.
     *
     * @param available       models offered by the current provider
     * @param current         current UI selection
     * @param preferred       persisted model selection
     * @param providerDefault provider default model
     * @return selected model, or {@code null} when the provider has no models
     */
    public static String selectModel(List<String> available,
                                     String current,
                                     String preferred,
                                     String providerDefault) {
        if (CollectionUtil.isEmpty(available)) {
            return null;
        }
        if (current != null && available.contains(current)) {
            return current;
        }
        if (preferred != null && available.contains(preferred)) {
            return preferred;
        }
        if (providerDefault != null && available.contains(providerDefault)) {
            return providerDefault;
        }
        return available.getFirst();
    }

    /**
     * 规范化最大值输出Tokens
     *
     * @param value 值
     * @return 处理结果
     */
    public static int normalizeMaxOutputTokens(int value) {
        return LLMParameterUtil.normalizeMaxOutputTokens(value);
    }

    /**
     * 规范化级别
     *
     * @param level 级别
     * @return 处理结果
     */
    public static LLMThinkingLevel normalizeLevel(LLMThinkingLevel level) {
        return level == null ? LLMThinkingLevel.MEDIUM : level;
    }

    /**
     * Joins system prompt sections while removing exact duplicate paragraphs.
     * Tool groups append shared language and execution rules independently, so
     * combining their prompts would otherwise repeat those large sections.
     *
     * @param messages system prompt sections
     * @return joined prompt
     */
    public static String joinSystemMessages(String... messages) {
        if (messages == null || ArrayUtil.isEmpty(messages)) {
            return "";
        }
        Set<String> paragraphs = new LinkedHashSet<>();
        for (String message : messages) {
            if (StringUtil.isBlank(message)) {
                continue;
            }
            for (String paragraph : message.strip().split("\\R\\s*\\R")) {
                String normalized = paragraph.strip();
                if (!normalized.isEmpty()) {
                    paragraphs.add(normalized);
                }
            }
        }
        return String.join("\n\n", List.copyOf(paragraphs));
    }

    /**
     * Whether provider prompt caching is enabled. Set the system property
     * {@code easyshell.llm.promptCache=false} to disable it for strict proxies.
     */
    private static boolean promptCacheEnabled() {
        return !"false".equalsIgnoreCase(
                System.getProperty("easyshell.llm.promptCache", "true"));
    }

    /**
     * 应用OpenAi提示词缓存
     *
     * @param builder 构建器
     * @param cacheKey 缓存键
     */
    private static void applyOpenAiCache(OpenAiChatModel.OpenAiChatModelBuilder builder,
                                         String cacheKey) {
        if (promptCacheEnabled() && cacheKey != null && !cacheKey.isBlank()) {
            builder.promptCacheKey(cacheKey);
        }
    }

    /**
     * 应用OpenAi提示词缓存
     *
     * @param builder 构建器
     * @param cacheKey 缓存键
     */
    private static void applyOpenAiCache(OpenAiStreamingChatModel.OpenAiStreamingChatModelBuilder builder,
                                         String cacheKey) {
        if (promptCacheEnabled() && cacheKey != null && !cacheKey.isBlank()) {
            builder.promptCacheKey(cacheKey);
        }
    }

    /**
     * 应用Anthropic提示词缓存：缓存 system 消息与工具定义，保持稳定前缀。
     *
     * @param builder 构建器
     */
    private static void applyAnthropicCache(AnthropicChatModel.AnthropicChatModelBuilder builder) {
        if (promptCacheEnabled()) {
            builder.cacheSystemMessages(true).cacheTools(true);
        }
    }

    /**
     * 应用Anthropic提示词缓存：缓存 system 消息与工具定义，保持稳定前缀。
     *
     * @param builder 构建器
     */
    private static void applyAnthropicCache(AnthropicStreamingChatModel.AnthropicStreamingChatModelBuilder builder) {
        if (promptCacheEnabled()) {
            builder.cacheSystemMessages(true).cacheTools(true);
        }
    }

    /**
     * 应用OpenAiThinking
     *
     * @param builder 构建器
     * @param level 级别
     */
    private static void applyOpenAiThinking(OpenAiChatModel.OpenAiChatModelBuilder builder,
                                            LLMThinkingLevel level) {
        if (level != LLMThinkingLevel.OFF) {
            builder.returnThinking(true)
                    .reasoningEffort(openAiReasoningEffort(level));
        }
    }

    /**
     * 应用OpenAiThinking
     *
     * @param builder 构建器
     * @param level 级别
     */
    private static void applyOpenAiThinking(OpenAiStreamingChatModel.OpenAiStreamingChatModelBuilder builder,
                                            LLMThinkingLevel level) {
        if (level != LLMThinkingLevel.OFF) {
            builder.returnThinking(true)
                    .reasoningEffort(openAiReasoningEffort(level));
        }
    }

    /**
     * 应用AnthropicThinking
     *
     * @param builder 构建器
     * @param level 级别
     * @param maxOutputTokens 最大值输出Tokens
     */
    private static void applyAnthropicThinking(AnthropicChatModel.AnthropicChatModelBuilder builder,
                                               LLMThinkingLevel level,
                                               int maxOutputTokens) {
        if (level != LLMThinkingLevel.OFF) {
            int thinkingBudget = anthropicThinkingBudget(level, maxOutputTokens);
            if (thinkingBudget <= 0) {
                return;
            }
            builder.returnThinking(true)
                    .thinkingType("enabled")
                    .thinkingBudgetTokens(thinkingBudget)
                    .thinkingDisplay("summarized");
        }
    }

    /**
     * 应用AnthropicThinking
     *
     * @param builder 构建器
     * @param level 级别
     * @param maxOutputTokens 最大值输出Tokens
     */
    private static void applyAnthropicThinking(AnthropicStreamingChatModel.AnthropicStreamingChatModelBuilder builder,
                                               LLMThinkingLevel level,
                                               int maxOutputTokens) {
        if (level != LLMThinkingLevel.OFF) {
            int thinkingBudget = anthropicThinkingBudget(level, maxOutputTokens);
            if (thinkingBudget <= 0) {
                return;
            }
            builder.returnThinking(true)
                    .thinkingType("enabled")
                    .thinkingBudgetTokens(thinkingBudget)
                    .thinkingDisplay("summarized");
        }
    }

    /**
     * 应用GeminiThinking
     *
     * @param builder 构建器
     * @param level 级别
     */
    private static void applyGeminiThinking(GoogleAiGeminiChatModel.GoogleAiGeminiChatModelBuilder builder,
                                            LLMThinkingLevel level) {
        if (level != LLMThinkingLevel.OFF) {
            GeminiThinkingConfig thinkingConfig = GeminiThinkingConfig.builder()
                    .includeThoughts(true)
                    .thinkingLevel(geminiThinkingLevel(level))
                    .build();
            builder.returnThinking(true)
                    .thinkingConfig(thinkingConfig);
        }
    }

    /**
     * 应用GeminiThinking
     *
     * @param builder 构建器
     * @param level 级别
     */
    private static void applyGeminiThinking(
            GoogleAiGeminiStreamingChatModel.GoogleAiGeminiStreamingChatModelBuilder builder,
            LLMThinkingLevel level) {
        if (level != LLMThinkingLevel.OFF) {
            GeminiThinkingConfig thinkingConfig = GeminiThinkingConfig.builder()
                    .includeThoughts(true)
                    .thinkingLevel(geminiThinkingLevel(level))
                    .build();
            builder.returnThinking(true)
                    .thinkingConfig(thinkingConfig);
        }
    }

    /**
     * 打开AiReasoningEffort
     *
     * @param level 级别
     * @return 结果字符串
     */
    static String openAiReasoningEffort(LLMThinkingLevel level) {
        return switch (normalizeLevel(level)) {
            case OFF -> "low";
            case LOW -> "low";
            case MEDIUM -> "medium";
            case HIGH, XHIGH, MAX -> "high";
        };
    }

    /**
     * 获取anthropicThinkingBudget
     *
     * @param level 级别
     * @return 处理结果
     */
    static int anthropicThinkingBudget(LLMThinkingLevel level) {
        return anthropicThinkingBudget(level, DEFAULT_MAX_OUTPUT_TOKENS);
    }

    /**
     * 获取anthropicThinkingBudget
     *
     * @param level 级别
     * @param maxOutputTokens 最大值输出Tokens
     * @return 处理结果
     */
    static int anthropicThinkingBudget(LLMThinkingLevel level, int maxOutputTokens) {
        int normalizedMaxTokens = normalizeMaxOutputTokens(maxOutputTokens);
        if (normalizedMaxTokens <= 1024) {
            return 0;
        }
        int requestedBudget = switch (normalizeLevel(level)) {
            case OFF, LOW -> 1024;
            case MEDIUM -> 2048;
            case HIGH -> 4096;
            case XHIGH -> 6144;
            case MAX -> 7168;
        };
        return Math.min(requestedBudget, normalizedMaxTokens - 1);
    }

    /**
     * 获取geminiThinking级别
     *
     * @param level 级别
     * @return 处理结果
     */
    static GeminiThinkingConfig.GeminiThinkingLevel geminiThinkingLevel(LLMThinkingLevel level) {
        return switch (normalizeLevel(level)) {
            case OFF, LOW -> GeminiThinkingConfig.GeminiThinkingLevel.LOW;
            case MEDIUM -> GeminiThinkingConfig.GeminiThinkingLevel.MEDIUM;
            case HIGH, XHIGH, MAX -> GeminiThinkingConfig.GeminiThinkingLevel.HIGH;
        };
    }

    /**
     * 校验Provider
     *
     * @param provider 参数
     */
    private static void validateProvider(LLMProvider provider) {
        if (provider == null) {
            throw new IllegalArgumentException("LLM provider is required.");
        }
    }

    /**
     * 创建Http客户端构建器
     *
     * @param requestTimeout 请求超时时间
     * @return 处理结果
     */
    private static HttpClientBuilder createHttpClientBuilder(Duration requestTimeout) {
        HttpClientBuilder builder = HttpClientBuilderLoader.loadHttpClientBuilder()
                .connectTimeout(DEFAULT_CONNECT_TIMEOUT);
        return requestTimeout == null ? builder : builder.readTimeout(requestTimeout);
    }

    /**
     * 获取configured请求超时时间
     *
     * @return 处理结果
     */
    private static Duration configuredRequestTimeout() {
        return LLMRequestTimeout.fromMinutes(
                ShellSettingStore.SETTING.getLlmTimeoutMinutes()).getDuration();
    }

    /**
     * 获取执行模式系统提示词
     *
     * @param executionMode 执行模式
     * @return 系统提示词
     */
    public static String executionSystemMessage(LLMExecutionMode executionMode) {
        LLMExecutionMode mode = executionMode == null ? LLMExecutionMode.APPROVE : executionMode;
        String file = switch (mode) {
            case SUGGEST -> "execution_mode_suggest.txt";
            case APPROVE -> "execution_mode_approve.txt";
            case UNRESTRICTED -> "execution_mode_unrestricted.txt";
        };
        return readLlmText(file);
    }

    /**
     * 获取语言规则提示词
     *
     * @return 语言规则提示词
     */
    public static String languageSystemMessage() {
        String template = readLlmText("language_rule.txt");
        if (StringUtil.isBlank(template)) {
            return "";
        }
        return template.replace("{language}", configuredReplyLanguage());
    }

    /**
     * 当前项目区域对应的回复语言描述，供语言规则提示词替换占位符使用。
     *
     * @return 语言描述
     */
    public static String configuredReplyLanguage() {
        return replyLanguage(I18nManager.currentLocale());
    }

    /**
     * 将区域映射为大模型可理解的语言描述（英文名称 + 本地名称）。
     *
     * @param locale 区域，可为null
     * @return 语言描述
     */
    static String replyLanguage(Locale locale) {
        Locale safe = locale == null ? Locale.ENGLISH : locale;
        String language = safe.getLanguage().toLowerCase(Locale.ROOT);
        if ("zh".equals(language)) {
            String script = safe.getScript();
            String country = safe.getCountry().toUpperCase(Locale.ROOT);
            boolean traditional = "Hant".equalsIgnoreCase(script)
                    || "TW".equals(country) || "HK".equals(country) || "MO".equals(country);
            return traditional
                    ? "Traditional Chinese (繁體中文)"
                    : "Simplified Chinese (简体中文)";
        }
        return switch (language) {
            case "ja" -> "Japanese (日本語)";
            case "de" -> "German (Deutsch)";
            case "ko" -> "Korean (한국어)";
            case "fr" -> "French (Français)";
            case "it" -> "Italian (Italiano)";
            case "es" -> "Spanish (Español)";
            case "ru" -> "Russian (Русский)";
            case "pt" -> "Portuguese (Português)";
            default -> "English";
        };
    }

    /**
     * 读取大模型文本资源
     *
     * @param fileName 文件名
     * @return 文本内容
     */
    public static String readLlmText(String fileName) {
        if (StringUtil.isBlank(fileName)) {
            return "";
        }
        return LLM_TEXT_CACHE.computeIfAbsent(fileName, LLMUtil::loadLlmText);
    }

    /**
     * 加载Llm文本
     *
     * @param fileName 文件名称
     * @return 结果字符串
     */
    private static String loadLlmText(String fileName) {
        String path = "llm/" + fileName;
        try (InputStream stream = ResourceUtil.getResourceAsStream(path)) {
            if (stream == null) {
                JulLog.warn("llm text not found: {}", path);
                return "";
            }
            return FileUtil.readString(stream, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            JulLog.error("read llm text error: " + path, ex);
            return "";
        }
    }
}
