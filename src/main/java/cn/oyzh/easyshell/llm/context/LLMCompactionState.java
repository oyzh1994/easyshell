package cn.oyzh.easyshell.llm.context;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Per-session compaction state.
 *
 * <p>The state records which original messages are already represented by the
 * rolling summary. Original messages are never modified or removed from chat
 * history; the state is only used to build a compact model-facing view.</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class LLMCompactionState {

    private String summary = "";

    private final LinkedHashSet<String> coveredMessageIds = new LinkedHashSet<>();

    private long summaryTokens;

    private long updatedAt;

    private int version = 1;

    /**
     * 构造LLMCompactionState实例
     */
    public LLMCompactionState() {
    }

    /**
     * 是否为空状态
     *
     * @return 结果
     */
    public boolean isEmpty() {
        return this.summary.isEmpty() && this.coveredMessageIds.isEmpty();
    }

    /**
     * 获取摘要
     *
     * @return 结果
     */
    public String getSummary() {
        return this.summary;
    }

    /**
     * 设置摘要
     *
     * @param summary 摘要
     */
    public void setSummary(String summary) {
        this.summary = summary == null ? "" : summary;
    }

    /**
     * 获取已覆盖消息标识
     *
     * @return 结果
     */
    public Set<String> getCoveredMessageIds() {
        return this.coveredMessageIds;
    }

    /**
     * 设置已覆盖消息标识
     *
     * @param ids 标识
     */
    public void setCoveredMessageIds(Collection<String> ids) {
        this.coveredMessageIds.clear();
        if (ids != null) {
            for (String id : ids) {
                if (id != null && !id.isEmpty()) {
                    this.coveredMessageIds.add(id);
                }
            }
        }
    }

    /**
     * 是否覆盖指定消息
     *
     * @param messageId 消息标识
     * @return 结果
     */
    public boolean covers(String messageId) {
        return messageId != null && this.coveredMessageIds.contains(messageId);
    }

    /**
     * 获取摘要令牌数
     *
     * @return 结果
     */
    public long getSummaryTokens() {
        return this.summaryTokens;
    }

    /**
     * 设置摘要令牌数
     *
     * @param summaryTokens 令牌数
     */
    public void setSummaryTokens(long summaryTokens) {
        this.summaryTokens = Math.max(0, summaryTokens);
    }

    /**
     * 获取更新时间
     *
     * @return 结果
     */
    public long getUpdatedAt() {
        return this.updatedAt;
    }

    /**
     * 设置更新时间
     *
     * @param updatedAt 更新时间
     */
    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    /**
     * 获取版本
     *
     * @return 结果
     */
    public int getVersion() {
        return this.version;
    }

    /**
     * 设置版本
     *
     * @param version 版本
     */
    public void setVersion(int version) {
        this.version = version;
    }

    /**
     * 合并新覆盖消息
     *
     * @param ids 标识
     */
    public void addCoveredMessageIds(Collection<String> ids) {
        if (ids == null) {
            return;
        }
        for (String id : ids) {
            if (id != null && !id.isEmpty()) {
                this.coveredMessageIds.add(id);
            }
        }
    }

    /**
     * 序列化
     *
     * @return JSON
     */
    public String toJson() {
        if (this.isEmpty()) {
            return "";
        }
        JSONObject result = new JSONObject();
        result.put("version", this.version);
        result.put("summary", this.summary);
        result.put("summaryTokens", this.summaryTokens);
        result.put("updatedAt", this.updatedAt);
        JSONArray ids = new JSONArray();
        ids.addAll(this.coveredMessageIds);
        result.put("covered", ids);
        return result.toJSONString();
    }

    /**
     * 反序列化
     *
     * @param json JSON
     * @return 状态
     */
    public static LLMCompactionState fromJson(String json) {
        LLMCompactionState result = new LLMCompactionState();
        if (json == null || json.isBlank()) {
            return result;
        }
        try {
            JSONObject value = JSONObject.parseObject(json);
            if (value == null) {
                return result;
            }
            result.version = value.getIntValue("version", 1);
            result.summary = Objects.toString(value.getString("summary"), "");
            result.summaryTokens = value.getLongValue("summaryTokens");
            result.updatedAt = value.getLongValue("updatedAt");
            JSONArray ids = value.getJSONArray("covered");
            if (ids != null) {
                List<String> parsed = new ArrayList<>();
                for (Object item : ids) {
                    if (item != null) {
                        parsed.add(item.toString());
                    }
                }
                result.setCoveredMessageIds(parsed);
            }
        } catch (Exception ex) {
            // A broken state must never break a session; rebuild it from history.
            return new LLMCompactionState();
        }
        return result;
    }

    /**
     * 复制
     *
     * @return 状态
     */
    public LLMCompactionState copy() {
        LLMCompactionState result = new LLMCompactionState();
        result.version = this.version;
        result.summary = this.summary;
        result.summaryTokens = this.summaryTokens;
        result.updatedAt = this.updatedAt;
        result.setCoveredMessageIds(this.coveredMessageIds);
        return result;
    }
}
