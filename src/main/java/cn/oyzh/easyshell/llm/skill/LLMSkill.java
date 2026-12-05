package cn.oyzh.easyshell.llm.skill;

import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;
import java.util.Objects;

/**
 * Agent Skill 配置。
 *
 * @author oyzh
 * @since 2026-11-21
 */
@Table("t_llm_skill")
public class LLMSkill implements Serializable {

    @Column
    @PrimaryKey
    private String uid;

    @Column
    private String name;

    /**
     * 托管 ZIP 文件的绝对路径。
     */
    @Column
    private String filePath;

    /**
     * 托管 ZIP 文件的 SHA-256。
     */
    @Column
    private String hash;

    /**
     * 上传或替换 ZIP 时记录的压缩文件大小。
     */
    @Column
    private Long fileSize;

    @Column
    private Boolean enabled = false;

    @Column
    private Boolean scriptEnabled = false;

    private transient LLMSkillValidationState validationState =
            LLMSkillValidationState.UNKNOWN;

    private transient String validationMessage;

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
        this.name = name == null ? "" : name.trim();
    }

    /**
     * 获取文件路径
     *
     * @return 获取到的文件路径
     */
    public String getFilePath() {
        return filePath;
    }

    /**
     * 设置文件路径
     *
     * @param filePath 文件路径
     */
    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    /**
     * 获取Hash
     *
     * @return 获取到的Hash
     */
    public String getHash() {
        return hash;
    }

    /**
     * 设置Hash
     *
     * @param hash 参数
     */
    public void setHash(String hash) {
        this.hash = hash;
    }

    /**
     * 获取文件大小
     *
     * @return 获取到的文件大小
     */
    public Long getFileSize() {
        return fileSize;
    }

    /**
     * 设置文件大小
     *
     * @param fileSize 文件大小
     */
    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    /**
     * 获取文件大小文本
     *
     * @return 获取到的文件大小文本
     */
    public String getFileSizeText() {
        return this.fileSize == null || this.fileSize < 0
                ? ""
                : NumberUtil.formatSize(this.fileSize, 2);
    }

    /**
     * 判断是否为Enabled
     *
     * @return 是否满足条件
     */
    public boolean isEnabled() {
        return BooleanUtil.isTrue(enabled);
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
     * 判断是否为ScriptEnabled
     *
     * @return 是否满足条件
     */
    public boolean isScriptEnabled() {
        return BooleanUtil.isTrue(this.scriptEnabled);
    }

    /**
     * 设置ScriptEnabled
     *
     * @param scriptEnabled scriptEnabled
     */
    public void setScriptEnabled(boolean scriptEnabled) {
        this.scriptEnabled = scriptEnabled;
    }

    /**
     * 获取Validation状态
     *
     * @return 获取到的Validation状态
     */
    public LLMSkillValidationState getValidationState() {
        return this.validationState == null
                ? LLMSkillValidationState.UNKNOWN
                : this.validationState;
    }

    /**
     * 设置Validation状态
     *
     * @param validationState validation状态
     * @param validationMessage validation消息
     */
    public void setValidationState(LLMSkillValidationState validationState,
                                   String validationMessage) {
        this.validationState = validationState == null
                ? LLMSkillValidationState.UNKNOWN
                : validationState;
        this.validationMessage = validationMessage;
    }

    /**
     * 获取Validation消息
     *
     * @return 获取到的Validation消息
     */
    public String getValidationMessage() {
        return validationMessage;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof LLMSkill that)) {
            return false;
        }
        return this.uid != null && Objects.equals(this.uid, that.uid);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(this.uid);
    }
}
