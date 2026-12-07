package cn.oyzh.easyshell.llm;

import cn.oyzh.common.util.StringUtil;
import java.util.Locale;

import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;

import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

public class LLMMessage {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

    private final LLMMessageType type;

    private String messageId = UUIDUtil.uuidSimple();

    private final long time;

    private final StringProperty message = new SimpleStringProperty("");

    private final StringProperty thinking = new SimpleStringProperty("");

    private final BooleanProperty thinkingCollapsed = new SimpleBooleanProperty(false);

    private transient boolean thinkingFinished;

    private transient Map<String, Boolean> thinkingFoldStates = new HashMap<>();

    private final StringProperty agentTrace = new SimpleStringProperty("");

    private final ObjectProperty<File> file = new SimpleObjectProperty<>();

    private final StringProperty model = new SimpleStringProperty("");

    private final StringProperty sessionTabId = new SimpleStringProperty("");

    /**
     * 构造LLMMessage实例
     *
     * @param type 类型
     */
    public LLMMessage(LLMMessageType type) {
        this(type, System.currentTimeMillis());
    }

    /**
     * 构造LLMMessage实例
     *
     * @param type 类型
     * @param time 时间
     */
    public LLMMessage(LLMMessageType type, long time) {
        this.type = type;
        this.time = time;
    }

    /**
     * 获取用户
     *
     * @param message 消息
     * @return 处理结果
     */
    public static LLMMessage user(String message) {
        return user(message, null);
    }

    /**
     * 获取用户
     *
     * @param message 消息
     * @param file 文件
     * @return 处理结果
     */
    public static LLMMessage user(String message, File file) {
        LLMMessage result = new LLMMessage(LLMMessageType.USER);
        result.setMessage(message);
        result.setFile(file);
        return result;
    }

    /**
     * 获取llm
     *
     * @param message 消息
     * @return 处理结果
     */
    public static LLMMessage llm(String message) {
        LLMMessage result = new LLMMessage(LLMMessageType.LLM);
        result.setMessage(message);
        return result;
    }

    /**
     * 获取错误
     *
     * @param message 消息
     * @return 处理结果
     */
    public static LLMMessage error(String message) {
        LLMMessage result = new LLMMessage(LLMMessageType.ERROR);
        result.setMessage(message);
        return result;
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
     * 判断是否为用户
     *
     * @return 是否满足条件
     */
    public boolean isUser() {
        return this.type == LLMMessageType.USER;
    }

    /**
     * 判断是否为错误
     *
     * @return 是否满足条件
     */
    public boolean isError() {
        return this.type == LLMMessageType.ERROR;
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
     * 获取时间文本
     *
     * @return 获取到的时间文本
     */
    public String getTimeText() {
        return TIME_FORMATTER.format(Instant.ofEpochMilli(this.time).atZone(ZoneId.systemDefault()));
    }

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
     * 获取消息
     *
     * @return 获取到的消息
     */
    public String getMessage() {
        return message.get();
    }

    /**
     * 设置消息
     *
     * @param message 消息
     */
    public void setMessage(String message) {
        this.message.set(message == null ? "" : message);
    }

    /**
     * 覆盖消息内容，适用于将占位消息替换为真实回复
     *
     * @param message 消息内容
     */
    public void replaceMessage(String message) {
        FXUtil.runWait(() -> this.message.set(message == null ? "" : message));
    }

    /**
     * 获取消息属性
     *
     * @return 结果字符串
     */
    public StringProperty messageProperty() {
        return message;
    }

    /**
     * 获取Thinking
     *
     * @return 获取到的Thinking
     */
    public String getThinking() {
        return thinking.get();
    }

    /**
     * 设置Thinking
     *
     * @param thinking 参数
     */
    public void setThinking(String thinking) {
        this.thinking.set(thinking == null ? "" : thinking);
    }

    /**
     * 替换Thinking
     *
     * @param thinking 参数
     */
    public void replaceThinking(String thinking) {
        FXUtil.runWait(() -> this.thinking.set(thinking == null ? "" : thinking));
    }

    /**
     * 获取thinking属性
     *
     * @return 结果字符串
     */
    public StringProperty thinkingProperty() {
        return thinking;
    }

    /**
     * 思考链是否已折叠。
     *
     * @return 是否已折叠
     */
    public boolean isThinkingCollapsed() {
        return this.thinkingCollapsed.get();
    }

    /**
     * 设置ThinkingCollapsed
     *
     * @param collapsed 参数
     */
    public void setThinkingCollapsed(boolean collapsed) {
        this.thinkingCollapsed.set(collapsed);
    }

    /**
     * 获取thinkingCollapsed属性
     *
     * @return 处理结果
     */
    public BooleanProperty thinkingCollapsedProperty() {
        return this.thinkingCollapsed;
    }

    /**
     * 将首次结束的思考链标记为折叠，后续用户展开操作不会被覆盖。
     */
    public synchronized void finishThinking() {
        if (!this.thinkingFinished) {
            this.thinkingFinished = true;
            FXUtil.runLater(() -> this.thinkingCollapsed.set(true));
        }
    }

    /**
     * 获取思考链折叠状态。
     *
     * @return 折叠状态
     */
    public Map<String, Boolean> getThinkingFoldStates() {
        return Map.copyOf(this.thinkingFoldStates);
    }

    /**
     * 设置思考链折叠状态。
     *
     * @param states 折叠状态
     */
    public void setThinkingFoldStates(Map<String, Boolean> states) {
        this.thinkingFoldStates = states == null
                ? new HashMap<>()
                : new HashMap<>(states);
    }

    /**
     * 追加Thinking
     *
     * @param thinking 参数
     */
    public void appendThinking(String thinking) {
        if (StringUtil.isNotEmpty(thinking)) {
            FXUtil.runWait(() -> this.thinking.set(this.thinking.get() + thinking));
        }
    }

    /**
     * 获取Agent跟踪信息
     *
     * @return 获取到的Agent跟踪信息
     */
    public String getAgentTrace() {
        return this.agentTrace.get();
    }

    /**
     * 设置Agent跟踪信息
     *
     * @param trace 跟踪信息
     */
    public void setAgentTrace(String trace) {
        this.agentTrace.set(trace == null ? "" : trace);
    }

    /**
     * 替换Agent跟踪信息
     *
     * @param trace 跟踪信息
     */
    public void replaceAgentTrace(String trace) {
        FXUtil.runWait(() -> this.setAgentTrace(trace));
    }

    /**
     * 获取agent跟踪信息属性
     *
     * @return 结果字符串
     */
    public StringProperty agentTraceProperty() {
        return this.agentTrace;
    }

    /**
     * 追加消息
     *
     * @param message 消息
     */
    public void appendMessage(String message) {
        if (StringUtil.isNotEmpty(message)) {
            FXUtil.runWait(() -> this.message.set(this.message.get() + message));
        }
    }

    /**
     * 获取文件
     *
     * @return 获取到的文件
     */
    public File getFile() {
        return file.get();
    }

    /**
     * 设置文件
     *
     * @param file 文件
     */
    public void setFile(File file) {
        this.file.set(file);
    }

    /**
     * 获取文件属性
     *
     * @return 处理结果
     */
    public ObjectProperty<File> fileProperty() {
        return file;
    }

    /**
     * 获取模型
     *
     * @return 获取到的模型
     */
    public String getModel() {
        return model.get();
    }

    /**
     * 设置模型
     *
     * @param model 模型
     */
    public void setModel(String model) {
        this.model.set(model == null ? "" : model);
    }

    /**
     * 获取模型属性
     *
     * @return 结果字符串
     */
    public StringProperty modelProperty() {
        return model;
    }

    /**
     * 获取会话Tab标识
     *
     * @return 获取到的会话Tab标识
     */
    public String getSessionTabId() {
        return sessionTabId.get();
    }

    /**
     * 设置会话Tab标识
     *
     * @param sessionTabId 会话Tab标识
     */
    public void setSessionTabId(String sessionTabId) {
        this.sessionTabId.set(sessionTabId == null ? "" : sessionTabId);
    }

    /**
     * 获取会话Tab标识属性
     *
     * @return 结果字符串
     */
    public StringProperty sessionTabIdProperty() {
        return sessionTabId;
    }
}
