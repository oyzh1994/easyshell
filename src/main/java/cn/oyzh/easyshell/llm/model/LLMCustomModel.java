package cn.oyzh.easyshell.llm.model;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.LLMModelContextWindowUtil;
import cn.oyzh.easyshell.llm.LLMModelOutputTokenUtil;
import cn.oyzh.easyshell.llm.capability.LLMModelCapability;
import cn.oyzh.i18n.I18nResourceBundle;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;

/**
 * 用户自定义 LLM 模型。
 *
 * @author oyzh
 * @since 2026-11-24
 */
@Table("t_llm_custom_model")
public class LLMCustomModel implements Serializable {

    @Column
    @PrimaryKey
    private String uid;

    /**
     * 显示名称
     */
    @Column
    private String name;

    /**
     * 请求时使用的模型 id
     */
    @Column
    private String modelId;

    /**
     * 上下文窗口
     */
    @Column
    private int contextWindowTokens = LLMModelContextWindowUtil.DEFAULT_TOKENS;

    /**
     * 单次响应最大输出Token数
     */
    @Column
    private int maxOutputTokens = LLMModelOutputTokenUtil.DEFAULT_TOKENS;

    @Column
    private boolean tools = true;

    @Column
    private boolean image = true;

    @Column
    private boolean pdf;

    @Column
    private boolean audio;

    @Column
    private boolean video;

    @Column
    private boolean thinking = true;

    /**
     * 是否启用
     */
    @Column
    private boolean enabled = true;

    /**
     * 获取Uid
     *
     * @return 获取到的Uid
     */
    public String getUid() {
        return uid;
    }

    /**
     * 设置Uid
     *
     * @param uid 参数
     */
    public void setUid(String uid) {
        this.uid = uid;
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
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取模型标识
     *
     * @return 获取到的模型标识
     */
    public String getModelId() {
        return modelId;
    }

    /**
     * 设置模型标识
     *
     * @param modelId 模型标识
     */
    public void setModelId(String modelId) {
        this.modelId = modelId;
    }

    /**
     * 获取上下文窗口Tokens
     *
     * @return 获取到的上下文窗口Tokens
     */
    public int getContextWindowTokens() {
        return LLMModelContextWindowUtil.normalize(this.contextWindowTokens);
    }

    /**
     * 设置上下文窗口Tokens
     *
     * @param contextWindowTokens 上下文窗口Tokens
     */
    public void setContextWindowTokens(int contextWindowTokens) {
        this.contextWindowTokens = LLMModelContextWindowUtil.normalize(contextWindowTokens);
    }

    /**
     * 获取上下文窗口文本
     *
     * @return 获取到的上下文窗口文本
     */
    public String getContextWindowText() {
        return LLMModelContextWindowUtil.label(this.getContextWindowTokens());
    }

    /**
     * 获取单次响应最大输出Token数
     *
     * @return 获取到的最大输出Token数
     */
    public int getMaxOutputTokens() {
        return LLMModelOutputTokenUtil.normalize(this.maxOutputTokens);
    }

    /**
     * 设置单次响应最大输出Token数
     *
     * @param maxOutputTokens 最大输出Token数
     */
    public void setMaxOutputTokens(int maxOutputTokens) {
        this.maxOutputTokens = LLMModelOutputTokenUtil.normalize(maxOutputTokens);
    }

    /**
     * 获取最大输出Token文本
     *
     * @return 获取到的最大输出Token文本
     */
    public String getMaxOutputTokensText() {
        return LLMModelOutputTokenUtil.label(this.getMaxOutputTokens());
    }

    /**
     * 判断是否为Tools
     *
     * @return 是否满足条件
     */
    public boolean isTools() {
        return tools;
    }

    /**
     * 设置Tools
     *
     * @param tools 参数
     */
    public void setTools(boolean tools) {
        this.tools = tools;
    }

    /**
     * 判断是否为图片
     *
     * @return 是否满足条件
     */
    public boolean isImage() {
        return image;
    }

    /**
     * 设置图片
     *
     * @param image 图片
     */
    public void setImage(boolean image) {
        this.image = image;
    }

    /**
     * 判断是否为Pdf
     *
     * @return 是否满足条件
     */
    public boolean isPdf() {
        return pdf;
    }

    /**
     * 设置Pdf
     *
     * @param pdf 参数
     */
    public void setPdf(boolean pdf) {
        this.pdf = pdf;
    }

    /**
     * 判断是否为Audio
     *
     * @return 是否满足条件
     */
    public boolean isAudio() {
        return audio;
    }

    /**
     * 设置Audio
     *
     * @param audio 参数
     */
    public void setAudio(boolean audio) {
        this.audio = audio;
    }

    /**
     * 判断是否为Video
     *
     * @return 是否满足条件
     */
    public boolean isVideo() {
        return video;
    }

    /**
     * 设置Video
     *
     * @param video 参数
     */
    public void setVideo(boolean video) {
        this.video = video;
    }

    /**
     * 判断是否为Thinking
     *
     * @return 是否满足条件
     */
    public boolean isThinking() {
        return thinking;
    }

    /**
     * 设置Thinking
     *
     * @param thinking 参数
     */
    public void setThinking(boolean thinking) {
        this.thinking = thinking;
    }

    /**
     * 判断是否为Enabled
     *
     * @return 是否满足条件
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置Enabled
     *
     * @param enabled 参数
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 模型下拉列表显示名称
     *
     * @return 显示名称
     */
    public String getDisplayName() {
        if (StringUtil.isNotBlank(this.name)) {
            return this.name.trim();
        }
        return this.modelId == null ? "" : this.modelId.trim();
    }

    /**
     * 能力摘要文本
     *
     * @return 能力摘要
     */
    public String getCapabilitiesText() {
        StringBuilder result = new StringBuilder();
        this.appendCapability(result, this.tools, "shell.llm.modelCapability.tools");
        this.appendCapability(result, this.image, "shell.llm.modelCapability.image");
        this.appendCapability(result, this.pdf, "shell.llm.modelCapability.pdf");
        this.appendCapability(result, this.audio, "shell.llm.modelCapability.audio");
        this.appendCapability(result, this.video, "shell.llm.modelCapability.video");
        this.appendCapability(result, this.thinking, "shell.llm.modelCapability.thinking");
        return result.toString();
    }

    /**
     * 追加Capability
     *
     * @param result 结果
     * @param enabled 参数
     * @param key 键
     */
    private void appendCapability(StringBuilder result, boolean enabled, String key) {
        if (!enabled) {
            return;
        }
        if (!result.isEmpty()) {
            result.append(", ");
        }
        result.append(I18nResourceBundle.i18nString(key));
    }

    /**
     * 转换为能力配置
     *
     * @return 能力配置
     */
    public LLMModelCapability toCapability() {
        LLMModelCapability capability = new LLMModelCapability();
        capability.setModel(this.modelId);
        capability.setContextWindowTokens(this.getContextWindowTokens());
        capability.setMaxOutputTokens(this.getMaxOutputTokens());
        capability.setTools(this.tools);
        capability.setImage(this.image);
        capability.setPdf(this.pdf);
        capability.setAudio(this.audio);
        capability.setVideo(this.video);
        capability.setThinking(this.thinking);
        return capability;
    }

    /**
     * 复制当前模型，编辑时避免取消操作污染原对象。
     *
     * @return 副本
     */
    public LLMCustomModel copy() {
        LLMCustomModel result = new LLMCustomModel();
        result.setUid(this.uid);
        result.setName(this.name);
        result.setModelId(this.modelId);
        result.setContextWindowTokens(this.contextWindowTokens);
        result.setMaxOutputTokens(this.maxOutputTokens);
        result.setTools(this.tools);
        result.setImage(this.image);
        result.setPdf(this.pdf);
        result.setAudio(this.audio);
        result.setVideo(this.video);
        result.setThinking(this.thinking);
        result.setEnabled(this.enabled);
        return result;
    }

    @Override
    public String toString() {
        return this.getDisplayName();
    }
}
