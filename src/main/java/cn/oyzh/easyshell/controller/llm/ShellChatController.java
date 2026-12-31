package cn.oyzh.easyshell.controller.llm;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.controller.ShellMainController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.fx.llm.LLMView;
import cn.oyzh.easyshell.internal.LLMAskUserTools;
import cn.oyzh.easyshell.internal.ShellLLMTools;
import cn.oyzh.easyshell.llm.tool.LLMAskUserBridge;
import cn.oyzh.easyshell.llm.LLMAssistant;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMContextBudgetUtil;
import cn.oyzh.easyshell.llm.LLMFileContentUtil;
import cn.oyzh.easyshell.llm.LLMFileContentType;
import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.LLMParameterUtil;
import cn.oyzh.easyshell.llm.LLMNetworkRetry;
import cn.oyzh.easyshell.llm.LLMRequestTimeout;
import cn.oyzh.easyshell.llm.LLMResponseUtil;
import cn.oyzh.easyshell.llm.LLMSafeChatMemory;
import cn.oyzh.easyshell.llm.LLMTabCapability;
import cn.oyzh.easyshell.llm.LLMThinkingLevel;
import cn.oyzh.easyshell.llm.token.LLMTokenUsageStats;
import cn.oyzh.easyshell.llm.token.LLMTokenUsageTracker;
import cn.oyzh.easyshell.llm.token.LLMTokenAwareChatMemory;
import cn.oyzh.easyshell.llm.LLMUtil;
import cn.oyzh.easyshell.llm.agent.LLMAgentEvent;
import cn.oyzh.easyshell.llm.agent.LLMAgentEventType;
import cn.oyzh.easyshell.llm.agent.LLMAgentFailurePolicy;
import cn.oyzh.easyshell.llm.agent.LLMAgentListener;
import cn.oyzh.easyshell.llm.agent.LLMAgentMode;
import cn.oyzh.easyshell.llm.agent.LLMAgentOrchestrationMode;
import cn.oyzh.easyshell.llm.agent.LLMAgentRuntime;
import cn.oyzh.easyshell.llm.agent.LLMAgentTrace;
import cn.oyzh.easyshell.llm.agent.LLMAgentTraceFormatter;
import cn.oyzh.easyshell.llm.context.LLMCompactionConfig;
import cn.oyzh.easyshell.llm.context.LLMCompactionService;
import cn.oyzh.easyshell.llm.context.LLMContextCompactor;
import cn.oyzh.easyshell.llm.context.LLMModelSummarizer;
import cn.oyzh.easyshell.llm.capability.LLMModelCapability;
import cn.oyzh.easyshell.llm.mcp.LLMMcpServer;
import cn.oyzh.easyshell.llm.mcp.LLMMcpToolSession;
import cn.oyzh.easyshell.llm.provider.LLMProvider;
import cn.oyzh.easyshell.llm.prompt.LLMPrompt;
import cn.oyzh.easyshell.llm.prompt.LLMPromptUtil;
import cn.oyzh.easyshell.llm.session.LLMSession;
import cn.oyzh.easyshell.llm.session.LLMSessionContext;
import cn.oyzh.easyshell.llm.session.LLMSessionTab;
import cn.oyzh.easyshell.llm.session.LLMSessionTitleGenerator;
import cn.oyzh.easyshell.llm.session.LLMSessionUtil;
import cn.oyzh.easyshell.llm.skill.LLMSkillSession;
import cn.oyzh.easyshell.llm.skill.LLMSkillScriptMode;
import cn.oyzh.easyshell.llm.tool.LLMToolAccessMode;
import cn.oyzh.easyshell.llm.tool.LLMToolAudit;
import cn.oyzh.easyshell.llm.tool.LLMToolNameStrategy;
import cn.oyzh.easyshell.llm.tool.LLMToolRegistry;
import cn.oyzh.easyshell.llm.tool.LLMToolRuntimePolicy;
import cn.oyzh.easyshell.llm.tool.LLMToolSelection;
import cn.oyzh.easyshell.llm.tool.LLMToolScope;
import cn.oyzh.easyshell.llm.tool.LLMTools;
import cn.oyzh.easyshell.local.ShellLocalExecutionLLMTools;
import cn.oyzh.easyshell.store.llm.LLMMcpServerStore;
import cn.oyzh.easyshell.store.llm.LLMPromptStore;
import cn.oyzh.easyshell.store.llm.LLMSessionStore;
import cn.oyzh.easyshell.tabs.ShellConnectTab;
import cn.oyzh.easyshell.tabs.ShellTabPane;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.controller.SubStageController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import com.alibaba.fastjson2.JSONObject;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.Content;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.memory.ChatMemoryService;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecution;
import dev.langchain4j.service.tool.ToolProvider;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Tab;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 聊天业务
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class ShellChatController extends SubStageController {

    @FXML
    private FXVBox root;

    @FXML
    private LLMView view;

    private ShellTabPane tabPane;

    private LLMSession currentSession;

    private final LLMSessionStore sessionStore = LLMSessionStore.INSTANCE;

    private final Set<String> sessionTitleRequested = ConcurrentHashMap.newKeySet();

    private Future<?> sessionSaveTask;

    private final Object sessionSaveLock = new Object();

    private final AtomicLong sessionSaveVersion = new AtomicLong();

    private final AtomicBoolean sessionSaveScheduled = new AtomicBoolean();

    private boolean syncingSessionState;

    /**
     * 执行llm处理
     */
    @FXML
    private void llm() {
        ShellViewFactory.llmProviders(this.getWindow());
        this.view.refreshProviders();
    }

    /**
     * 执行模型处理
     */
    @FXML
    private void model() {
        ShellViewFactory.llmModels(this.getWindow());
        this.view.refreshModels();
    }

    /**
     * 执行mcp处理
     */
    @FXML
    private void mcp() {
        ShellViewFactory.llmMcpServers(this.getWindow());
    }

    /**
     * 执行prompt处理
     */
    @FXML
    private void prompt() {
        ShellViewFactory.llmPrompts(this.getWindow());
    }

    /**
     * 执行skill处理
     */
    @FXML
    private void skill() {
        ShellViewFactory.llmSkills(this.getWindow());
    }

    /**
     * 新建会话
     */
    @FXML
    private void newSession() {
        if (this.rejectSessionChangeDuringRequest()) {
            return;
        }
        if (this.view.isMessageEmpty() || MessageBox.confirm(LLMSessionUtil.newSessionConfirm(), this.getWindow())) {
            this.createNewSession();
        }
    }

    /**
     * 会话历史
     */
    @FXML
    private void history() {
        if (this.rejectSessionChangeDuringRequest()) {
            return;
        }
        this.saveCurrentSession();
        StageAdapter adapter = ShellViewFactory.llmSessions(this.getWindow());
        LLMSession session = adapter == null ? null : adapter.getProp("session");
        if (session != null) {
            StageManager.showMask(this.getWindow(), () -> this.restoreSession(session));
        } else {
            this.syncCurrentSessionAfterHistory();
        }
    }

    @Override
    protected void bindListeners() {
        this.initLLM();
        this.view.setStopHandler(this::stopCurrentRequest);
        this.view.setSendValidator(this::validateRequestForSend);
        this.view.getModelComboBox().selectedItemChanged((observable, oldValue, newValue) -> this.initLLM());
        this.view.getSessionTabComboBox().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (this.activeRequest != null) {
                this.syncingSessionState = true;
                try {
                    if (oldValue == null) {
                        this.view.getSessionTabComboBox().clearSelection();
                    } else {
                        LLMSessionTab previous = this.view.findSessionTab(oldValue.getId());
                        if (previous == null) {
                            this.view.getSessionTabComboBox().clearSelection();
                        } else {
                            this.view.setBoundTab(previous);
                        }
                    }
                } finally {
                    this.syncingSessionState = false;
                }
                return;
            }
            if (!this.syncingSessionState) {
                this.updateCurrentSessionTab(newValue);
            }
            this.initLLM();
        });
        this.view.getMessageListView().setMessageUpdateHandler(this::saveCurrentSession);
        this.view.getThinkingLevelComboBox().selectedItemChanged((observable, oldValue, newValue) -> this.initLLM());
        this.root.visibleProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                if (this.currentSession == null) {
                    this.loadInitialSession();
                }
            } else {
                this.saveCurrentSession();
            }
        });
        super.bindListeners();
    }

    private LLMAssistant assistant;

    private volatile LLMRequest activeRequest;

    private static final class LLMRequest {

        private final AtomicBoolean cancelled = new AtomicBoolean();

        private final AtomicBoolean finished = new AtomicBoolean();

        private final AtomicBoolean processing = new AtomicBoolean(true);

        private volatile Thread thread;

        private volatile LLMMessage placeholder;

        private volatile List<LLMTools> tools;

        private volatile LLMMcpToolSession mcpSession;

        private volatile LLMSkillSession skillSession;

        private LLMSkillScriptMode skillScriptMode;

        private LLMAgentRuntime agentRuntime;

        private List<LLMMcpServer> mcpServers;

        private LLMPrompt prompt;

        private LLMProvider provider;

        private LLMThinkingLevel thinkingLevel;

        private LLMAgentMode agentMode;

        private LLMAgentOrchestrationMode orchestrationMode;

        private int agentMaxConcurrency;

        private int agentMaxSteps;

        private LLMAgentFailurePolicy agentFailurePolicy;

        private LLMSessionTab sessionTab;

        private LLMTools sessionTools;

        private LLMToolAccessMode toolAccessMode;

        private LLMExecutionMode executionMode;

        private LLMToolRuntimePolicy toolPolicy;

        private volatile LLMToolAudit audit;

        private String userText;

        private String model;

        private int maxOutputTokens;

        private int maxMessages;

        private int contextTokenBudget;

        private int timeoutMinutes;

        private boolean streaming;

        private ChatMemory chatMemory;

        private String sessionId;

        private String sessionTabId;

        private LLMModelCapability capabilities;

        private final LLMTokenUsageTracker usageTracker = new LLMTokenUsageTracker();

        private final AtomicBoolean usageApplied = new AtomicBoolean();

        private long startedAtMillis;
    }

    /**
     * 初始化Assistant
     *
     * @param request 请求
     * @return 处理结果
     */
    private LLMAssistant initAssistant(LLMRequest request) {
        LLMProvider provider = request.provider;
        String modelName = LLMUtil.resolveModel(provider, request.model);
        request.model = modelName;
        boolean toolsEnabled = request.capabilities == null
                || request.capabilities.isTools();
        // 服务
        AiServices<LLMAssistant> services = AiServices.builder(LLMAssistant.class);
        // 当前 Tab 是默认操作目标，Local Tab 同样属于 SESSION。
        ShellLLMTools internalTools = request.sessionTools == null
                || request.toolAccessMode == LLMToolAccessMode.COMPLETE
                ? new ShellLLMTools(this.tabPane)
                : null;
        // 本机执行能力独立保留，不随 SESSION 消失。
        ShellLocalExecutionLLMTools localExecutionTools = new ShellLocalExecutionLLMTools();
        List<LLMTools> createdTools = new ArrayList<>(2);
        if (request.sessionTools != null) {
            createdTools.add(request.sessionTools);
        }
        if (internalTools != null) {
            createdTools.add(internalTools);
        }
        createdTools.add(localExecutionTools);
        LLMToolSelection toolSelection = new LLMToolSelection(
                request.sessionTools, internalTools, localExecutionTools,
                request.executionMode, request.toolAccessMode);
        String promptSystemMessage = LLMPromptUtil.systemMessage(request.prompt);
        LLMSessionContext sessionContext = LLMSessionContext.from(request.sessionTab);
        List<LLMTools> tools = toolsEnabled
                ? new ArrayList<>(toolSelection.tools())
                : List.of();
        if (toolsEnabled) {
            // 询问用户工具：不依赖执行域，始终可用；其用法说明并入提示词。
            LLMAskUserTools askUserTools = new LLMAskUserTools();
            tools.add(askUserTools);
            createdTools.add(askUserTools);
            promptSystemMessage = joinSystemMessages(
                    promptSystemMessage, askUserTools.systemMessage(request.executionMode));
        } else {
            this.closeTools(createdTools);
        }
        request.tools = tools;
        // MCP 工具，单个 Server 失败不会影响其他工具
        request.mcpSession = toolsEnabled
                ? LLMMcpToolSession.connect(
                        request.mcpServers,
                        progress -> this.updateMcpProgress(request, progress))
                : LLMMcpToolSession.connect(List.of());
        request.skillSession = toolsEnabled
                ? LLMSkillSession.loadEnabled(request.skillScriptMode)
                : LLMSkillSession.emptySession();
        List<ToolProvider> toolProviders = new ArrayList<>(2);
        if (request.mcpSession.hasClients()) {
            toolProviders.add(request.mcpSession.getToolProvider());
        }
        if (request.skillSession.hasSkills()) {
            toolProviders.addAll(request.skillSession.getToolProviders());
        }
        Map<String, LLMToolScope> toolScopes = LLMToolRegistry.scopes(tools);
        for (String name : request.mcpSession.getToolNames()) {
            toolScopes.put(name, LLMToolScope.MCP);
        }
        for (String name : request.skillSession.getToolNames()) {
            toolScopes.put(name, LLMToolScope.SKILL);
        }
        request.toolPolicy = new LLMToolRuntimePolicy(
                request.executionMode, request.toolAccessMode,
                sessionContext, request.userText, toolScopes);
        List<LLMTools> exposedTools = tools.stream()
                .filter(tool -> request.toolPolicy.exposes(tool.scope()))
                .toList();
        LLMToolRegistry.configure(services, tools, toolProviders, request.toolPolicy);
        for (String skillError : request.skillSession.getErrors()) {
            JulLog.warn("llm skill unavailable: " + skillError);
        }
        if (!request.mcpSession.getErrors().isEmpty()) {
            String error = String.format(Locale.ROOT, ShellI18nHelper.shellLlmMcpTestFail(),
                    String.join("; ", request.mcpSession.getErrors()));
            this.view.addErrorMessage(error, request.sessionTabId);
        }
        LLMExecutionMode executionMode = request.executionMode;
        // 工具相关配置
        services.maxToolCallingRoundTrips(100);
        services.toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm());
        Set<String> dynamicToolNames = new LinkedHashSet<>();
        if (request.toolPolicy.exposes(LLMToolScope.MCP)) {
            dynamicToolNames.addAll(request.mcpSession.getToolNames());
        }
        if (request.toolPolicy.exposes(LLMToolScope.SKILL)) {
            dynamicToolNames.addAll(request.skillSession.getToolNames());
        }
        // 工具调用审计
        LLMToolAudit audit = new LLMToolAudit(tools,
                request.sessionId, request.sessionTabId,
                provider.getName(), modelName, executionMode);
        request.audit = audit;
        audit.registerToolAccessMode(request.toolAccessMode);
        if (request.sessionTab != null) {
            audit.registerSessionContext(request.sessionTab.getType(),
                    request.sessionTab.getHost(), request.sessionTab.getUser());
        }
        audit.registerToolSources(request.mcpSession.getToolSources());
        audit.registerToolSources(request.skillSession.getToolSources(), LLMToolScope.SKILL);
        services.hallucinatedToolNameStrategy(LLMToolRegistry.protectHallucinatedStrategy(
                LLMToolNameStrategy.create(exposedTools, dynamicToolNames),
                request.toolPolicy, audit));
        services.afterToolExecution(audit::record);
        String systemMessage = joinSystemMessages(
                promptSystemMessage,
                LLMUtil.languageSystemMessage(),
                sessionContext == null ? "" : sessionContext.promptText(),
                toolsEnabled && request.toolPolicy.exposes(LLMToolScope.SESSION)
                        ? toolSelection.sessionSystemMessage() : "",
                toolsEnabled && request.toolPolicy.exposes(LLMToolScope.INTERNAL)
                        ? toolSelection.internalSystemMessage() : "",
                toolsEnabled && request.toolPolicy.exposes(LLMToolScope.LOCAL_EXECUTION)
                        ? toolSelection.localExecutionSystemMessage() : "",
                toolsEnabled ? "" : """
                        ## Model capability
                        Tool calling is disabled for the selected model. Do not claim to call or execute tools.
                        """,
                request.toolPolicy.promptText());
        if (request.mcpSession.hasClients()
                && request.toolPolicy.exposes(LLMToolScope.MCP)) {
            systemMessage = joinSystemMessages(systemMessage, request.mcpSession.getSystemMessage());
        }
        if (request.skillSession.hasSkills()
                && request.toolPolicy.exposes(LLMToolScope.SKILL)) {
            systemMessage = joinSystemMessages(systemMessage,
                    request.skillSession.getSystemMessage());
        }
        services.systemMessage(systemMessage);
        // 使用当前会话历史初始化内存，当前消息由大模型服务负责追加
        services.chatMemory(request.chatMemory);
        if (request.streaming) {
            // 创建模型
            String cacheKey = this.currentSession == null ? null : this.currentSession.getUid();
            StreamingChatModel model = request.usageTracker.wrap(
                    LLMUtil.createStreamingChatModel(provider,
                    modelName, request.thinkingLevel, request.maxOutputTokens,
                    LLMRequestTimeout.fromMinutes(request.timeoutMinutes).getDuration(),
                    cacheKey));
            ChatModel agentModel = request.usageTracker.wrap(LLMUtil.createChatModel(provider,
                    modelName, request.thinkingLevel, request.maxOutputTokens,
                    LLMRequestTimeout.fromMinutes(request.timeoutMinutes).getDuration(),
                    cacheKey));
            services.streamingChatModel(model);
            // 创建工具
            this.assistant = services.build();
            request.agentRuntime = this.createAgentRuntime(agentModel, model, tools,
                    request.mcpSession, toolSelection.sessionSystemMessage(),
                    toolSelection.internalSystemMessage(),
                    toolSelection.localExecutionSystemMessage(), promptSystemMessage,
                    request.skillSession,
                    sessionContext,
                    executionMode, audit, request.maxMessages, request.agentMode,
                    request.orchestrationMode, request.agentMaxConcurrency,
                    request.agentMaxSteps, request.agentFailurePolicy);
            request.agentRuntime.setToolPolicy(request.toolPolicy);
            request.agentRuntime.setContextTokenBudget(request.contextTokenBudget);
        } else {
            // 创建模型
            String cacheKey = this.currentSession == null ? null : this.currentSession.getUid();
            ChatModel model = request.usageTracker.wrap(LLMUtil.createChatModel(provider,
                    modelName, request.thinkingLevel, request.maxOutputTokens,
                    LLMRequestTimeout.fromMinutes(request.timeoutMinutes).getDuration(),
                    cacheKey));
            services.chatModel(model);
            // 创建工具
            this.assistant = services.build();
            request.agentRuntime = this.createAgentRuntime(model, null, tools,
                    request.mcpSession, toolSelection.sessionSystemMessage(),
                    toolSelection.internalSystemMessage(),
                    toolSelection.localExecutionSystemMessage(), promptSystemMessage,
                    request.skillSession,
                    sessionContext,
                    executionMode, audit, request.maxMessages, request.agentMode,
                    request.orchestrationMode, request.agentMaxConcurrency,
                    request.agentMaxSteps, request.agentFailurePolicy);
            request.agentRuntime.setToolPolicy(request.toolPolicy);
            request.agentRuntime.setContextTokenBudget(request.contextTokenBudget);
        }
        return this.assistant;
    }

    /**
     * 创建AgentRuntime
     *
     * @param chatModel chat模型
     * @param streamingChatModel streamingChat模型
     * @param tools 参数
     * @param mcpSession mcp会话
     * @param sessionSystemMessage 会话System消息
     * @param internalSystemMessage internalSystem消息
     * @param localExecutionSystemMessage localExecutionSystem消息
     * @param promptSystemMessage promptSystem消息
     * @param skillSession skill会话
     * @param sessionContext 会话上下文
     * @param executionMode execution模式
     * @param audit 参数
     * @param maxMessages 最大值Messages
     * @param agentMode agent模式
     * @param orchestrationMode orchestration模式
     * @param agentMaxConcurrency agent最大值Concurrency
     * @param agentMaxSteps agent最大值Steps
     * @param agentFailurePolicy agentFailurePolicy
     * @return 处理结果
     */
    private LLMAgentRuntime createAgentRuntime(ChatModel chatModel,
                                               StreamingChatModel streamingChatModel,
                                               List<LLMTools> tools,
                                               LLMMcpToolSession mcpSession,
                                               String sessionSystemMessage,
                                               String internalSystemMessage,
                                               String localExecutionSystemMessage,
                                               String promptSystemMessage,
                                               LLMSkillSession skillSession,
                                               LLMSessionContext sessionContext,
                                               LLMExecutionMode executionMode,
                                               LLMToolAudit audit,
                                               int maxMessages,
                                               LLMAgentMode agentMode,
                                               LLMAgentOrchestrationMode orchestrationMode,
                                               int agentMaxConcurrency,
                                               int agentMaxSteps,
                                               LLMAgentFailurePolicy agentFailurePolicy) {
        String mcpSystemMessage = mcpSession == null ? "" : mcpSession.getSystemMessage();
        LLMAgentRuntime runtime = new LLMAgentRuntime(chatModel, streamingChatModel, tools, mcpSession,
                sessionSystemMessage, internalSystemMessage, localExecutionSystemMessage,
                sessionContext, mcpSystemMessage,
                tools.isEmpty() ? "" : LLMUtil.executionSystemMessage(executionMode),
                LLMUtil.languageSystemMessage(), audit, maxMessages, agentMode,
                orchestrationMode, agentMaxConcurrency, agentMaxSteps, agentFailurePolicy);
        runtime.setPromptSystemMessage(promptSystemMessage);
        runtime.setSkillSession(skillSession);
        return runtime;
    }

    /**
     * 拼接SystemMessages
     *
     * @param messages 参数
     * @return 结果字符串
     */
    private static String joinSystemMessages(String... messages) {
        return LLMUtil.joinSystemMessages(messages);
    }

    /**
     * 构建ChatMemory
     *
     * @param currentMessage 当前消息
     * @param request 请求
     * @return 处理结果
     */
    private ChatMemory buildChatMemory(LLMMessage currentMessage,
                                       LLMRequest request) {
        String memoryId = this.currentSession == null ? ChatMemoryService.DEFAULT : this.currentSession.getUid();
        LLMTokenAwareChatMemory memory = LLMTokenAwareChatMemory.builder()
                .id(memoryId)
                .maxMessages(this.view.getLlmMaxMessages())
                .maxTokens(request.contextTokenBudget)
                .build();
        List<ChatMessage> history = new ArrayList<>();
        List<String> messageIds = new ArrayList<>();
        for (LLMMessage item : this.view.getMessages()) {
            if (item == null || item.isError() || item.isAskUser() || item.isSystem()) {
                // 询问卡片的答案已由工具结果回传模型；系统提示仅为界面事件，均不进入对话历史。
                continue;
            }
            if (currentMessage != null && Objects.equals(item.getMessageId(), currentMessage.getMessageId())) {
                continue;
            }
            String text = item.getMessage();
            if (StringUtil.isBlank(text)) {
                continue;
            }
            history.add(item.isUser() ? UserMessage.from(text) : AiMessage.from(text));
            messageIds.add(item.getMessageId());
        }
        LLMCompactionConfig compactionConfig = LLMCompactionConfig.DEFAULT;
        List<ChatMessage> viewMessages = compactionConfig.isEnabled()
                ? LLMContextCompactor.buildView(history, messageIds,
                        LLMCompactionService.get().state(memoryId), compactionConfig)
                : history;
        memory.set(viewMessages);
        return LLMSafeChatMemory.wrap(memory);
    }

    /**
     * 初始化大模型
     */
    private void initLLM() {
        this.assistant = null;
        this.view.setSendHandler(message -> {
            if (!this.validateRequestForSend()) {
                return;
            }
            LLMProvider provider = this.validateProviderForSend();
            if (provider == null) {
                return;
            }
            LLMRequest request = new LLMRequest();
            request.startedAtMillis = System.currentTimeMillis();
            request.userText = message.getMessage();
            request.provider = provider;
            request.model = this.view.getSelectedModel();
            request.capabilities = this.view.getModelCapability();
            request.maxOutputTokens = this.view.getLlmMaxOutputTokens();
            request.contextTokenBudget = LLMParameterUtil.historyTokenBudget(
                    request.capabilities.getContextWindowTokens(),
                    request.maxOutputTokens);
            request.maxMessages = this.view.getLlmMaxMessages();
            request.timeoutMinutes = this.view.getLlmTimeoutMinutes();
            request.streaming = this.view.isStreamingEnabled();
            request.chatMemory = this.buildChatMemory(message, request);
            request.sessionTab = this.view.getSelectedSession();
            request.thinkingLevel = request.capabilities.isThinking()
                    ? this.view.getSelectedThinkingLevel()
                    : LLMThinkingLevel.OFF;
            request.agentMode = this.view.getSelectedAgentMode();
            request.orchestrationMode = this.view.getSelectedOrchestrationMode();
            request.agentMaxConcurrency = this.view.getSelectedAgentMaxConcurrency();
            request.agentMaxSteps = this.view.getSelectedAgentMaxSteps();
            request.agentFailurePolicy = this.view.getSelectedAgentFailurePolicy();
            request.executionMode = this.view.getSelectedExecutionMode();
            request.toolAccessMode = this.view.getSelectedToolAccessMode();
            request.skillScriptMode = this.view.getSelectedSkillScriptMode();
            request.prompt = this.loadSelectedPrompt();
            request.sessionId = this.currentSession == null ? null : this.currentSession.getUid();
            request.sessionTabId = request.sessionTab == null ? null : request.sessionTab.getId();
            if (request.sessionTab != null && request.sessionTab.getToolsFunc() != null) {
                request.sessionTools = request.sessionTab.getToolsFunc().get();
            }
            String titleSource = this.sessionTitleSource(message);
            LLMSession titleSession = this.currentSession;
            String titleSessionId = null;
            String titleInitial = null;
            if (titleSession != null && titleSession.getMessageCount() == 0
                    && StringUtil.isNotBlank(titleSource)
                    && this.sessionTitleRequested.add(titleSession.getUid())) {
                titleSessionId = titleSession.getUid();
                titleInitial = titleSession.getTitle();
            }
            this.activeRequest = request;
            this.view.setBusy(true);
            request.mcpServers = this.loadEnabledMcpServers();
            if (!request.mcpServers.isEmpty()) {
                request.placeholder = this.view.addAssistantMessage(String.format(Locale.ROOT,
                        ShellI18nHelper.shellLlmMcpProgressStart(),
                        request.mcpServers.size()), request.sessionTabId);
            }
            // 异步执行
            request.thread = ThreadUtil.startVirtual(() -> this.prepareAndExecuteRequest(request, message));
            if (titleSessionId != null) {
                this.startSessionTitleGeneration(titleSessionId, titleInitial,
                        provider, request.model, titleSource);
            }
        });
    }

    /**
     * 获取用于生成会话标题的消息文本
     *
     * @param message 首条用户消息
     * @return 文本
     */
    private String sessionTitleSource(LLMMessage message) {
        if (message == null) {
            return "";
        }
        String text = message.getMessage();
        if (StringUtil.isNotBlank(text)) {
            return text;
        }
        List<File> files = message.getFiles();
        if (files.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (File file : files) {
            if (file != null && StringUtil.isNotBlank(file.getName())) {
                if (builder.length() > 0) {
                    builder.append(' ');
                }
                builder.append(file.getName());
            }
        }
        return builder.toString();
    }

    /**
     * 后台生成首次会话标题
     *
     * @param sessionId    会话标识
     * @param initialTitle 生成前的标题
     * @param provider     供应商
     * @param modelName    模型名称
     * @param userText     用户首条消息
     */
    private void startSessionTitleGeneration(String sessionId,
                                             String initialTitle,
                                             LLMProvider provider,
                                             String modelName,
                                             String userText) {
        ThreadUtil.startVirtual(() -> {
            try {
                ChatModel model = LLMUtil.createChatModel(provider, modelName,
                        LLMThinkingLevel.OFF, 256, Duration.ofSeconds(20));
                String title = LLMSessionTitleGenerator.generate(model, userText);
                if (StringUtil.isBlank(title)) {
                    return;
                }
                FXUtil.runLater(() -> this.applyGeneratedSessionTitle(sessionId, initialTitle, title));
            } catch (Exception ex) {
                JulLog.warn("generate llm session title failed", ex);
            }
        });
    }

    /**
     * 应用后台生成的会话标题
     *
     * @param sessionId    会话标识
     * @param initialTitle 生成前的标题
     * @param title        生成的标题
     */
    private void applyGeneratedSessionTitle(String sessionId, String initialTitle, String title) {
        LLMSession session = this.currentSession;
        if (session != null && Objects.equals(session.getUid(), sessionId)) {
            if (!Objects.equals(session.getTitle(), initialTitle)) {
                return;
            }
            session.setTitle(title);
            if (this.activeRequest == null) {
                this.saveCurrentSessionNow();
            }
            return;
        }
        TaskManager.startAsync(() -> {
            synchronized (this.sessionSaveLock) {
                LLMSession stored = this.sessionStore.selectOne(sessionId);
                if (stored == null || !Objects.equals(stored.getTitle(), initialTitle)) {
                    return;
                }
                stored.setTitle(title);
                if (!this.sessionStore.save(stored)) {
                    JulLog.error("save llm session title fail: " + sessionId);
                }
            }
        });
    }

    /**
     * 加载EnabledMcpServers
     *
     * @return 结果集合
     */
    private List<LLMMcpServer> loadEnabledMcpServers() {
        try {
            return LLMMcpServerStore.INSTANCE.selectEnabled();
        } catch (Exception ex) {
            JulLog.warn("load enabled mcp servers failed", ex);
            return List.of();
        }
    }

    /**
     * 加载SelectedPrompt
     *
     * @return 处理结果
     */
    private LLMPrompt loadSelectedPrompt() {
        try {
            return LLMPromptStore.INSTANCE.selectByUid(this.view.getSelectedPromptUid());
        } catch (Exception ex) {
            JulLog.warn("load selected llm prompt failed", ex);
            return null;
        }
    }

    /**
     * 更新McpProgress
     *
     * @param request 请求
     * @param progress 参数
     */
    private void updateMcpProgress(LLMRequest request, LLMMcpToolSession.Progress progress) {
        if (!this.isRequestActive(request) || request.placeholder == null) {
            return;
        }
        String text;
        if (progress.completed() == 0) {
            text = String.format(Locale.ROOT, ShellI18nHelper.shellLlmMcpProgressStart(),
                    progress.total());
        } else if (progress.error() != null) {
            text = String.format(Locale.ROOT, ShellI18nHelper.shellLlmMcpProgressFailed(),
                    progress.serverName(), progress.error());
        } else {
            text = String.format(Locale.ROOT, ShellI18nHelper.shellLlmMcpProgressConnected(),
                    progress.completed(), progress.total(), progress.totalTools());
        }
        this.view.replaceMessage(request.placeholder, text);
    }

    /**
     * 校验ProviderForSend
     *
     * @return 处理结果
     */
    private LLMProvider validateProviderForSend() {
        if (this.view.getProviderComboBox().isItemEmpty()) {
            ShellViewFactory.llmProviders(this.getWindow());
            this.view.refreshProviders();
            return null;
        }
        LLMProvider provider = this.view.getSelectedProvider();
        if (provider == null) {
            MessageBox.warn(I18nHelper.pleaseSelectProvider(), this.getWindow());
        }
        return provider;
    }

    /**
     * 执行prepareExecute请求处理
     *
     * @param request 请求
     * @param message 消息
     */
    private void prepareAndExecuteRequest(LLMRequest request, LLMMessage message) {
        request.thread = Thread.currentThread();
        try {
            if (!this.isRequestActive(request)) {
                this.closeRequestResources(request);
                return;
            }
            LLMAssistant assistant = this.initAssistant(request);
            if (!this.isRequestActive(request)) {
                this.closeRequestResources(request);
                return;
            }
            this.executeRequest(request, assistant, message, request.streaming);
        } catch (Exception ex) {
            if (this.isRequestActive(request)) {
                JulLog.error("llm init error", ex);
                String error = this.llmErrorMessage(ex, request.placeholder);
                this.clearPlaceholder(request);
                this.view.addErrorMessage(error, message.getSessionTabId());
                this.finishRequest(request, true);
            } else {
                this.closeRequestResources(request);
            }
        } finally {
            request.processing.set(false);
            this.closeRequestResourcesIfDone(request);
        }
    }

    /**
     * 执行请求
     *
     * @param request 请求
     * @param assistant 参数
     * @param message 消息
     * @param streaming 参数
     */
    private void executeRequest(LLMRequest request, LLMAssistant assistant, LLMMessage message, boolean streaming) {
        request.thread = Thread.currentThread();
        try {
            if (!this.isRequestActive(request)) {
                return;
            }
            List<Content> contents;
            try {
                contents = LLMFileContentUtil.toUserContents(message.getMessage(), message.getFiles());
            } catch (Exception ex) {
                if (!this.isRequestActive(request)) {
                    return;
                }
                JulLog.error("llm file content error", ex);
                this.clearPlaceholder(request);
                this.view.addErrorMessage(ex.getMessage(), message.getSessionTabId());
                this.finishRequest(request, true);
                return;
            }
            if (!this.isRequestActive(request)) {
                return;
            }
            if (contents.isEmpty()) {
                this.clearPlaceholder(request);
                this.view.addErrorMessage(I18nHelper.invalidFile(), message.getSessionTabId());
                this.finishRequest(request, true);
                return;
            }
            LLMMessage placeholder = request.placeholder;
            if (placeholder == null) {
                placeholder = this.view.addAssistantMessage(
                        ShellI18nHelper.thinkingPlaceholder(), message.getSessionTabId());
            } else {
                this.view.replaceMessage(placeholder, ShellI18nHelper.thinkingPlaceholder());
            }
            LLMMessage targetPlaceholder = placeholder;
            request.placeholder = targetPlaceholder;
            if (!this.isRequestActive(request)) {
                this.markStoppedPlaceholder(targetPlaceholder);
                return;
            }
            if (request.agentRuntime != null && message.getFiles().isEmpty()) {
                this.executeAgentRequest(request, message, targetPlaceholder);
                return;
            }
            if (streaming) {
                this.startAssistantStream(request, assistant, contents,
                        targetPlaceholder, message, 0);
            } else {
                try {
                    ChatResponse response = LLMNetworkRetry.execute("llm chat",
                            () -> assistant.chatResponse(contents));
                    if (!this.isRequestActive(request)) {
                        return;
                    }
                    String thinking = LLMResponseUtil.finalThinking(response);
                    String finalText = LLMResponseUtil.finalText(response);
                    placeholder.finishThinking();
                    this.view.replaceThinking(placeholder, thinking == null ? "" : thinking);
                    this.view.replaceMessage(placeholder, finalText == null ? "" : finalText);
                    if (finalText == null) {
                        this.view.addErrorMessage(ShellI18nHelper.emptyResponse(), message.getSessionTabId());
                    }
                    if (LLMResponseUtil.outputTruncated(response)) {
                        this.view.addErrorMessage(ShellI18nHelper.outputTruncated(), message.getSessionTabId());
                    }
                    this.completeRequestUsage(request, response);
                    this.finishRequest(request, true);
                } catch (Exception ex) {
                    if (!this.isRequestActive(request)) {
                        return;
                    }
                    JulLog.error("llm error", ex);
                    placeholder.finishThinking();
                    this.view.addErrorMessage(this.llmErrorMessage(ex, placeholder),
                            message.getSessionTabId());
                    this.finishRequest(request, true);
                }
            }
        } catch (Exception ex) {
            if (!this.isRequestActive(request)) {
                return;
            }
            JulLog.error("llm request error", ex);
            this.view.addErrorMessage(this.llmErrorMessage(ex, request.placeholder),
                    message.getSessionTabId());
            this.finishRequest(request, true);
        }
    }

    /**
     * 启动Assistant流
     *
     * @param request 请求
     * @param assistant 参数
     * @param contents 参数
     * @param placeholder 参数
     * @param message 消息
     * @param retry 重试
     */
    private void startAssistantStream(LLMRequest request,
                                      LLMAssistant assistant,
                                      List<Content> contents,
                                      LLMMessage placeholder,
                                      LLMMessage message,
                                      int retry) {
        AtomicBoolean firstResponse = new AtomicBoolean(true);
        AtomicBoolean firstThinking = new AtomicBoolean(true);
        AtomicBoolean settled = new AtomicBoolean();
        assistant.chatStream(contents)
                .onPartialThinking(token -> {
                    if (!this.isRequestActive(request) || StringUtil.isBlank(token.text())) {
                        return;
                    }
                    if (firstThinking.getAndSet(false)
                            && view.isShowThinking()
                            && Objects.equals(placeholder.getMessage(), ShellI18nHelper.thinkingPlaceholder())) {
                        // 先进入流式视图再清空占位正文：避免出现「富文本清空 -> 空气泡 -> 流式状态」
                        // 的中间高度塌陷，导致整个列表上方文字下移一帧再弹回。
                        placeholder.beginStreaming();
                        this.view.replaceMessage(placeholder, "");
                    }
                    this.view.appendThinking(placeholder, token.text());
                })
                .onPartialResponse(token -> {
                    if (!this.isRequestActive(request)) {
                        return;
                    }
                    if (firstResponse.getAndSet(false)) {
                        placeholder.finishThinking();
                        // 首个正文片段即进入轻量流式视图，避免先整篇渲染一次富文本再切 Canvas
                        placeholder.beginStreaming();
                        this.view.replaceMessage(placeholder, token);
                    } else {
                        this.view.appendMessage(placeholder, token);
                    }
                })
                .onError(ex -> {
                    if (!this.isRequestActive(request)
                            || !settled.compareAndSet(false, true)) {
                        return;
                    }
                    if (retry < LLMNetworkRetry.MAX_RETRIES
                            && LLMNetworkRetry.isRetryable(ex)) {
                        int nextRetry = retry + 1;
                        JulLog.warn("llm stream interrupted, retrying "
                                + nextRetry + "/" + LLMNetworkRetry.MAX_RETRIES, ex);
                        this.view.replaceThinking(placeholder, "");
                        this.view.replaceMessage(placeholder, ShellI18nHelper.thinkingPlaceholder());
                        try {
                            Thread.sleep(LLMNetworkRetry.retryDelayMillis(nextRetry));
                        } catch (InterruptedException interrupted) {
                            Thread.currentThread().interrupt();
                            if (this.isRequestActive(request)) {
                                this.view.addErrorMessage(
                                        ShellI18nHelper.streamRetryFailed(),
                                        message.getSessionTabId());
                                this.finishRequest(request, true);
                            }
                            return;
                        }
                        if (this.isRequestActive(request)) {
                            this.startAssistantStream(request, assistant, contents,
                                    placeholder, message, nextRetry);
                        }
                        return;
                    }
                    JulLog.error("llm stream error", ex);
                    placeholder.finishThinking();
                    this.view.flushMessageUpdates();
                    this.view.addErrorMessage(
                            this.llmErrorMessage(ex, placeholder),
                            message.getSessionTabId());
                    this.finishRequest(request, true);
                })
                .onCompleteResponse(response -> {
                    if (settled.compareAndSet(false, true)) {
                        this.completeStreamingRequest(request, placeholder, response);
                    }
                })
                .start();
    }

    /**
     * 执行Agent请求
     *
     * @param request 请求
     * @param message 消息
     * @param placeholder 参数
     */
    private void executeAgentRequest(LLMRequest request,
                                     LLMMessage message,
                                     LLMMessage placeholder) {
        AtomicBoolean firstResponse = new AtomicBoolean(true);
        AtomicBoolean firstThinking = new AtomicBoolean(true);
        ConcurrentHashMap<String, LLMAgentTrace> traces = new ConcurrentHashMap<>();
        AtomicInteger commandIndex = new AtomicInteger();
        if (request.audit != null) {
            request.audit.setExecutionListener(execution -> this.recordLocalCommandTrace(
                    request, placeholder, traces, commandIndex, execution));
        }
        try {
            this.view.replaceAgentTrace(placeholder, "");
            ChatResponse response = request.agentRuntime.execute(
                    message.getMessage(),
                    request.chatMemory.messages(),
                    new LLMAgentListener() {
                        @Override
                        public void onEvent(LLMAgentEvent event) {
                            if (!isRequestActive(request) || event == null
                                    || event.type() == LLMAgentEventType.COMPLETED
                                    || !firstResponse.get()) {
                                return;
                            }
                            // Agent 事件只用于正式回复开始前的状态展示。正文开始流式输出后，
                            // 后续事件不能再覆盖或混入正文。
                            // 提前进入流式视图：状态文案长度变化只会在流式视图内按最大高度保持，
                            // 不会让气泡高度来回收缩导致列表上方文字闪现。
                            placeholder.beginStreaming();
                            view.replaceMessage(placeholder, agentEventText(event));
                        }

                        @Override
                        public void onPartialThinking(String text) {
                            if (!isRequestActive(request) || StringUtil.isBlank(text)) {
                                return;
                            }
                            if (firstThinking.getAndSet(false)
                                    && firstResponse.get()
                                    && view.isShowThinking()) {
                                // 与普通流式分支一致：先切换流式视图再清空占位，避免高度塌陷闪现
                                placeholder.beginStreaming();
                                view.replaceMessage(placeholder, "");
                            }
                            view.appendThinking(placeholder, text);
                        }

                        @Override
                        public void onPartialResponse(String text) {
                            if (!isRequestActive(request) || StringUtil.isEmpty(text)) {
                                return;
                            }
                            if (firstResponse.getAndSet(false)) {
                                placeholder.finishThinking();
                                // 首个正文片段即进入轻量流式视图，避免先整篇渲染一次富文本再切 Canvas
                                placeholder.beginStreaming();
                                view.replaceMessage(placeholder, text);
                            } else {
                                view.appendMessage(placeholder, text);
                            }
                        }

                        @Override
                        public void onAgentTrace(LLMAgentTrace trace) {
                            if (!isRequestActive(request) || trace == null) {
                                return;
                            }
                            synchronized (traces) {
                                traces.put(trace.id(), trace);
                                view.replaceAgentTrace(placeholder,
                                        LLMAgentTraceFormatter.format(traces.values()));
                            }
                        }
                    },
                    request.cancelled::get);
            if (!this.isRequestActive(request)) {
                return;
            }
            if (firstResponse.get() && LLMResponseUtil.finalText(response) == null) {
                this.view.replaceMessage(placeholder, "");
            }
            this.completeStreamingRequest(request, placeholder, response);
        } catch (Exception ex) {
            if (!this.isRequestActive(request)) {
                return;
            }
            JulLog.error("llm agent error", ex);
            placeholder.finishThinking();
            this.view.addErrorMessage(this.llmErrorMessage(ex, placeholder),
                    message.getSessionTabId());
            this.finishRequest(request, true);
        } finally {
            if (request.audit != null) {
                request.audit.setExecutionListener(null);
            }
        }
    }

    /**
     * 执行记录Local命令跟踪信息处理
     *
     * @param request 请求
     * @param placeholder 参数
     * @param traces 参数
     * @param commandIndex 命令索引
     * @param execution 参数
     */
    private void recordLocalCommandTrace(LLMRequest request,
                                         LLMMessage placeholder,
                                         ConcurrentHashMap<String, LLMAgentTrace> traces,
                                         AtomicInteger commandIndex,
                                         ToolExecution execution) {
        if (!this.isRequestActive(request) || request.audit == null
                || !request.audit.isLocalCommand(execution)) {
            return;
        }
        String command = this.commandArgument(execution, "command");
        if (StringUtil.isBlank(command)) {
            return;
        }
        String workingDirectory = this.commandArgument(execution, "workingDirectory");
        String result = this.toolResult(execution);
        boolean failed = execution.hasFailed() || commandFailed(result);
        long startedAt = execution.startTime() == null
                ? System.currentTimeMillis()
                : execution.startTime().atZone(java.time.ZoneId.systemDefault())
                        .toInstant().toEpochMilli();
        long finishedAt = execution.finishTime() == null
                ? System.currentTimeMillis()
                : execution.finishTime().atZone(java.time.ZoneId.systemDefault())
                        .toInstant().toEpochMilli();
        LLMAgentTrace trace = new LLMAgentTrace(
                "tool-" + commandIndex.incrementAndGet(),
                LLMAgentTrace.Type.TOOL,
                0, 0,
                execution.request().name(),
                command,
                workingDirectory == null ? "" : workingDirectory,
                failed ? "" : result,
                failed ? result : "",
                failed ? LLMAgentTrace.Status.FAILED : LLMAgentTrace.Status.COMPLETED,
                startedAt, finishedAt,
                LLMAgentOrchestrationMode.SEQUENTIAL);
        synchronized (traces) {
            traces.put(trace.id(), trace);
            this.view.replaceAgentTrace(placeholder,
                    LLMAgentTraceFormatter.format(traces.values()));
        }
    }

    /**
     * 获取命令Argument
     *
     * @param execution 参数
     * @param name 名称
     * @return 结果字符串
     */
    private String commandArgument(ToolExecution execution, String name) {
        try {
            String arguments = execution.request() == null
                    ? null
                    : execution.request().arguments();
            if (StringUtil.isBlank(arguments)) {
                return null;
            }
            JSONObject object = JSONUtil.parseObject(arguments);
            return object == null ? null : object.getString(name);
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 获取tool结果
     *
     * @param execution 参数
     * @return 结果字符串
     */
    private String toolResult(ToolExecution execution) {
        try {
            String result = execution.result();
            return result == null ? "" : result;
        } catch (Exception ex) {
            return execution.hasFailed() ? String.valueOf(ex.getMessage()) : "";
        }
    }

    /**
     * 判断是否命令Failed
     *
     * @param result 结果
     * @return 是否满足条件
     */
    private static boolean commandFailed(String result) {
        if (StringUtil.isBlank(result)) {
            return false;
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(?m)^exitCode:\\s*(-?\\d+)")
                .matcher(result);
        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1)) != 0;
            } catch (NumberFormatException ignored) {
                return true;
            }
        }
        return result.contains("timedOut: true") || result.contains("interrupted: true");
    }

    /**
     * 获取llm错误消息
     *
     * @param ex 异常
     * @param placeholder 参数
     * @return 结果字符串
     */
    private String llmErrorMessage(Throwable ex, LLMMessage placeholder) {
        if (LLMNetworkRetry.isRetryable(ex)) {
            String text = placeholder == null ? null : placeholder.getMessage();
            if (StringUtil.isBlank(text)
                    || Objects.equals(text, ShellI18nHelper.thinkingPlaceholder())) {
                return ShellI18nHelper.streamRetryFailed();
            }
            return ShellI18nHelper.streamInterrupted();
        }
        String message = ex == null ? null : ex.getMessage();
        return StringUtil.isBlank(message) ? I18nHelper.unknown() : message;
    }

    /**
     * 获取agent事件文本
     *
     * @param event 事件
     * @return 结果字符串
     */
    private String agentEventText(LLMAgentEvent event) {
        return switch (event.type()) {
            case PLANNING -> ShellI18nHelper.shellLlmAgentPlanning();
            case STEP_STARTED -> String.format(Locale.ROOT,
                    ShellI18nHelper.shellLlmAgentStep(),
                    event.stepIndex() + 1, event.totalSteps(), event.objective());
            case STEP_COMPLETED -> String.format(Locale.ROOT,
                    ShellI18nHelper.shellLlmAgentStepCompleted(),
                    event.stepIndex() + 1, event.totalSteps());
            case SYNTHESIZING -> ShellI18nHelper.shellLlmAgentSynthesizing();
            case COMPLETED -> ShellI18nHelper.thinkingPlaceholder();
        };
    }

    /**
     * 执行completeStreaming请求处理
     *
     * @param request 请求
     * @param placeholder 参数
     * @param response 响应
     */
    private void completeStreamingRequest(LLMRequest request, LLMMessage placeholder, ChatResponse response) {
        try {
            if (!this.isRequestActive(request)) {
                return;
            }
            this.completeRequestUsage(request, response);
            placeholder.finishThinking();
            this.view.flushMessageUpdates();
            String finalText = LLMResponseUtil.finalText(response);
            String mergedThinking = LLMResponseUtil.mergeThinking(
                    placeholder.getThinking(), LLMResponseUtil.finalThinking(response));
            if (!Objects.equals(mergedThinking, placeholder.getThinking())) {
                this.view.replaceThinking(placeholder, mergedThinking);
            }
            if (finalText != null) {
                this.view.replaceMessage(placeholder, finalText);
            } else {
                String partialText = placeholder.getMessage();
                if (StringUtil.isBlank(partialText)
                        || Objects.equals(partialText, ShellI18nHelper.thinkingPlaceholder())) {
                    this.view.replaceMessage(placeholder, "");
                    this.view.addErrorMessage(ShellI18nHelper.emptyResponse(), placeholder.getSessionTabId());
                }
            }
            // 流式阶段结束后切回富文本视图，保留最终内容的选择、复制与折叠能力
            placeholder.endStreaming();
            if (LLMResponseUtil.outputTruncated(response)) {
                this.view.addErrorMessage(ShellI18nHelper.outputTruncated(), placeholder.getSessionTabId());
            }
        } finally {
            this.finishRequest(request, true);
        }
    }

    /**
     * 判断是否为请求Active
     *
     * @param request 请求
     * @return 是否满足条件
     */
    private boolean isRequestActive(LLMRequest request) {
        return request != null
                && request == this.activeRequest
                && !request.cancelled.get()
                && !request.finished.get();
    }

    /**
     * 停止当前请求
     */
    private void stopCurrentRequest() {
        LLMRequest request = this.activeRequest;
        if (request == null || !request.cancelled.compareAndSet(false, true)) {
            this.view.setBusy(false);
            return;
        }
        // 解除可能正在等待用户回答的 ask_user 工具，避免后台线程悬挂。
        LLMAskUserBridge.get().cancelAll();
        ThreadUtil.interrupt(request.thread);
        this.markStoppedPlaceholder(request.placeholder);
        this.finishRequest(request, true);
    }

    /**
     * 执行markStoppedPlaceholder处理
     *
     * @param message 消息
     */
    private void markStoppedPlaceholder(LLMMessage message) {
        if (message == null) {
            return;
        }
        message.finishThinking();
        this.view.flushMessageUpdates();
        String text = message.getMessage();
        if (StringUtil.isBlank(text) || Objects.equals(text, ShellI18nHelper.thinkingPlaceholder())) {
            this.view.replaceMessage(message, I18nHelper.stopped());
        }
    }

    /**
     * 清空Placeholder
     *
     * @param request 请求
     */
    private void clearPlaceholder(LLMRequest request) {
        if (request == null) {
            return;
        }
        LLMMessage placeholder = request.placeholder;
        request.placeholder = null;
        if (placeholder != null) {
            this.view.replaceMessage(placeholder, "");
        }
    }

    /**
     * 判断指定会话是否仍为当前打开的会话。
     *
     * @param sessionId 会话标识
     * @return 结果
     */
    private boolean isCurrentSession(String sessionId) {
        return sessionId != null && this.currentSession != null
                && Objects.equals(sessionId, this.currentSession.getUid());
    }

    /**
     * 请求结束后按阈值检查是否需要压缩历史上下文。
     *
     * <p>摘要是模型调用，必须在后台线程执行；本方法只在 JavaFX 线程抓取历史快照。</p>
     *
     * @param request 请求
     */
    private void maybeCompactContext(LLMRequest request) {
        LLMCompactionConfig config = LLMCompactionConfig.DEFAULT;
        if (!config.isEnabled() || request == null || request.provider == null) {
            return;
        }
        String sessionId = this.currentSession == null
                ? null : this.currentSession.getUid();
        if (sessionId == null) {
            return;
        }
        List<ChatMessage> history = new ArrayList<>();
        List<String> messageIds = new ArrayList<>();
        for (LLMMessage item : this.view.getMessages()) {
            if (item == null || item.isError() || item.isAskUser() || item.isSystem()) {
                continue;
            }
            String text = item.getMessage();
            if (StringUtil.isBlank(text)) {
                continue;
            }
            history.add(item.isUser() ? UserMessage.from(text) : AiMessage.from(text));
            messageIds.add(item.getMessageId());
        }
        if (history.isEmpty()
                || !config.shouldCompact(LLMContextCompactor.estimate(history),
                        request.contextTokenBudget)) {
            return;
        }
        int summaryTokens = Math.min(config.summaryMaxTokens(), 1024);
        ChatModel summaryModel = LLMUtil.createChatModel(request.provider,
                request.model, LLMThinkingLevel.OFF, summaryTokens,
                Duration.ofSeconds(30));
        // 记录的提示消息由 FX 线程创建并持有，后台回调只负责标记其生命周期。
        final LLMMessage[] noticeHolder = new LLMMessage[1];
        LLMCompactionService.get().updateAsync(sessionId, history, messageIds,
                request.contextTokenBudget, config, new LLMModelSummarizer(summaryModel),
                state -> this.saveCurrentSession(),
                () -> FXUtil.runLater(() -> {
                    if (!this.isCurrentSession(sessionId) || noticeHolder[0] != null) {
                        return;
                    }
                    noticeHolder[0] = this.view.addSystemMessage(
                            LLMMessage.CONTEXT_COMPACTING, false);
                }),
                adopted -> FXUtil.runLater(() -> {
                    LLMMessage notice = noticeHolder[0];
                    if (notice == null) {
                        return;
                    }
                    if (this.isCurrentSession(sessionId)) {
                        if (adopted) {
                            // 压缩完成是会话事件，落库后重开仍可见。
                            notice.setSystemPersistent(true);
                            this.view.replaceMessage(notice, LLMMessage.CONTEXT_COMPACTED);
                        } else {
                            this.view.removeSystemMessage(notice);
                        }
                    }
                    this.saveCurrentSession();
                }));
    }

    /**
     * 执行finish请求处理
     *
     * @param request 请求
     * @param save 保存
     */
    private void finishRequest(LLMRequest request, boolean save) {
        if (request == null) {
            return;
        }
        // 兜底结束流式状态：错误、停止、重试放弃等路径都必须退出轻量流式视图
        LLMMessage streamingPlaceholder = request.placeholder;
        if (streamingPlaceholder != null) {
            streamingPlaceholder.endStreaming();
        }
        if (request.finished.compareAndSet(false, true)) {
            if (this.activeRequest == request) {
                this.activeRequest = null;
            }
            this.applyRequestUsage(request);
            this.view.setBusy(false);
            if (save) {
                this.maybeCompactContext(request);
                this.saveCurrentSession();
            }
        }
        this.closeRequestResourcesIfDone(request);
    }

    /**
     * 执行complete请求Usage处理
     *
     * @param request 请求
     * @param response 响应
     */
    private void completeRequestUsage(LLMRequest request, ChatResponse response) {
        if (request != null) {
            request.usageTracker.complete(
                    response == null ? null : response.tokenUsage(),
                    requestDurationMillis(request));
        }
    }

    /**
     * 应用请求Usage
     *
     * @param request 请求
     */
    private void applyRequestUsage(LLMRequest request) {
        if (request == null || !request.usageApplied.compareAndSet(false, true)) {
            return;
        }
        LLMTokenUsageStats stats = request.usageTracker.snapshot(
                requestDurationMillis(request));
        LLMSession session = this.currentSession;
        if (session != null && Objects.equals(session.getUid(), request.sessionId)) {
            session.setTokenUsageStats(stats);
            this.view.setTokenUsageStats(stats);
        }
    }

    /**
     * 获取请求时长Millis
     *
     * @param request 请求
     * @return 处理结果
     */
    private static long requestDurationMillis(LLMRequest request) {
        return request.startedAtMillis <= 0
                ? LLMTokenUsageStats.UNKNOWN
                : Math.max(0, System.currentTimeMillis() - request.startedAtMillis);
    }

    /**
     * 关闭请求ResourcesIfDone
     *
     * @param request 请求
     */
    private void closeRequestResourcesIfDone(LLMRequest request) {
        if (request != null && request.finished.get() && !request.processing.get()) {
            this.closeRequestResources(request);
        }
    }

    /**
     * 关闭请求Resources
     *
     * @param request 请求
     */
    private synchronized void closeRequestResources(LLMRequest request) {
        List<LLMTools> requestTools = request.tools;
        request.tools = null;
        if (requestTools != null) {
            this.closeTools(requestTools);
        }
        LLMMcpToolSession mcpSession = request.mcpSession;
        request.mcpSession = null;
        if (mcpSession != null) {
            mcpSession.close();
        }
        LLMSkillSession skillSession = request.skillSession;
        request.skillSession = null;
        if (skillSession != null) {
            skillSession.close();
        }
    }

    /**
     * 关闭Tools
     *
     * @param tools 参数
     */
    private void closeTools(List<LLMTools> tools) {
        if (tools == null) {
            return;
        }
        for (LLMTools tool : tools) {
            try {
                tool.close();
            } catch (Exception ex) {
                JulLog.warn("close llm tools failed", ex);
            }
        }
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        if (this.getParent() instanceof ShellMainController mainController) {
            this.tabPane = mainController.getTabPane();
            this.init();
        }
    }

    @Override
    public void destroy() {
        LLMMcpToolSession.closeAllConnections();
        super.destroy();
    }

    /**
     * 初始化
     */
    private void init() {
        this.tabPane.getTabs().addListener((ListChangeListener<Tab>) c -> {
            if (!c.next()) {
                return;
            }
            this.syncingSessionState = true;
            try {
                if (c.wasAdded() || c.wasReplaced()) {
                    for (Tab tab : c.getAddedSubList()) {
                        if (tab instanceof LLMTabCapability capability) {
                            this.addSessionTab(capability);
                        }
                    }
                }
                if (c.wasRemoved() || c.wasReplaced()) {
                    for (Tab tab : c.getRemoved()) {
                        if (tab instanceof LLMTabCapability capability) {
                            this.view.getSessionTabComboBox().removeTab(capability.getTabId());
                            if (this.currentSession != null && Objects.equals(this.currentSession.getSessionTabId(), capability.getTabId())) {
                                this.view.getSessionTabComboBox().clearSelection();
                            }
                        }
                    }
                }
            } finally {
                this.syncingSessionState = false;
            }
        });
        this.syncingSessionState = true;
        try {
            for (Tab tab : this.tabPane.getTabs()) {
                if (tab instanceof LLMTabCapability capability) {
                    this.addSessionTab(capability);
                }
            }
            this.selectCurrentMainTab();
        } finally {
            this.syncingSessionState = false;
        }
        this.loadInitialSession();
    }

    /**
     * 添加会话Tab
     *
     * @param capability 参数
     */
    private void addSessionTab(LLMTabCapability capability) {
        LLMSessionTab sessionTab = new LLMSessionTab();
        sessionTab.setId(capability.getTabId());
        sessionTab.setName(capability.getTabName());
        sessionTab.setToolsFunc(capability.getToolsFunc());
        this.copySessionContext(capability, sessionTab);
        this.view.getSessionTabComboBox().addItem(sessionTab);
    }

    /**
     * 查询当前MainTab
     */
    private void selectCurrentMainTab() {
        if (this.tabPane == null) {
            return;
        }
        Tab selected = this.tabPane.getSelectionModel().getSelectedItem();
        if (selected instanceof LLMTabCapability capability) {
            this.view.getSessionTabComboBox().selectTab(capability.getTabId());
        } else if (this.view.getSessionTabComboBox().getSelectedIndex() < 0
                && !this.view.getSessionTabComboBox().isItemEmpty()) {
            this.view.getSessionTabComboBox().selectFirst();
        }
    }

    /**
     * 加载Initial会话
     */
    private void loadInitialSession() {
        try {
            List<LLMSession> sessions = this.sessionStore.loadRecent();
            if (!sessions.isEmpty()) {
                this.restoreSession(sessions.getFirst());
                return;
            }
        } catch (Exception ex) {
            JulLog.error("load llm sessions error", ex);
        }
        this.createNewSession(false);
    }

    /**
     * 创建New会话
     */
    private void createNewSession() {
        this.createNewSession(true);
    }

    /**
     * 创建New会话
     *
     * @param flushCurrent flush当前
     */
    private void createNewSession(boolean flushCurrent) {
        if (flushCurrent) {
            this.saveCurrentSession();
        }
        this.syncingSessionState = true;
        try {
            this.currentSession = LLMSessionUtil.newSession(this.resolveNewSessionTab());
            LLMCompactionService.get().clear(this.currentSession.getUid());
            this.view.clearMessages();
            this.view.setTokenUsageStats(this.currentSession.getTokenUsageStats());
            this.initLLM();
        } finally {
            this.syncingSessionState = false;
        }
    }

    /**
     * 解析New会话Tab
     *
     * @return 处理结果
     */
    private LLMSessionTab resolveNewSessionTab() {
        if (this.tabPane != null) {
            Tab selected = this.tabPane.getSelectionModel().getSelectedItem();
            if (selected instanceof LLMTabCapability capability) {
                LLMSessionTab sessionTab = this.view.findSessionTab(capability.getTabId());
                if (sessionTab == null) {
                    sessionTab = new LLMSessionTab(capability.getTabId(), capability.getTabName());
                    sessionTab.setToolsFunc(capability.getToolsFunc());
                }
                this.copySessionContext(capability, sessionTab);
                this.view.setBoundTab(sessionTab);
                return sessionTab;
            }
        }
        return this.view.getSelectedSession();
    }

    /**
     * 恢复会话
     *
     * @param session 会话
     */
    private void restoreSession(LLMSession session) {
        if (session == null) {
            return;
        }
        this.saveCurrentSession();
        this.syncingSessionState = true;
        try {
            this.currentSession = session;
            LLMCompactionService.get().load(session);
            this.view.setMessages(LLMSessionUtil.fromJson(session.getMessages()));
            this.view.setTokenUsageStats(session.getTokenUsageStats());
            LLMSessionTab sessionTab = this.view.findSessionTab(session.getSessionTabId());
            if (sessionTab == null) {
                this.view.clearSessionTab();
            } else {
                this.view.setBoundTab(sessionTab);
            }
            this.initLLM();
        } finally {
            this.syncingSessionState = false;
        }
    }

    /**
     * 更新当前会话Tab
     *
     * @param sessionTab 会话Tab
     */
    private void updateCurrentSessionTab(LLMSessionTab sessionTab) {
        if (this.currentSession == null) {
            return;
        }
        String tabId = sessionTab == null ? null : sessionTab.getId();
        String connectId = sessionTab == null ? null : sessionTab.getConnectId();
        if (Objects.equals(this.currentSession.getSessionTabId(), tabId)
                && Objects.equals(this.currentSession.getConnectId(), connectId)) {
            return;
        }
        this.currentSession.setSessionTabId(tabId);
        this.currentSession.setConnectId(connectId);
        this.saveCurrentSession();
    }

    /**
     * 判断是否reject会话ChangeDuring请求
     *
     * @return 是否满足条件
     */
    private boolean rejectSessionChangeDuringRequest() {
        if (this.activeRequest == null) {
            return false;
        }
        MessageBox.warn(ShellI18nHelper.shellLlmRequestInProgress(),
                this.getWindow());
        return true;
    }

    /**
     * 复制会话上下文
     *
     * @param capability 参数
     * @param sessionTab 会话Tab
     */
    private void copySessionContext(LLMTabCapability capability, LLMSessionTab sessionTab) {
        ShellConnect connect = capability instanceof ShellConnectTab connectTab
                ? connectTab.shellConnect()
                : null;
        sessionTab.setType(connect != null
                ? connect.getType()
                : capability.getClass().getSimpleName());
        sessionTab.setConnectId(connect == null ? null : connect.getId());
        sessionTab.setHost(connect == null ? null : connect.hostIp());
        int port = connect == null ? -1 : connect.hostPort();
        sessionTab.setPort(port <= 0 ? null : port);
        sessionTab.setUser(connect == null ? null : connect.getUser());
    }

    /**
     * 校验会话ForSend
     *
     * @return 是否满足条件
     */
    private boolean validateSessionForSend() {
        if (this.currentSession == null) {
            this.createNewSession(false);
        }
        //String tabId = this.currentSession.getSessionTabId();
        //if (tabId == null || this.tabPane == null) {
        //    return true;
        //}
        //for (Tab tab : this.tabPane.getTabs()) {
        //    if (tab instanceof LLMTabCapability capability && Objects.equals(tabId, capability.getTabId())) {
        //        return true;
        //    }
        //}
        //this.view.addErrorMessage(LLMSessionUtil.sessionExpired());
        //return false;
        return true;
    }

    /**
     * 校验请求ForSend
     *
     * @return 是否满足条件
     */
    private boolean validateRequestForSend() {
        if (!this.validateSessionForSend()) {
            return false;
        }
        LLMProvider provider = this.view.getSelectedProvider();
        if (provider == null) {
            return false;
        }
        String model = this.view.getSelectedModel();
        LLMModelCapability capability = this.view.getModelCapability();
        File file = this.view.getSelectedFile();
        if (file != null) {
            LLMFileContentType type = LLMFileContentUtil.contentType(file);
            if (!capability.supports(type)) {
                MessageBox.warn(String.format(Locale.ROOT,
                        I18nResourceBundle.i18nString(
                                "shell.llm.modelCapability.unsupportedAttachment"),
                        model, type.name()), this.getWindow());
                return false;
            }
        }
        LLMContextBudgetUtil.Result budget = LLMContextBudgetUtil.check(
                this.currentSession == null
                        ? LLMTokenUsageStats.EMPTY
                        : this.currentSession.getTokenUsageStats(),
                this.view.getMessages(),
                this.view.getInputArea().getTextTrim(),
                file,
                this.view.getLlmMaxOutputTokens(),
                capability);
        if (!budget.allowed()) {
            MessageBox.warn(String.format(Locale.ROOT,
                    I18nResourceBundle.i18nString(
                            "shell.llm.modelCapability.contextExceeded"),
                    LLMTokenUsageStats.formatTokens(budget.estimatedTokens()),
                    LLMTokenUsageStats.formatTokens(budget.limitTokens())),
                    this.getWindow());
            return false;
        }
        return true;
    }

    /**
     * 保存当前会话
     */
    private void saveCurrentSession() {
        // 请求进行中仅更新界面，避免持久化未完成的 LLM 消息；流式回调会高频触发这里，
        // 提前短路可避免每次 flush 都向 FX 队列投递一个很快被丢弃的保存任务。
        if (this.activeRequest != null) {
            return;
        }
        // 同一界面脉冲内的多次保存请求合并成一次完整快照
        if (!this.sessionSaveScheduled.compareAndSet(false, true)) {
            return;
        }
        FXUtil.runLater(() -> {
            this.sessionSaveScheduled.set(false);
            if (this.activeRequest != null) {
                return;
            }
            this.saveCurrentSessionNow();
        });
    }

    /**
     * 在 FX 线程执行当前会话快照保存。
     */
    private void saveCurrentSessionNow() {
        LLMSession session = this.currentSession;
        if (session == null) {
            return;
        }
        LLMSessionTab selectedTab = this.view.getSelectedSession();
        if (selectedTab != null && selectedTab.getId() != null) {
            if (!Objects.equals(session.getSessionTabId(), selectedTab.getId())) {
                session.setSessionTabId(selectedTab.getId());
            }
            if (!Objects.equals(session.getConnectId(), selectedTab.getConnectId())) {
                session.setConnectId(selectedTab.getConnectId());
            }
        }
        List<LLMMessage> messages = this.view.getMessages();
        session.setMessages(LLMSessionUtil.toJson(messages));
        session.setCompactionState(LLMCompactionService.get()
                .state(session.getUid()).toJson());
        session.touch();
        boolean empty = messages.isEmpty();
        LLMSession snapshot = LLMSessionUtil.snapshot(session);
        long saveVersion = this.sessionSaveVersion.incrementAndGet();
        TaskManager.cancel(this.sessionSaveTask);
        this.sessionSaveTask = TaskManager.startAsync(() -> {
            synchronized (this.sessionSaveLock) {
                if (saveVersion != this.sessionSaveVersion.get()) {
                    return;
                }
                if (empty && !this.sessionStore.exist(snapshot.getUid())) {
                    return;
                }
                if (!this.sessionStore.save(snapshot)) {
                    JulLog.error("save llm session fail: " + snapshot.getUid());
                }
            }
        });
    }

    /**
     * 执行sync当前会话AfterHistory处理
     */
    private void syncCurrentSessionAfterHistory() {
        if (this.currentSession == null) {
            return;
        }
        LLMSession stored = this.sessionStore.selectOne(this.currentSession.getUid());
        if (stored == null) {
            TaskManager.cancel(this.sessionSaveTask);
            this.currentSession = null;
            this.createNewSession(false);
            return;
        }
        this.currentSession.setTitle(stored.getTitle());
        this.currentSession.setConnectId(stored.getConnectId());
        this.currentSession.setCreateTime(stored.getCreateTime());
        this.currentSession.setUpdateTime(stored.getUpdateTime());
        this.currentSession.setTokenUsageStats(stored.getTokenUsageStats());
        this.view.setTokenUsageStats(this.currentSession.getTokenUsageStats());
    }
}
