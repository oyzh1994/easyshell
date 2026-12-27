package cn.oyzh.easyshell.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.llm.tool.LLMAskUserRequest;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.io.File;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * LLMMessage 类。
 *
 * @author oyzh
 * @since 2026-10-30
 */
public class LLMMessage {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.ROOT);

    private final LLMMessageType type;

    private String messageId = UUIDUtil.uuidSimple();

    private final long time;

    private final StringProperty message = new SimpleStringProperty("");

    /**
     * 用户消息展示用原文：保留附件 token 在正文中的原始位置，模型侧仍使用剥离后的 message。
     */
    private final StringProperty displayMessage = new SimpleStringProperty("");

    private final StringProperty thinking = new SimpleStringProperty("");

    private final BooleanProperty thinkingCollapsed = new SimpleBooleanProperty(false);

    /**
     * 是否正在流式输出。仅运行时使用，不持久化；由 append 置为 true，
     * 请求结束时由控制器主动置回 false，用于切换轻量流式视图与富文本视图。
     */
    private final BooleanProperty streaming = new SimpleBooleanProperty(false);

    private transient boolean thinkingFinished;

    private transient Map<String, Boolean> thinkingFoldStates = Map.of();

    private final StringProperty agentTrace = new SimpleStringProperty("");

    /**
     * 兼容旧的单文件访问方式：始终镜像第一个附件。
     */
    private final ObjectProperty<File> file = new SimpleObjectProperty<>();

    /**
     * 消息附件列表。用户消息的文字和附件同属一条消息，附件按添加顺序展示与发送。
     */
    private final ObservableList<File> files = FXCollections.observableArrayList();

    private final StringProperty model = new SimpleStringProperty("");

    private final StringProperty sessionTabId = new SimpleStringProperty("");

    /**
     * 模型发起的“询问用户”请求。仅运行时使用，不持久化；历史中的询问消息以纯文本展示。
     */
    private transient LLMAskUserRequest askUserRequest;

    /** 上下文压缩提示的 i18n key（渲染时按当前语言翻译；见 shell.llm.context.compacting）。 */
    public static final String CONTEXT_COMPACTING = ShellI18nHelper.llmContextCompacting();

    /** 上下文压缩完成提示的 i18n key（见 shell.llm.context.compacted）。 */
    public static final String CONTEXT_COMPACTED = ShellI18nHelper.llmContextCompacted();

    /**
     * 系统提示是否应被持久化。压缩进行中是瞬时状态不落库；压缩完成是会话事件，重开仍可见。
     */
    private transient boolean systemPersistent;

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
        // 兼容仍通过 fileProperty 修改附件的旧调用方
        this.file.addListener((observable, oldValue, newValue) -> {
            if (!Objects.equals(newValue, this.firstFile())) {
                this.setFiles(newValue == null ? List.of() : List.of(newValue));
            }
        });
    }

    /**
     * 获取用户
     *
     * @param message 消息
     * @return 处理结果
     */
    public static LLMMessage user(String message) {
        return user(message, List.of());
    }

    /**
     * 获取用户
     *
     * @param message 消息
     * @param file 文件
     * @return 处理结果
     */
    public static LLMMessage user(String message, File file) {
        return user(message, file == null ? List.of() : List.of(file));
    }

    /**
     * 创建带多个附件的用户消息。
     *
     * @param message 消息文本
     * @param files 附件列表
     * @return 用户消息
     */
    public static LLMMessage user(String message, List<File> files) {
        return user(message, files, "");
    }

    /**
     * 创建带多个附件的用户消息，并保留正文与附件的原始混排顺序用于展示。
     *
     * @param message        剥离附件后的纯文本（发送给模型）
     * @param files          附件列表
     * @param displayMessage 含附件 token 的展示原文
     * @return 用户消息
     */
    public static LLMMessage user(String message, List<File> files, String displayMessage) {
        LLMMessage result = new LLMMessage(LLMMessageType.USER);
        result.setMessage(message);
        result.setFiles(files);
        result.setDisplayMessage(displayMessage);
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
     * 创建一条“询问用户”消息。
     *
     * @param request 询问请求
     * @return 消息
     */
    public static LLMMessage askUser(LLMAskUserRequest request) {
        LLMMessage result = new LLMMessage(LLMMessageType.ASK_USER);
        result.setAskUserRequest(request);
        result.setMessage(request == null ? "" : request.getQuestion());
        return result;
    }

    /**
     * 是否为询问用户消息。
     *
     * @return 是否满足条件
     */
    public boolean isAskUser() {
        return this.type == LLMMessageType.ASK_USER;
    }

    /**
     * 获取Ask用户Request。
     *
     * @return 处理结果。
     */
    public LLMAskUserRequest getAskUserRequest() {
        return askUserRequest;
    }

    /**
     * 设置Ask用户Request。
     *
     * @param askUserRequest ask用户Request。
     */
    public void setAskUserRequest(LLMAskUserRequest askUserRequest) {
        this.askUserRequest = askUserRequest;
    }

    /**
     * 把询问卡片转为可持久化的纯文本用户消息（题干 + 用户答案）。
     * 未应答或为空的询问不写入历史。
     *
     * @return 持久化消息；无需持久化时返回 null
     */
    public LLMMessage toPersistedAskUserMessage() {
        LLMAskUserRequest request = this.askUserRequest;
        if (request == null) {
            return null;
        }
        LLMAskUserRequest.Result result;
        try {
            result = request.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return null;
        }
        if (!result.answered()) {
            return null;
        }
        String answer = request.formatAnswer(result);
        String text = ShellI18nHelper.askUserQuestionLabel() + request.getQuestion() + "\n" + ShellI18nHelper.askUserAnswerLabel() + answer;
        LLMMessage persisted = new LLMMessage(LLMMessageType.USER, this.getTime());
        persisted.setMessage(text);
        persisted.setMessageId(this.getMessageId());
        persisted.setModel(this.getModel());
        persisted.setSessionTabId(this.getSessionTabId());
        return persisted;
    }

    /**
     * 创建一条系统提示消息（居中的分割线样式，不进入模型上下文）。
     *
     * @param text       提示文本
     * @param persistent 是否持久化到会话历史
     * @return 系统消息
     */
    public static LLMMessage system(String text, boolean persistent) {
        LLMMessage result = new LLMMessage(LLMMessageType.SYSTEM);
        result.setMessage(text);
        result.systemPersistent = persistent;
        return result;
    }

    /**
     * 是否为系统提示消息。
     *
     * @return 是否满足条件
     */
    public boolean isSystem() {
        return this.type == LLMMessageType.SYSTEM;
    }

    /**
     * 系统提示是否应被持久化。
     *
     * @return 结果
     */
    public boolean isSystemPersistent() {
        return this.systemPersistent;
    }

    /**
     * 设置系统提示是否持久化（会话恢复时使用）。
     *
     * @param persistent 结果
     */
    public void setSystemPersistent(boolean persistent) {
        this.systemPersistent = persistent;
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
     * 获取展示用原文（含附件 token）。
     *
     * @return 展示原文
     */
    public String getDisplayMessage() {
        return displayMessage.get();
    }

    /**
     * 设置展示用原文（含附件 token）。
     *
     * @param displayMessage 展示原文
     */
    public void setDisplayMessage(String displayMessage) {
        this.displayMessage.set(displayMessage == null ? "" : displayMessage);
    }

    /**
     * 获取展示原文属性。
     *
     * @return 展示原文属性
     */
    public StringProperty displayMessageProperty() {
        return displayMessage;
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
     * 是否正在流式输出。
     *
     * @return 正在流式输出返回 true
     */
    public boolean isStreaming() {
        return this.streaming.get();
    }

    /**
     * 获取流式状态属性。
     *
     * @return 流式状态属性
     */
    public BooleanProperty streamingProperty() {
        return this.streaming;
    }

    /**
     * 标记开始流式输出。在 FX 线程立即生效，其他线程阻塞切回 FX 线程执行。
     */
    public void beginStreaming() {
        this.setStreamingOnFx(true);
    }

    /**
     * 标记流式输出结束，消息单元格会切回富文本视图。
     */
    public void endStreaming() {
        this.setStreamingOnFx(false);
    }

    /**
     * 在 FX 线程设置流式状态。
     *
     * @param streaming 流式状态
     */
    private void setStreamingOnFx(boolean streaming) {
        if (Platform.isFxApplicationThread()) {
            this.streaming.set(streaming);
        } else {
            FXUtil.runWait(() -> this.streaming.set(streaming));
        }
    }

    /**
     * 将首次结束的思考链标记为折叠，后续用户展开操作不会被覆盖。
     */
    public void finishThinking() {
        boolean apply;
        synchronized (this) {
            apply = !this.thinkingFinished;
            if (apply) {
                this.thinkingFinished = true;
            }
        }
        if (!apply) {
            return;
        }
        // 已在 FX 线程时直接置位，避免额外排队延迟折叠；后台线程仍切回 FX 线程更新属性
        if (Platform.isFxApplicationThread()) {
            this.thinkingCollapsed.set(true);
        } else {
            FXUtil.runLater(() -> this.thinkingCollapsed.set(true));
        }
    }

    /**
     * 获取思考链折叠状态。
     *
     * @return 折叠状态
     */
    public Map<String, Boolean> getThinkingFoldStates() {
        // 状态变更时才重建不可变快照，高频渲染读取无需每次复制
        return this.thinkingFoldStates;
    }

    /**
     * 设置思考链折叠状态。
     *
     * @param states 折叠状态
     */
    public void setThinkingFoldStates(Map<String, Boolean> states) {
        Map<String, Boolean> next = states == null || states.isEmpty()
                ? Map.of() : Map.copyOf(states);
        if (!next.equals(this.thinkingFoldStates)) {
            this.thinkingFoldStates = next;
        }
    }

    /**
     * 追加Thinking
     *
     * @param thinking 参数
     */
    public void appendThinking(String thinking) {
        if (StringUtil.isNotEmpty(thinking)) {
            FXUtil.runWait(() -> {
                if (!this.streaming.get()) {
                    this.streaming.set(true);
                }
                this.thinking.set(this.thinking.get() + thinking);
            });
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
            FXUtil.runWait(() -> {
                if (!this.streaming.get()) {
                    this.streaming.set(true);
                }
                this.message.set(this.message.get() + message);
            });
        }
    }

    /**
     * 获取第一个附件（兼容旧调用方）。
     *
     * @return 获取到的文件
     */
    public File getFile() {
        return file.get();
    }

    /**
     * 设置单附件，会替换整个附件列表（兼容旧调用方）。
     *
     * @param file 文件
     */
    public void setFile(File file) {
        this.setFiles(file == null ? List.of() : List.of(file));
    }

    /**
     * 获取文件属性；修改该属性会替换为单附件。
     *
     * @return 处理结果
     */
    public ObjectProperty<File> fileProperty() {
        return file;
    }

    /**
     * 获取全部附件。
     *
     * @return 附件列表副本
     */
    public List<File> getFiles() {
        return List.copyOf(this.files);
    }

    /**
     * 替换全部附件。
     *
     * @param files 附件列表
     */
    public void setFiles(List<File> files) {
        this.files.setAll(files == null ? List.of()
                : files.stream().filter(Objects::nonNull).toList());
        File first = this.firstFile();
        if (!Objects.equals(this.file.get(), first)) {
            this.file.set(first);
        }
    }

    /**
     * 添加附件。
     *
     * @param file 附件
     */
    public void addFile(File file) {
        if (file == null) {
            return;
        }
        this.files.add(file);
        if (this.file.get() == null) {
            this.file.set(file);
        }
    }

    /**
     * 获取第一个附件。
     *
     * @return 第一个附件，可能为空
     */
    private File firstFile() {
        return this.files.isEmpty() ? null : this.files.getFirst();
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
