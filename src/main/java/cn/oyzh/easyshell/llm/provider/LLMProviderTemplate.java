package cn.oyzh.easyshell.llm.provider;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.LLMApiType;

import java.util.Objects;

/**
 * Built-in LLM provider connection template.
 *
 * @author oyzh
 * @since 2026-11-01
 */
public final class LLMProviderTemplate {

    private final String id;

    private final String name;

    private final String baseUrl;

    private final LLMApiType apiType;

    /**
     * 构造LLMProviderTemplate实例
     *
     * @param id 标识
     * @param name 名称
     * @param baseUrl baseURL
     * @param apiType api类型
     */
    public LLMProviderTemplate(String id, String name, String baseUrl, LLMApiType apiType) {
        if (StringUtil.isBlank(id)) {
            throw new IllegalArgumentException("Template id cannot be empty");
        }
        if (StringUtil.isBlank(name)) {
            throw new IllegalArgumentException("Template name cannot be empty");
        }
        if (StringUtil.isBlank(baseUrl)) {
            throw new IllegalArgumentException("Template base url cannot be empty");
        }
        this.id = id;
        this.name = name.trim();
        this.baseUrl = normalizeUrl(baseUrl);
        this.apiType = Objects.requireNonNull(apiType, "apiType");
    }

    /**
     * 获取标识
     *
     * @return 获取到的标识
     */
    public String getId() {
        return id;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 获取BaseURL
     *
     * @return 获取到的BaseURL
     */
    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * 获取Api类型
     *
     * @return 获取到的Api类型
     */
    public LLMApiType getApiType() {
        return apiType;
    }

    /**
     * 获取Api类型名称
     *
     * @return 获取到的Api类型名称
     */
    public String getApiTypeName() {
        return this.apiType.name();
    }

    /**
     * Display name includes the API type when it adds useful context.
     *
     * @return display name
     */
    public String getDisplayName() {
        if (this.name.equalsIgnoreCase(this.apiType.name())) {
            return this.name;
        }
        return this.name + " · " + this.apiType.name();
    }

    /**
     * 判断是否matches
     *
     * @param baseUrl baseURL
     * @param apiType api类型
     * @return 是否满足条件
     */
    public boolean matches(String baseUrl, LLMApiType apiType) {
        return apiType == this.apiType && baseUrl != null
                && normalizeUrl(baseUrl).equalsIgnoreCase(this.baseUrl);
    }

    /**
     * 规范化URL
     *
     * @param url URL
     * @return 结果字符串
     */
    private static String normalizeUrl(String url) {
        String result = url.trim();
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof LLMProviderTemplate that)) {
            return false;
        }
        return this.id.equals(that.id);
    }

    @Override
    public int hashCode() {
        return this.id.hashCode();
    }

    @Override
    public String toString() {
        return this.getDisplayName();
    }
}
