package cn.oyzh.easyshell.llm.session;

import cn.oyzh.easyshell.llm.LLMMessageType;

import java.util.List;

/**
 * LLM会话消息持久化对象
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMSessionMessage {

    private String messageId;

    private LLMMessageType type;

    private long time;

    private String message;

    /**
     * 用户消息展示原文，保留附件 token 在正文中的位置。
     */
    private String displayMessage;

    private String thinking;

    private Boolean thinkingCollapsed;

    private String agentTrace;

    /**
     * 旧版单附件路径，保留以兼容历史会话。
     */
    private String filePath;

    /**
     * 新版多附件路径，按添加顺序保存。
     */
    private List<String> filePaths;

    private String model;

    private String sessionTabId;

    /**
     * 系统提示是否持久化展示。用于区分瞬时提示与压缩完成事件。
     */
    private Boolean systemPersistent;

    /**
     * 获取消息标识
     *
     * @return 获取到的消息标识
     */
    public String getMessageId() {
        return messageId;
    }

    /**
     * 设置消息标识
     *
     * @param messageId 消息标识
     */
    public void setMessageId(String messageId) {
        this.messageId = messageId;
    }

    /**
     * 获取类型
     *
     * @return 获取到的类型
     */
    public LLMMessageType getType() {
        return type;
    }

    /**
     * 设置类型
     *
     * @param type 类型
     */
    public void setType(LLMMessageType type) {
        this.type = type;
    }

    /**
     * 获取时间
     *
     * @return 获取到的时间
     */
    public long getTime() {
        return time;
    }

    /**
     * 设置时间
     *
     * @param time 时间
     */
    public void setTime(long time) {
        this.time = time;
    }

    /**
     * 获取消息
     *
     * @return 获取到的消息
     */
    public String getMessage() {
        return message;
    }

    /**
     * 设置消息
     *
     * @param message 消息
     */
    public void setMessage(String message) {
        this.message = message;
    }

    /**
     * 获取展示原文
     *
     * @return 展示原文
     */
    public String getDisplayMessage() {
        return displayMessage;
    }

    /**
     * 设置展示原文
     *
     * @param displayMessage 展示原文
     */
    public void setDisplayMessage(String displayMessage) {
        this.displayMessage = displayMessage;
    }

    /**
     * 获取Thinking
     *
     * @return 获取到的Thinking
     */
    public String getThinking() {
        return thinking;
    }

    /**
     * 设置Thinking
     *
     * @param thinking 参数
     */
    public void setThinking(String thinking) {
        this.thinking = thinking;
    }

    /**
     * 获取ThinkingCollapsed
     *
     * @return 是否满足条件
     */
    public Boolean getThinkingCollapsed() {
        return thinkingCollapsed;
    }

    /**
     * 设置ThinkingCollapsed
     *
     * @param thinkingCollapsed thinkingCollapsed
     */
    public void setThinkingCollapsed(Boolean thinkingCollapsed) {
        this.thinkingCollapsed = thinkingCollapsed;
    }

    /**
     * 获取Agent跟踪信息
     *
     * @return 获取到的Agent跟踪信息
     */
    public String getAgentTrace() {
        return agentTrace;
    }

    /**
     * 设置Agent跟踪信息
     *
     * @param agentTrace agent跟踪信息
     */
    public void setAgentTrace(String agentTrace) {
        this.agentTrace = agentTrace;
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
     * 获取附件路径列表
     *
     * @return 附件路径列表
     */
    public List<String> getFilePaths() {
        return filePaths;
    }

    /**
     * 设置附件路径列表
     *
     * @param filePaths 附件路径列表
     */
    public void setFilePaths(List<String> filePaths) {
        this.filePaths = filePaths;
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
     * 获取系统提示是否持久化。
     *
     * @return 结果
     */
    public Boolean getSystemPersistent() {
        return systemPersistent;
    }

    /**
     * 设置系统提示是否持久化。
     *
     * @param systemPersistent 结果
     */
    public void setSystemPersistent(Boolean systemPersistent) {
        this.systemPersistent = systemPersistent;
    }
}
