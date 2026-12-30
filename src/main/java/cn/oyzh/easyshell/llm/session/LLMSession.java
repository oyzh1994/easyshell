package cn.oyzh.easyshell.llm.session;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.easyshell.llm.token.LLMTokenUsageStats;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;
import java.time.Instant;

/**
 * LLM会话
 *
 * @author oyzh
 * @since 2026-10-31
 */
@Table("t_llm_session")
public class LLMSession implements Serializable {

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String uid;

    /**
     * 会话标题
     */
    @Column
    private String title;

    /**
     * 消息列表
     *
     * @see LLMSessionMessage
     */
    @Column
    private String messages;

    /**
     * Rolling context compaction state (JSON).
     *
     * @see cn.oyzh.easyshell.llm.context.LLMCompactionState
     */
    @Column
    private String compactionState;

    private transient int messageCount = -1;

    /**
     * 会话绑定的Tab id
     *
     * @see LLMSessionTab#getId()
     */
    @Column
    private String sessionTabId;

    /**
     * 会话关联的连接id
     */
    @Column
    private String connectId;

    /**
     * 会话关联的连接名称（仅用于展示）
     */
    private transient String connectName;

    /**
     * 创建时间
     */
    @Column
    private long createTime = System.currentTimeMillis();

    /**
     * 更新时间
     */
    @Column
    private long updateTime = System.currentTimeMillis();

    /**
     * Token usage from the most recent model request.
     */
    @Column
    private long lastInputTokens = LLMTokenUsageStats.UNKNOWN;

    @Column
    private long lastOutputTokens = LLMTokenUsageStats.UNKNOWN;

    @Column
    private long lastTotalTokens = LLMTokenUsageStats.UNKNOWN;

    /**
     * Cumulative token usage for this session.
     */
    @Column
    private long sessionInputTokens = LLMTokenUsageStats.UNKNOWN;

    @Column
    private long sessionOutputTokens = LLMTokenUsageStats.UNKNOWN;

    @Column
    private long sessionTotalTokens = LLMTokenUsageStats.UNKNOWN;

    /**
     * Whether every completed request supplied complete provider usage.
     */
    @Column
    private boolean cumulativeUsageComplete = true;

    /**
     * Duration of the most recent request.
     */
    @Column
    private long lastDurationMillis = LLMTokenUsageStats.UNKNOWN;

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
     * 获取Title
     *
     * @return 获取到的Title
     */
    public String getTitle() {
        return title;
    }

    /**
     * 设置Title
     *
     * @param title 参数
     */
    public void setTitle(String title) {
        this.title = title;
    }

    /**
     * 获取Messages
     *
     * @return 获取到的Messages
     */
    public String getMessages() {
        return messages;
    }

    /**
     * 设置Messages
     *
     * @param messages 参数
     */
    public void setMessages(String messages) {
        this.messages = messages;
        this.messageCount = -1;
    }

    /**
     * 获取上下文压缩状态
     *
     * @return 状态 JSON
     */
    public String getCompactionState() {
        return this.compactionState;
    }

    /**
     * 设置上下文压缩状态
     *
     * @param compactionState 状态 JSON
     */
    public void setCompactionState(String compactionState) {
        this.compactionState = compactionState;
    }

    /**
     * 获取会话Tab标识
     *
     * @return 获取到的会话Tab标识
     */
    public String getSessionTabId() {
        return sessionTabId;
    }

    /**
     * 设置会话Tab标识
     *
     * @param sessionTabId 会话Tab标识
     */
    public void setSessionTabId(String sessionTabId) {
        this.sessionTabId = sessionTabId;
    }

    /**
     * 获取关联的连接id
     *
     * @return 连接id
     */
    public String getConnectId() {
        return connectId;
    }

    /**
     * 设置关联的连接id
     *
     * @param connectId 连接id
     */
    public void setConnectId(String connectId) {
        this.connectId = connectId;
    }

    /**
     * 获取关联的连接名称
     *
     * @return 连接名称
     */
    @JSONField(serialize = false, deserialize = false)
    public String getConnectName() {
        return connectName;
    }

    /**
     * 设置关联的连接名称
     *
     * @param connectName 连接名称
     */
    @JSONField(serialize = false, deserialize = false)
    public void setConnectName(String connectName) {
        this.connectName = connectName;
    }

    /**
     * 获取创建时间
     *
     * @return 获取到的创建时间
     */
    public long getCreateTime() {
        return createTime;
    }

    /**
     * 设置创建时间
     *
     * @param createTime 创建时间
     */
    public void setCreateTime(long createTime) {
        this.createTime = createTime;
    }

    /**
     * 获取更新时间
     *
     * @return 获取到的更新时间
     */
    public long getUpdateTime() {
        return updateTime;
    }

    /**
     * 设置更新时间
     *
     * @param updateTime 更新时间
     */
    public void setUpdateTime(long updateTime) {
        this.updateTime = updateTime;
    }

    /**
     * Returns persisted token usage statistics.
     *
     * @return statistics
     */
    @JSONField(serialize = false, deserialize = false)
    public LLMTokenUsageStats getTokenUsageStats() {
        // Columns added by schema migration default to zero on existing rows.
        if (this.lastInputTokens == 0
                && this.lastOutputTokens == 0
                && this.lastTotalTokens == 0
                && this.sessionInputTokens == 0
                && this.sessionOutputTokens == 0
                && this.sessionTotalTokens == 0
                && this.lastDurationMillis == 0) {
            return LLMTokenUsageStats.EMPTY;
        }
        return new LLMTokenUsageStats(
                this.lastInputTokens,
                this.lastOutputTokens,
                this.lastTotalTokens,
                this.sessionInputTokens,
                this.sessionOutputTokens,
                this.sessionTotalTokens,
                this.cumulativeUsageComplete,
                this.lastDurationMillis);
    }

    /**
     * Replaces persisted token usage statistics.
     *
     * @param stats statistics
     */
    @JSONField(serialize = false, deserialize = false)
    public void setTokenUsageStats(LLMTokenUsageStats stats) {
        LLMTokenUsageStats value = stats == null ? LLMTokenUsageStats.EMPTY : stats;
        this.lastInputTokens = value.lastInputTokens();
        this.lastOutputTokens = value.lastOutputTokens();
        this.lastTotalTokens = value.lastTotalTokens();
        this.sessionInputTokens = value.sessionInputTokens();
        this.sessionOutputTokens = value.sessionOutputTokens();
        this.sessionTotalTokens = value.sessionTotalTokens();
        this.cumulativeUsageComplete = value.cumulativeUsageComplete();
        this.lastDurationMillis = value.lastDurationMillis();
    }

    /**
     * 是否为未绑定Tab的临时会话
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isTemporary() {
        return this.sessionTabId == null;
    }

    /**
     * 获取更新时间文本
     *
     * @return 更新时间文本
     */
    @JSONField(serialize = false, deserialize = false)
    public String getUpdateTimeText() {
        return DateHelper.formatDateTimeSimple(Instant.ofEpochMilli(this.updateTime));
    }

    /**
     * 刷新更新时间
     */
    public void touch() {
        this.updateTime = System.currentTimeMillis();
    }

    /**
     * 获取消息数量
     *
     * @return 获取到的消息数量
     */
    @JSONField(serialize = false, deserialize = false)
    public int getMessageCount() {
        if (this.messageCount < 0) {
            this.messageCount = LLMSessionUtil.fromJson(this.messages).size();
        }
        return this.messageCount;
    }
}
