package cn.oyzh.easyshell.llm.prompt;

import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;
import java.util.Objects;

/**
 * 用户自定义提示词。
 *
 * @author oyzh
 * @since 2026-11-21
 */
@Table("t_llm_prompt")
public class LLMPrompt implements Serializable {

    @Column
    @PrimaryKey
    private String uid;

    @Column
    private String name;

    @Column
    private String content;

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
        this.name = LLMPromptUtil.normalizeName(name);
    }

    /**
     * 获取Content
     *
     * @return 获取到的Content
     */
    public String getContent() {
        return content;
    }

    /**
     * 设置Content
     *
     * @param content 参数
     */
    public void setContent(String content) {
        this.content = LLMPromptUtil.normalizeContent(content);
    }

    /**
     * 获取ContentPreview
     *
     * @return 获取到的ContentPreview
     */
    @JSONField(serialize = false, deserialize = false)
    public String getContentPreview() {
        return LLMPromptUtil.preview(this.content);
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof LLMPrompt that)) {
            return false;
        }
        return this.uid != null && Objects.equals(this.uid, that.uid);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.uid);
    }
}
