package cn.oyzh.easyshell.llm.capability;

import cn.oyzh.easyshell.llm.LLMFileContentType;
import cn.oyzh.easyshell.llm.model.LLMModelContextWindowUtil;
import cn.oyzh.easyshell.llm.model.LLMModelOutputTokenUtil;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;

/**
 * Capability metadata for one provider model.
 *
 * @author oyzh
 * @since 2026-11-21
 */
@Table("t_llm_model_capability")
public class LLMModelCapability implements Serializable {

    @Column
    @PrimaryKey
    private String uid;

    @Column
    private String providerUid;

    @Column
    private String model;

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
     * 获取ProviderUid
     *
     * @return 获取到的ProviderUid
     */
    public String getProviderUid() {
        return providerUid;
    }

    /**
     * 设置ProviderUid
     *
     * @param providerUid providerUid
     */
    public void setProviderUid(String providerUid) {
        this.providerUid = providerUid;
    }

    /**
     * 获取模型
     *
     * @return 获取到的模型
     */
    public String getModel() {
        return model;
    }

    /**
     * 设置模型
     *
     * @param model 模型
     */
    public void setModel(String model) {
        this.model = model;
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
     * Checks whether the model supports an attachment category.
     *
     * @param type attachment category
     * @return whether supported
     */
    public boolean supports(LLMFileContentType type) {
        return switch (type) {
            case TEXT -> true;
            case IMAGE -> this.image;
            case PDF -> this.pdf;
            case AUDIO -> this.audio;
            case VIDEO -> this.video;
        };
    }

    /**
     * Creates a detached mutable copy.
     *
     * @return copy
     */
    public LLMModelCapability copy() {
        LLMModelCapability result = new LLMModelCapability();
        result.setUid(this.uid);
        result.setProviderUid(this.providerUid);
        result.setModel(this.model);
        result.setContextWindowTokens(this.contextWindowTokens);
        result.setMaxOutputTokens(this.maxOutputTokens);
        result.setTools(this.tools);
        result.setImage(this.image);
        result.setPdf(this.pdf);
        result.setAudio(this.audio);
        result.setVideo(this.video);
        result.setThinking(this.thinking);
        return result;
    }
}
