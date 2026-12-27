package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.llm.LLMAttachmentCache;
import cn.oyzh.easyshell.llm.LLMDurationUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMFileContentUtil;
import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.model.LLMModelContextWindowUtil;
import cn.oyzh.easyshell.llm.model.LLMModelOutputTokenUtil;
import cn.oyzh.easyshell.llm.token.LLMTokenUsageStats;
import cn.oyzh.easyshell.llm.provider.LLMProvider;
import cn.oyzh.easyshell.llm.prompt.LLMPrompt;
import cn.oyzh.easyshell.llm.LLMRequestTimeout;
import cn.oyzh.easyshell.llm.LLMSendHandler;
import cn.oyzh.easyshell.llm.agent.LLMAgentConcurrency;
import cn.oyzh.easyshell.llm.agent.LLMAgentFailurePolicy;
import cn.oyzh.easyshell.llm.agent.LLMAgentMode;
import cn.oyzh.easyshell.llm.agent.LLMAgentOrchestrationMode;
import cn.oyzh.easyshell.llm.agent.LLMAgentStepLimit;
import cn.oyzh.easyshell.llm.capability.LLMModelCapability;
import cn.oyzh.easyshell.llm.capability.LLMModelCapabilityResolver;
import cn.oyzh.easyshell.llm.session.LLMSessionTab;
import cn.oyzh.easyshell.llm.skill.LLMSkillScriptMode;
import cn.oyzh.easyshell.llm.LLMThinkingLevel;
import cn.oyzh.easyshell.llm.model.LLMModelChoice;
import cn.oyzh.easyshell.llm.tool.LLMToolAccessMode;
import cn.oyzh.easyshell.llm.tool.LLMAskUserBridge;
import cn.oyzh.easyshell.llm.tool.LLMAskUserRequest;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.store.llm.LLMCustomModelStore;
import cn.oyzh.easyshell.store.llm.LLMProviderStore;
import cn.oyzh.easyshell.store.llm.LLMPromptStore;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.editor.incubator.EditorSkin;
import cn.oyzh.fx.editor.incubator.EditorSyntaxDecorator;
import cn.oyzh.fx.editor.incubator.control.LLMEditor;
import cn.oyzh.fx.plus.gui.svg.glyph.SettingSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.StopSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.file.FileSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.llm.SendSVGGlyph;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.controls.pane.FXStackPane;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import dev.langchain4j.model.output.TokenUsage;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Node;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DataFormat;
import javafx.scene.input.InputMethodEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * LLMView 类。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMView extends FXSplitPane {

    private static final double SELECTOR_LABEL_WIDTH = 40;

    private static final double SELECTOR_WIDTH = 180;

    private static final String EXECUTION_MODE_TOOLTIP = "llm.executionMode.tooltip";

    private static final String TOOL_ACCESS_MODE_TOOLTIP = "llm.toolAccessMode.tooltip";

    /**
     * 输入框内附件文件名的柔和蓝底高亮，与消息区 .llm-bubble-attachment 标签同色系。
     * 去掉图标后附件块只剩文件名，背景需要足够清晰才能与普通正文区分，
     * 因此不透明度略高于消息区标签的 0.30。
     */
    private static final Color ATTACHMENT_HIGHLIGHT_COLOR = Color.web("#5B8FF9", 0.45);

    private final LLMListView messageListView = new LLMListView();

    /** 消息区容器：只承载消息列表，询问面板作为浮层叠加，不改变原有布局 */
    private final AnchorPane messageArea = new AnchorPane();

    /** 当前显示的询问浮层；完成后立即移除，不再作为独立消息留在列表里 */
    private LLMAskUserCard askUserCard;

    /** 浮层滚动容器：内容较高时可滚动，避免被输入区遮挡 */
    private ScrollPane askUserOverlay;

    /** 兜底轮询：处理超时、外部取消等非本卡片触发的结束 */
    private final Timeline askUserWatcher = new Timeline(
            new KeyFrame(Duration.millis(200), event -> this.checkAskUserDone()));

    /**
     * 输入编辑器
     */
    private final Editor inputArea = new LLMEditor() {
        @Override
        public void paste() {
            if (!LLMView.this.pasteAttachment()) {
                super.paste();
            }
        }

        @Override
        public void paste(DataFormat format) {
            if (!LLMView.this.pasteAttachment()) {
                super.paste(format);
            }
        }

        @Override
        public List<? extends MenuItem> getMenuItems() {
            List<? extends MenuItem> items = super.getMenuItems();
            if (LLMAttachmentCache.hasAttachment(Clipboard.getSystemClipboard())) {
                for (MenuItem item : items) {
                    if (I18nHelper.paste().equals(item.getText())) {
                        item.setDisable(false);
                    }
                }
            }
            return items;
        }
    };

    /**
     * 输入占位提示，编辑器本身不支持提示文本，这里用浮层实现
     */
    private final FXLabel inputPrompt = new FXLabel();

    private final LLMProviderComboBox providerComboBox = new LLMProviderComboBox();

    private final FXComboBox<LLMModelChoice> modelComboBox = new FXComboBox<>();

    private final LLMThinkingLevelComboBox thinkingLevelComboBox = new LLMThinkingLevelComboBox();

    private final LLMSessionTabComboBox sessionTabComboBox = new LLMSessionTabComboBox();

    private final FXButton sendButton = new FXButton();

    private final FXLabel taskStatusLabel = new FXLabel();

    private final SendSVGGlyph sendGlyph = new SendSVGGlyph();

    private final StopSVGGlyph stopGlyph = new StopSVGGlyph();

    private final Tooltip sendButtonTooltip = new Tooltip();

    private final FXButton attachButton = new FXButton();

    private final FXButton settingsButton = new FXButton();

    private final LLMContextUsageIndicator contextUsageIndicator =
            new LLMContextUsageIndicator();

    private final StackPane contextUsageSlot =
            new StackPane(this.contextUsageIndicator);

    /** 附件悬浮预览弹层（仅图片缩略图） */
    private final Popup attachmentPreview = new Popup();

    private final ImageView attachmentPreviewImage = new ImageView();

    /** 延迟隐藏预览，避免鼠标移出附件文本时闪退 */
    private final PauseTransition attachmentHideDelay = new PauseTransition(Duration.millis(200));

    /** 输入法静默后统一校验附件结构，避开皮肤处理 IME 事件的关键区间 */
    private final PauseTransition imeSettle = new PauseTransition(Duration.millis(250));

    private final FXHBox attachmentBar = new FXHBox();

    private final ShellSetting setting = ShellSettingStore.SETTING;

    private final ShellSettingStore settingStore = ShellSettingStore.INSTANCE;

    private LLMSendHandler sendHandler;

    private Runnable stopHandler;

    private BooleanSupplier sendValidator;

    /** 已校验附件池：token 序号到文件的映射，同名附件多次粘贴也能分别定位 */
    private final Map<Integer, File> attachmentFiles = new LinkedHashMap<>();

    /** 附件 token 序号，递增生成以保证每次粘贴唯一 */
    private int attachmentSeq;

    /** 附件文本原子化保护的重入标记 */
    private boolean guardingAttachmentText;

    private boolean guardingAttachmentCaret;

    /**
     * 输入法组合输入中。rich-text 皮肤在 IME 事件里会用 TextPos 反复 replaceText，
     * 期间若因为附件结构校验回滚文本，会打断皮肤的 IME 状态（ime 被重入置空），
     * 触发 RichTextAreaSkin 与 Markers 的空指针。因此组合期间暂缓附件回滚，
     * 待输入结束后再统一校验。
     */
    private boolean composingIme;

    /** 最近一次结构完整的编辑器文本，输入法破坏边界时作为回滚目标 */
    private String lastWellFormedText = "";

    /** 待发送附件（从编辑器文本中的 token 派生，供旧调用方读取） */
    private final List<File> selectedFiles = new ArrayList<>();

    private volatile boolean busy;

    private Timeline taskTimeline;

    private boolean taskEverStarted;

    private long taskStartedAt;

    private long lastTaskDuration;

    private boolean updatingModels;

    private LLMTokenUsageStats tokenUsageStats = LLMTokenUsageStats.EMPTY;

    private LLMModelContextWindowUtil.ContextWindow contextWindowOverride;

    private LLMModelCapability modelCapability = new LLMModelCapability();

    /**
     * 构造LLMView实例
     */
    public LLMView() {
        this.getStyleClass().add("llm-view");
        this.askUserWatcher.setCycleCount(Animation.INDEFINITE);
        // 输入法停止输入后再恢复附件保护并校验结构，期间不打断皮肤 IME 事件处理
        this.imeSettle.setOnFinished(event -> this.finishImeComposing());
        FXVBox composer = this.buildComposer();
        this.buildResizableLayout(composer);
        this.initSelectors();
        this.updateSendState();
        // 注册“询问用户”工具界面的呈现器：把请求渲染为消息区上的浮层（运行在 FX 线程）。
        LLMAskUserBridge.get().setPresenter(this::showAskUserCard);
        FXUtil.runLater(this.inputArea::requestFocus);
    }

    /**
     * 显示“询问用户”浮层：底部吸附、与消息区等宽，不再作为独立消息进入列表。
     * 本方法运行于 JavaFX 线程（由桥接器投递）。
     *
     * @param request 询问请求
     */
    private void showAskUserCard(LLMAskUserRequest request) {
        if (request == null || request.isDone()) {
            return;
        }
        this.hideAskUserCard();

        LLMAskUserCard card = new LLMAskUserCard(request);
        card.setFillWidth(true);
        card.setMaxWidth(Double.MAX_VALUE);
        card.setDoneHandler(this::hideAskUserCard);

        ScrollPane overlay = new ScrollPane(card);
        overlay.getStyleClass().add("llm-ask-scroll");
        overlay.setFitToWidth(true);
        overlay.maxHeightProperty().bind(
                Bindings.max(this.messageArea.heightProperty().subtract(12), 200));
        AnchorPane.setLeftAnchor(overlay, 0.0);
        AnchorPane.setRightAnchor(overlay, 0.0);
        AnchorPane.setBottomAnchor(overlay, 0.0);

        this.askUserCard = card;
        this.askUserOverlay = overlay;
        this.messageArea.getChildren().add(overlay);
        this.messageListView.scrollToBottom();
        this.askUserWatcher.playFromStart();
    }

    /** 移除询问浮层；用户选择/跳过或超时后调用，避免留下独立消息。 */
    private void hideAskUserCard() {
        this.askUserWatcher.stop();
        if (this.askUserOverlay != null) {
            this.askUserOverlay.maxHeightProperty().unbind();
            this.messageArea.getChildren().remove(this.askUserOverlay);
            this.askUserOverlay = null;
        }
        this.askUserCard = null;
        this.messageListView.scrollToBottom();
    }

    /** 兜底检查：外部取消或工具超时结束时也要收起浮层。 */
    private void checkAskUserDone() {
        if (this.askUserCard != null
                && this.askUserCard.getRequest() != null
                && this.askUserCard.getRequest().isDone()) {
            this.hideAskUserCard();
        }
    }

    @Override
    public void initNode() {
        this.loadStyle();
        this.getStyleClass().add("llm-layout");
        this.setOrientation(Orientation.VERTICAL);
        this.setShowDivider(true);
        super.initNode();
    }

    /**
     * 构建Composer
     *
     * @return 处理结果
     */
    private FXVBox buildComposer() {
        FXVBox composer = new FXVBox();
        composer.getStyleClass().add("llm-composer");
        composer.setSpacing(4);
        composer.setPadding(new Insets(4, 14, 6, 14));

        // 第一行仅保留会话、附件按钮与用量环；附件标签不再占用输入框上方空间
        this.attachmentBar.getStyleClass().add("llm-attachment-bar");
        this.attachmentBar.setAlignment(Pos.CENTER_LEFT);
        this.attachmentBar.setSpacing(6);
        Region attachmentSpacer = new Region();
        FXHBox.setHgrow(attachmentSpacer, Priority.ALWAYS);
        this.attachmentBar.addChild(
                this.labeledCombo(I18nHelper.session(), this.sessionTabComboBox),
                this.buildAttachButton(),
                attachmentSpacer,
                this.contextUsageSlot
        );
        this.attachmentBar.setVisible(true);
        this.attachmentBar.setManaged(true);
        composer.getChildren().add(this.attachmentBar);

        // 输入编辑器：使用聊天高亮格式，突出网址、文件路径、IP、命令等运维信息
        this.inputArea.getStyleClass().add("llm-input");
        this.inputArea.hideLineNum();
        this.inputArea.setWrapText(true);
        this.inputArea.setHighlightCurrentParagraph(false);
        // 聊天输入不需要自动补全成对符号，避免输入 < ( " 等符号时被自动补全
        this.inputArea.setAutoPairEnabled(false);
        // 用编辑器高亮给附件文本着色：零宽边界包裹的文件名显示为强调色，与普通正文区分
        this.setupAttachmentHighlight();
        this.inputArea.setContentPadding(new Insets(6, 10, 6, 10));
        this.inputArea.setMaxWidth(Double.MAX_VALUE);
        this.inputArea.setMaxHeight(Double.MAX_VALUE);
        this.inputArea.textProperty().addListener((observable, oldValue, newValue) -> {
            // 占位提示只跟随是否为空，先于附件/输入法保护更新，保证一输入就立即消失
            this.updateInputPrompt(newValue);
            // 程序性改写（插入/删除/回滚 token）不再二次触发保护，避免递归
            if (this.guardingAttachmentText) {
                return;
            }
            // 输入法组合期间皮肤会用 TextPos 反复 replaceText，此处若回滚会打断其 IME 状态，
            // 导致 RichTextAreaSkin / Markers 空指针。组合结束后统一校验（见 finishImeComposing）。
            if (this.composingIme) {
                return;
            }
            if (!LLMAttachmentToken.isWellFormed(newValue)) {
                // 附件边界被误编辑破坏，回滚到上一个完整文本
                this.restoreWellFormedText(oldValue);
                return;
            }
            this.rememberWellFormedText(newValue);
            this.syncSelectedFilesFromText();
            this.updateSendState();
        });
        // 输入法事件期间置组合标记，并在静默后统一做附件结构校验，避免打断皮肤 IME 状态。
        // 仅组合中（composed 非空）或本次提交有内容时才进入保护，避免普通英文输入误触发。
        this.inputArea.addEventFilter(InputMethodEvent.INPUT_METHOD_TEXT_CHANGED, event -> {
            boolean active = !event.getComposed().isEmpty()
                    || event.getCommitted() != null && !event.getCommitted().isEmpty();
            if (!active) {
                return;
            }
            // 输入法组合中的拼音/候选也算已有输入，立即隐藏占位，避免与组合文本重叠
            this.inputPrompt.setVisible(false);
            this.composingIme = true;
            this.imeSettle.playFromStart();
        });
        // 光标落入附件内部时按移动方向推到对应边界，保证附件是不可拆分的整体。
        // 编辑器重建 selection 时 newPos 可能短暂为 null，需防御，否则 charIndex 空指针。
        this.inputArea.caretPositionProperty().addListener((observable, oldPos, newPos) -> {
            if (newPos == null) {
                return;
            }
            int oldIndex = oldPos == null ? newPos.charIndex() : oldPos.charIndex();
            this.guardAttachmentCaret(oldIndex, newPos.charIndex());
        });
        this.inputArea.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (this.isPasteShortcut(event) && this.pasteAttachment()) {
                event.consume();
                return;
            }
            // 左右方向键：一次跨过整个附件，而不是被附件边界挡住
            if (this.handleAttachmentCaretMove(event)) {
                event.consume();
                return;
            }
            // 退格/删除：若触及附件边界则整块删除
            if (this.handleAttachmentDeletion(event)) {
                event.consume();
                return;
            }
            // 富文本编辑器的输入映射只注册了无修饰键的 Enter，Shift+Enter 不会触发换行，需要手动插入换行
            if (event.getCode() == KeyCode.ENTER && event.isShiftDown()
                    && !event.isControlDown() && !event.isAltDown() && !event.isMetaDown()) {
                this.inputArea.insertLineBreak();
                event.consume();
                return;
            }
            if (event.getCode() != KeyCode.ENTER
                    || event.isShiftDown() || event.isControlDown()
                    || event.isAltDown() || event.isMetaDown()) {
                return;
            }
            this.sendMessage();
            event.consume();
        });
        // 占位提示，编辑器本身不支持提示文本，这里用浮层实现
        this.inputPrompt.setText(ShellI18nHelper.shellLlmInputPlaceholder());
        this.inputPrompt.getStyleClass().add("llm-input-prompt");
        this.inputPrompt.setMouseTransparent(true);
        this.inputPrompt.setWrapText(true);
        this.inputPrompt.setMaxWidth(Double.MAX_VALUE);
        this.inputPrompt.setAlignment(Pos.TOP_LEFT);
        StackPane.setAlignment(this.inputPrompt, Pos.TOP_LEFT);
        StackPane.setMargin(this.inputPrompt, new Insets(7, 12, 0, 12));
        FXStackPane inputWrapper = new FXStackPane();
        inputWrapper.getChildren().addAll(this.inputArea, this.inputPrompt);
        inputWrapper.setMinHeight(0);
        FXVBox.setVgrow(inputWrapper, Priority.ALWAYS);
        composer.addChild(inputWrapper);

        this.buildAttachmentPreview();
        // 附件是编辑器里的文本标记，鼠标悬浮时用字符索引定位并显示缩略图
        this.inputArea.addEventFilter(MouseEvent.MOUSE_MOVED, this::handleInputMouseMoved);
        this.inputArea.addEventFilter(MouseEvent.MOUSE_EXITED, event -> this.hideAttachmentPreview());
        // 点击附件标记时用系统默认程序打开本地文件
        this.inputArea.addEventFilter(MouseEvent.MOUSE_CLICKED, this::handleInputMouseClicked);

        FXHBox toolbar = new FXHBox();
        toolbar.getStyleClass().add("llm-toolbar");
        toolbar.setAlignment(Pos.CENTER_LEFT);
        toolbar.setSpacing(8);

        Region spacer = new Region();
        FXHBox.setHgrow(spacer, Priority.ALWAYS);

        this.contextUsageSlot.getStyleClass().add("llm-context-usage-slot");
        this.contextUsageSlot.setMinSize(36, 36);
        this.contextUsageSlot.setPrefSize(36, 36);
        this.contextUsageSlot.setMaxSize(36, 36);
        FXHBox.setHgrow(this.contextUsageSlot, Priority.NEVER);

        this.taskStatusLabel.getStyleClass().add("llm-task-status");
        this.taskStatusLabel.setAlignment(Pos.CENTER_RIGHT);
        // 最小宽度必须为 0：首次发送后任务状态标签才显示，固定最小宽度会把工具栏最小宽度
        // 顶出默认聊天分栏宽度，外层 SplitPane 会把聊天面板自动往左撑宽。
        // 用首选宽度预留位置，窄面板时允许被压缩，不参与撑大面板。
        this.taskStatusLabel.setMinWidth(0);
        this.taskStatusLabel.setPrefWidth(120);
        this.taskStatusLabel.setVisible(false);
        this.taskStatusLabel.setManaged(false);

        toolbar.addChild(
                this.labeledCombo(I18nHelper.model(), this.modelComboBox),
                this.buildSettingsButton(),
                spacer,
                this.taskStatusLabel,
                this.buildSendButton()
        );
        composer.addChild(toolbar);
        return composer;
    }

    /**
     * 配置附件文本高亮：零宽边界包裹的文件名以柔和灰底显示，与普通正文区分。
     */
    private void setupAttachmentHighlight() {
        // 高亮色需等编辑器皮肤/装饰器就绪后再设（initEditor 在控件加入场景时执行）
        this.inputArea.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                if (this.inputArea.getSyntaxDecorator() instanceof EditorSyntaxDecorator decorator) {
                    decorator.setHighlightColor(ATTACHMENT_HIGHLIGHT_COLOR);
                    // 重新触发一次高亮，使新颜色立即生效
                    String pattern = this.inputArea.getHighlight();
                    this.inputArea.setHighlight(null);
                    this.inputArea.setHighlight(pattern);
                }
            }
        });
        this.inputArea.setHighlightRegex(true);
        this.inputArea.setHighlight(LLMAttachmentToken.HIGHLIGHT_PATTERN);
    }

    /**
     * 构建附件悬浮预览弹层：仅完整显示图片缩略图，不显示文件名。
     */
    private void buildAttachmentPreview() {
        this.attachmentPreview.setAutoHide(true);
        this.attachmentPreview.setHideOnEscape(true);
        // 自动隐藏时不要吞掉鼠标事件，否则图片缩略图层弹出后首次点击附件无反应
        this.attachmentPreview.setConsumeAutoHidingEvents(false);
        this.attachmentPreviewImage.setPreserveRatio(true);
        this.attachmentPreviewImage.setFitWidth(LLMAttachmentThumbnail.MAX_WIDTH);
        this.attachmentPreviewImage.setFitHeight(LLMAttachmentThumbnail.MAX_HEIGHT);
        this.attachmentPreviewImage.getStyleClass().add("llm-attachment-preview-image");
        FXVBox card = new FXVBox(0);
        card.getStyleClass().add("llm-attachment-preview-card");
        card.getChildren().add(this.attachmentPreviewImage);
        // 鼠标进入弹层取消隐藏，离开则延迟隐藏
        card.setOnMouseEntered(event -> this.attachmentHideDelay.stop());
        card.setOnMouseExited(event -> this.attachmentHideDelay.playFromStart());
        this.attachmentHideDelay.setOnFinished(event -> this.attachmentPreview.hide());
        this.attachmentPreview.getContent().add(card);
    }

    /**
     * 编辑器内鼠标移动处理：把鼠标位置换算成字符索引，若落在图片附件标记上则显示缩略图。
     */
    private void handleInputMouseMoved(MouseEvent event) {
        LLMAttachmentToken.Span span = this.attachmentSpanAt(event);
        if (span == null) {
            this.attachmentHideDelay.playFromStart();
            return;
        }
        File file = this.findAttachmentById(span.id());
        if (file == null || !LLMAttachmentThumbnail.isImage(file)) {
            this.hideAttachmentPreview();
            return;
        }
        this.attachmentHideDelay.stop();
        this.showAttachmentPreview(file, event.getScreenX() + 14, event.getScreenY() + 12);
    }

    /**
     * 编辑器内鼠标点击处理：命中附件标记时用系统默认程序打开本地文件。
     * 点击非附件区域不做处理，保持编辑器正常的光标定位行为。
     */
    private void handleInputMouseClicked(MouseEvent event) {
        // MOUSE_CLICKED 阶段 isPrimaryButtonDown() 已随释放变为 false，
        // 必须按 getButton() 判断；否则输入区附件永远无法打开。
        if (event.getButton() != MouseButton.PRIMARY || event.getClickCount() != 1) {
            return;
        }
        LLMAttachmentToken.Span span = this.attachmentSpanAt(event);
        if (span == null) {
            return;
        }
        File file = this.findAttachmentById(span.id());
        if (file == null) {
            return;
        }
        this.hideAttachmentPreview();
        this.openAttachmentFile(file);
        // 已处理，避免编辑器继续把点击当作普通光标定位
        event.consume();
    }

    /**
     * 在应用内查看输入框附件的本地文件。
     *
     * <p>优先使用聊天文件查看器（不依赖系统扩展名关联程序）；查看器自身异常时回退到系统默认程序。</p>
     */
    private void openAttachmentFile(File file) {
        File target = file;
        if (target == null || !target.isFile()) {
            target = file == null ? null : LLMAttachmentCache.findCached(file.getName());
        }
        if (target == null || !target.isFile()) {
            return;
        }
        try {
            ShellViewFactory.llmFileView(target, this.getWindow());
        } catch (Exception ex) {
            JulLog.error("view llm attachment failed, fallback to system open", ex);
            try {
                FXUtil.open(target);
            } catch (Exception fallback) {
                MessageBox.warn(fallback.getMessage(), this.getWindow());
            }
        }
    }

    /**
     * 把编辑器内的鼠标事件位置换算为附件标记区间。
     */
    private LLMAttachmentToken.Span attachmentSpanAt(MouseEvent event) {
        if (!(this.inputArea.getSkin() instanceof EditorSkin editorSkin)) {
            return null;
        }
        com.sun.jfx.incubator.scene.control.richtext.VFlow vflow = editorSkin.getVFlow();
        if (vflow == null) {
            return null;
        }
        Point2D local = vflow.sceneToLocal(event.getSceneX(), event.getSceneY());
        jfx.incubator.scene.control.richtext.TextPos textPos =
                vflow.getTextPosLocal(local.getX(), local.getY());
        if (textPos == null) {
            return null;
        }
        return LLMAttachmentToken.spanAt(
                LLMAttachmentToken.parse(this.inputArea.getText()), textPos.charIndex());
    }

    /**
     * 按 token 序号查找待发送附件。
     */
    private File findAttachmentById(int id) {
        return this.attachmentFiles.get(id);
    }

    /**
     * 显示附件悬浮预览，定位到鼠标附近。
     */
    private void showAttachmentPreview(File file, double screenX, double screenY) {
        Image thumbnail = LLMAttachmentThumbnail.load(file);
        if (thumbnail == null) {
            this.hideAttachmentPreview();
            return;
        }
        this.attachmentPreviewImage.setImage(thumbnail);
        this.attachmentPreviewImage.setVisible(true);
        this.attachmentPreviewImage.setManaged(true);
        Window window = this.inputArea.getScene() == null
                ? null : this.inputArea.getScene().getWindow();
        if (window == null) {
            return;
        }
        this.attachmentPreview.show(window, screenX, screenY);
    }

    /**
     * 隐藏附件悬浮预览。
     */
    private void hideAttachmentPreview() {
        this.attachmentHideDelay.stop();
        this.attachmentPreview.hide();
    }

    /**
     * 构建ResizableLayout
     *
     * @param composer 参数
     */
    private void buildResizableLayout(FXVBox composer) {
        AnchorPane.setTopAnchor(this.messageListView, 0.0);
        AnchorPane.setRightAnchor(this.messageListView, 0.0);
        AnchorPane.setBottomAnchor(this.messageListView, 0.0);
        AnchorPane.setLeftAnchor(this.messageListView, 0.0);
        this.messageArea.getChildren().add(this.messageListView);
        this.getItems().addAll(this.messageArea, composer);
        this.setDividerPositions(0.7, 0.3);
        composer.setMinHeight(132);
        this.messageListView.setMinHeight(250);
        this.messageArea.setMinHeight(250);
    }

    /**
     * 获取labeledCombo
     *
     * @param <T> 泛型类型
     * @param labelText label文本
     * @param comboBox comboBox
     * @return 处理结果
     */
    private <T> FXHBox labeledCombo(String labelText, FXComboBox<T> comboBox) {
        FXLabel label = new FXLabel(labelText);
        label.getStyleClass().add("llm-field-label");
        label.setMinWidth(SELECTOR_LABEL_WIDTH);
        label.setPrefWidth(SELECTOR_LABEL_WIDTH);
        label.setMaxWidth(SELECTOR_LABEL_WIDTH);
        comboBox.getStyleClass().add("llm-combo");
        comboBox.setMinWidth(SELECTOR_WIDTH);
        comboBox.setPrefWidth(SELECTOR_WIDTH);
        comboBox.setMaxWidth(SELECTOR_WIDTH);
        FXHBox box = new FXHBox(label, comboBox);
        box.setAlignment(Pos.CENTER_LEFT);
        box.setSpacing(3);
        box.setMinWidth(SELECTOR_LABEL_WIDTH + SELECTOR_WIDTH + 3);
        FXHBox.setHgrow(box, Priority.NEVER);
        return box;
    }

    /**
     * 构建AttachButton
     *
     * @return 处理结果
     */
    private FXButton buildAttachButton() {
        FileSVGGlyph glyph = new FileSVGGlyph();
        this.attachButton.setGraphic(glyph);
        this.attachButton.getStyleClass().add("llm-file-button");
        this.attachButton.setTooltip(new Tooltip(I18nHelper.pleaseSelectFile()));
        this.attachButton.setOnAction(event -> this.chooseFile());
        return this.attachButton;
    }

    /**
     * 构建SendButton
     *
     * @return 处理结果
     */
    private FXButton buildSendButton() {
        this.sendGlyph.setColor(Color.WHITE);
        this.stopGlyph.setColor(Color.WHITE);
        this.sendButton.setGraphic(this.sendGlyph);
        this.sendButtonTooltip.setText(I18nHelper.send());
        this.sendButton.setTooltip(this.sendButtonTooltip);
        this.sendButton.getStyleClass().add("llm-send-button");
        this.sendButton.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        this.sendButton.setOnAction(event -> {
            if (this.busy) {
                if (this.stopHandler != null) {
                    this.stopHandler.run();
                } else {
                    this.setBusy(false);
                }
            } else {
                this.sendMessage();
            }
        });
        return this.sendButton;
    }

    /**
     * 构建SettingsButton
     *
     * @return 处理结果
     */
    private FXButton buildSettingsButton() {
        SettingSVGGlyph glyph = new SettingSVGGlyph();
        this.settingsButton.setGraphic(glyph);
        this.settingsButton.getStyleClass().add("llm-settings-button");
        this.settingsButton.setTooltip(new Tooltip(I18nHelper.setting()));
        this.settingsButton.setOnAction(event -> this.showSettingsMenu());
        return this.settingsButton;
    }

    /**
     * 执行showSettingsMenu处理
     */
    private void showSettingsMenu() {
        ContextMenu menu = new ContextMenu();
        Menu skillScriptModeMenu = this.buildSkillScriptModeMenu();
        Menu thinkingMenu = this.buildThinkingMenu();
        Menu executionModeMenu = this.buildExecutionModeMenu();
        Menu toolAccessModeMenu = this.buildToolAccessModeMenu();
        skillScriptModeMenu.setDisable(!this.modelCapability.isTools());
        thinkingMenu.setDisable(!this.modelCapability.isThinking());
        executionModeMenu.setDisable(!this.modelCapability.isTools());
        toolAccessModeMenu.setDisable(!this.modelCapability.isTools());
        menu.getItems().addAll(
                this.buildProviderMenu(),
                this.buildPromptMenu(),
                skillScriptModeMenu,
                this.buildContextWindowMenu(),
                // 输出Token与输入Token相邻展示，绑定当前模型能力参数
                this.buildMaxOutputTokensMenu(),
                this.buildModelCapabilityMenu(),
                thinkingMenu,
                this.buildThinkingProcessMenu(),
                this.buildAgentModeMenu(),
                this.buildAgentOrchestrationMenu(),
                this.buildAgentConcurrencyMenu(),
                this.buildAgentMaxStepsMenu(),
                this.buildAgentFailurePolicyMenu(),
                executionModeMenu,
                toolAccessModeMenu,
                this.buildStreamingMenu(),
                this.buildTimeoutMenu(),
                this.buildMessageLimitMenu()
                // 旧实现：最大输出Token菜单位于消息上限后，已前移至输入Token下方
                // , this.buildMaxOutputTokensMenu()
        );
        menu.show(this.settingsButton, Side.TOP, 0, -4);
    }

    /**
     * 构建上下文窗口Menu
     *
     * @return 处理结果
     */
    private Menu buildContextWindowMenu() {
        LLMModelChoice choice = this.modelComboBox.getValue();
        Menu menu = new Menu(I18nResourceBundle.i18nString(
                "shell.llm.modelCapability.context"));
        if (choice == null || (!choice.isCustom() && this.getSelectedProvider() == null)) {
            MenuItem unavailable = new MenuItem(
                    ShellI18nHelper.shellLlmModelCapabilityUnavailable());
            unavailable.setDisable(true);
            menu.getItems().add(unavailable);
            return menu;
        }
        boolean readOnly = choice.isCustom();
        ToggleGroup contextGroup = new ToggleGroup();
        for (Integer tokens : LLMModelContextWindowUtil.OPTIONS) {
            RadioMenuItem item = new RadioMenuItem(
                    LLMModelContextWindowUtil.label(tokens));
            item.setToggleGroup(contextGroup);
            item.setSelected(tokens == this.modelCapability.getContextWindowTokens());
            item.setDisable(readOnly);
            item.setOnAction(event -> this.updateModelCapability(
                    capability -> capability.setContextWindowTokens(tokens)));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 构建模型CapabilityMenu
     *
     * @return 处理结果
     */
    private Menu buildModelCapabilityMenu() {
        LLMModelChoice choice = this.modelComboBox.getValue();
        Menu menu = new Menu(ShellI18nHelper.shellLlmModelCapability());
        if (choice == null || (!choice.isCustom() && this.getSelectedProvider() == null)) {
            MenuItem unavailable = new MenuItem(
                    ShellI18nHelper.shellLlmModelCapabilityUnavailable());
            unavailable.setDisable(true);
            menu.getItems().add(unavailable);
            return menu;
        }
        boolean readOnly = choice.isCustom();
        menu.getItems().add(this.capabilityItem("tools",
                this.modelCapability.isTools(), readOnly, LLMModelCapability::setTools));
        menu.getItems().add(this.capabilityItem("image",
                this.modelCapability.isImage(), readOnly, LLMModelCapability::setImage));
        menu.getItems().add(this.capabilityItem("pdf",
                this.modelCapability.isPdf(), readOnly, LLMModelCapability::setPdf));
        menu.getItems().add(this.capabilityItem("audio",
                this.modelCapability.isAudio(), readOnly, LLMModelCapability::setAudio));
        menu.getItems().add(this.capabilityItem("video",
                this.modelCapability.isVideo(), readOnly, LLMModelCapability::setVideo));
        menu.getItems().add(this.capabilityItem("thinking",
                this.modelCapability.isThinking(), readOnly, LLMModelCapability::setThinking));
        return menu;
    }

    /**
     * 获取capabilityItem
     *
     * @param key 键
     * @param selected 参数
     * @param disabled 参数
     * @param setter 参数
     * @return 处理结果
     */
    private CheckMenuItem capabilityItem(String key,
                                         boolean selected,
                                         boolean disabled,
                                         CapabilitySetter setter) {
        CheckMenuItem item = new CheckMenuItem(I18nResourceBundle.i18nString(
                "shell.llm.modelCapability." + key));
        item.setSelected(selected);
        item.setDisable(disabled);
        item.setOnAction(event -> this.updateModelCapability(
                capability -> setter.set(capability, item.isSelected())));
        return item;
    }

    /**
     * 更新模型Capability
     *
     * @param updater 参数
     */
    private void updateModelCapability(Consumer<LLMModelCapability> updater) {
        LLMProvider provider = this.getSelectedProvider();
        LLMModelChoice choice = this.modelComboBox.getValue();
        if (provider == null || choice == null || choice.isCustom() || updater == null) {
            return;
        }
        String model = choice.getModelId();
        LLMModelCapability capability = this.modelCapability.copy();
        updater.accept(capability);
        if (LLMModelCapabilityResolver.save(provider, model, capability)) {
            this.modelCapability = capability;
            this.refreshModelCapabilities();
            this.refreshContextUsage();
        }
    }

    /**
     * 构建ProviderMenu
     *
     * @return 处理结果
     */
    private Menu buildProviderMenu() {
        Menu menu = new Menu(I18nHelper.provider());
        List<LLMProvider> providers = LLMProviderStore.INSTANCE.selectList();
        if (providers.isEmpty()) {
            MenuItem emptyItem = new MenuItem(I18nHelper.none());
            emptyItem.setDisable(true);
            menu.getItems().add(emptyItem);
            return menu;
        }
        ToggleGroup group = new ToggleGroup();
        for (LLMProvider provider : providers) {
            RadioMenuItem item = new RadioMenuItem(provider.getName());
            item.setToggleGroup(group);
            item.setSelected(provider.isActive());
            item.setOnAction(event -> {
                LLMProviderStore.INSTANCE.activate(provider);
                this.refreshProviders();
            });
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 构建PromptMenu
     *
     * @return 处理结果
     */
    private Menu buildPromptMenu() {
        Menu menu = new Menu(ShellI18nHelper.shellLlmPrompt());
        ToggleGroup group = new ToggleGroup();
        String selectedUid = this.setting.getLlmPromptUid();
        List<LLMPrompt> prompts;
        try {
            prompts = LLMPromptStore.INSTANCE.selectList();
        } catch (Exception ex) {
            JulLog.warn("load llm prompts failed", ex);
            prompts = List.of();
        }

        RadioMenuItem noneItem = new RadioMenuItem(I18nHelper.none());
        noneItem.setToggleGroup(group);
        noneItem.setSelected(selectedUid == null);
        noneItem.setOnAction(event -> this.setPromptUid(null));
        menu.getItems().add(noneItem);

        boolean selectedFound = false;
        if (prompts != null) {
            for (LLMPrompt prompt : prompts) {
                if (prompt == null || StringUtil.isBlank(prompt.getUid())
                        || StringUtil.isBlank(prompt.getName())) {
                    continue;
                }
                RadioMenuItem item = new RadioMenuItem(prompt.getName());
                item.setToggleGroup(group);
                boolean selected = Objects.equals(selectedUid, prompt.getUid());
                item.setSelected(selected);
                selectedFound = selectedFound || selected;
                item.setOnAction(event -> this.setPromptUid(prompt.getUid()));
                menu.getItems().add(item);
            }
        }
        if (!selectedFound) {
            noneItem.setSelected(true);
        }
        return menu;
    }

    /**
     * 构建SkillScript模式Menu
     *
     * @return 处理结果
     */
    private Menu buildSkillScriptModeMenu() {
        LLMSkillScriptMode selected = this.getSelectedSkillScriptMode();
        Menu menu = new Menu(I18nResourceBundle.i18nString(
                "shell.llm.skill.scriptMode"));
        ToggleGroup group = new ToggleGroup();
        for (LLMSkillScriptMode mode : LLMSkillScriptMode.values()) {
            RadioMenuItem item = new RadioMenuItem(this.getSkillScriptModeName(mode));
            item.setToggleGroup(group);
            item.setSelected(mode == selected);
            item.setOnAction(event -> this.setSkillScriptMode(mode));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 获取SkillScript模式名称
     *
     * @param mode 模式
     * @return 获取到的SkillScript模式名称
     */
    private String getSkillScriptModeName(LLMSkillScriptMode mode) {
        return switch (mode) {
            case NONE -> ShellI18nHelper.shellLlmSkillScriptModeNone();
            case SAFE -> ShellI18nHelper.shellLlmSkillScriptModeSafe();
            case UNSAFE -> ShellI18nHelper.shellLlmSkillScriptModeUnsafe();
        };
    }

    /**
     * 构建ThinkingMenu
     *
     * @return 处理结果
     */
    private Menu buildThinkingMenu() {
        LLMThinkingLevel selected = this.getSelectedThinkingLevel();
        Menu menu = new Menu(I18nHelper.thinkingIntensity());
        ToggleGroup group = new ToggleGroup();
        for (LLMThinkingLevel level : LLMThinkingLevel.values()) {
            RadioMenuItem item = new RadioMenuItem(LLMThinkingLevelComboBox.getDisplayName(level));
            item.setToggleGroup(group);
            item.setSelected(level == selected);
            item.setOnAction(event -> this.setThinkingLevel(level));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 构建ThinkingProcessMenu
     *
     * @return 处理结果
     */
    private Menu buildThinkingProcessMenu() {
        boolean visible = this.setting.isLlmShowThinking();
        Menu menu = new Menu(ShellI18nHelper.shellLlmThinkingProcess());
        ToggleGroup group = new ToggleGroup();
        RadioMenuItem showItem = new RadioMenuItem(
                ShellI18nHelper.shellLlmThinkingProcessShow());
        showItem.setToggleGroup(group);
        showItem.setSelected(visible);
        showItem.setOnAction(event -> this.setShowThinking(true));
        RadioMenuItem hideItem = new RadioMenuItem(
                ShellI18nHelper.shellLlmThinkingProcessHide());
        hideItem.setToggleGroup(group);
        hideItem.setSelected(!visible);
        hideItem.setOnAction(event -> this.setShowThinking(false));
        menu.getItems().addAll(showItem, hideItem);
        return menu;
    }

    /**
     * 构建Agent模式Menu
     *
     * @return 处理结果
     */
    private Menu buildAgentModeMenu() {
        LLMAgentMode selected = this.getSelectedAgentMode();
        Menu menu = new Menu(ShellI18nHelper.shellLlmAgentMode());
        ToggleGroup group = new ToggleGroup();
        for (LLMAgentMode mode : LLMAgentMode.values()) {
            RadioMenuItem item = new RadioMenuItem(this.getAgentModeName(mode));
            item.setToggleGroup(group);
            item.setSelected(mode == selected);
            item.setOnAction(event -> this.setAgentMode(mode));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 获取Agent模式名称
     *
     * @param mode 模式
     * @return 获取到的Agent模式名称
     */
    private String getAgentModeName(LLMAgentMode mode) {
        return switch (mode) {
            case MULTI -> ShellI18nHelper.shellLlmAgentModeMulti();
            case SINGLE -> ShellI18nHelper.shellLlmAgentModeSingle();
        };
    }

    /**
     * 构建AgentOrchestrationMenu
     *
     * @return 处理结果
     */
    private Menu buildAgentOrchestrationMenu() {
        LLMAgentOrchestrationMode selected = this.getSelectedOrchestrationMode();
        Menu menu = new Menu(ShellI18nHelper.shellLlmAgentOrchestration());
        menu.setDisable(!this.isMultiAgentConfigurationEnabled());
        ToggleGroup group = new ToggleGroup();
        for (LLMAgentOrchestrationMode mode : LLMAgentOrchestrationMode.values()) {
            RadioMenuItem item = new RadioMenuItem(this.getOrchestrationModeName(mode));
            item.setToggleGroup(group);
            item.setSelected(mode == selected);
            item.setOnAction(event -> this.setOrchestrationMode(mode));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 获取Orchestration模式名称
     *
     * @param mode 模式
     * @return 获取到的Orchestration模式名称
     */
    private String getOrchestrationModeName(LLMAgentOrchestrationMode mode) {
        return mode.getDisplayName();
    }

    /**
     * 构建AgentConcurrencyMenu
     *
     * @return 处理结果
     */
    private Menu buildAgentConcurrencyMenu() {
        int selected = this.setting.getLlmAgentMaxConcurrency();
        Menu menu = new Menu(ShellI18nHelper.shellLlmAgentMaxConcurrency());
        menu.setDisable(!this.isMultiAgentConfigurationEnabled());
        ToggleGroup group = new ToggleGroup();
        for (Integer value : LLMAgentConcurrency.FIXED_OPTIONS) {
            RadioMenuItem item = new RadioMenuItem(String.valueOf(value));
            item.setToggleGroup(group);
            item.setSelected(value == selected);
            item.setOnAction(event -> this.setAgentMaxConcurrency(value));
            menu.getItems().add(item);
        }
        RadioMenuItem physical = new RadioMenuItem(
                ShellI18nHelper.shellLlmAgentMaxConcurrencyPhysical());
        physical.setToggleGroup(group);
        physical.setSelected(selected == LLMAgentConcurrency.PHYSICAL_CORES);
        physical.setOnAction(event -> this.setAgentMaxConcurrency(LLMAgentConcurrency.PHYSICAL_CORES));
        RadioMenuItem unlimited = new RadioMenuItem(
                ShellI18nHelper.shellLlmAgentMaxConcurrencyUnlimited());
        unlimited.setToggleGroup(group);
        unlimited.setSelected(selected == LLMAgentConcurrency.UNLIMITED);
        unlimited.setOnAction(event -> this.setAgentMaxConcurrency(LLMAgentConcurrency.UNLIMITED));
        menu.getItems().addAll(physical, unlimited);
        return menu;
    }

    /**
     * 构建AgentFailurePolicyMenu
     *
     * @return 处理结果
     */
    private Menu buildAgentFailurePolicyMenu() {
        LLMAgentFailurePolicy selected = this.getSelectedAgentFailurePolicy();
        Menu menu = new Menu(ShellI18nHelper.shellLlmAgentFailurePolicy());
        menu.setDisable(!this.isMultiAgentConfigurationEnabled());
        ToggleGroup group = new ToggleGroup();
        for (LLMAgentFailurePolicy policy : LLMAgentFailurePolicy.values()) {
            RadioMenuItem item = new RadioMenuItem(this.getFailurePolicyName(policy));
            item.setToggleGroup(group);
            item.setSelected(policy == selected);
            item.setOnAction(event -> this.setAgentFailurePolicy(policy));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 构建Agent最大值StepsMenu
     *
     * @return 处理结果
     */
    private Menu buildAgentMaxStepsMenu() {
        int selected = this.setting.getLlmAgentMaxSteps();
        Menu menu = new Menu(ShellI18nHelper.shellLlmAgentMaxSteps());
        menu.setDisable(!this.isMultiAgentConfigurationEnabled());
        ToggleGroup group = new ToggleGroup();
        for (Integer value : LLMAgentStepLimit.OPTIONS) {
            RadioMenuItem item = new RadioMenuItem(String.valueOf(value));
            item.setToggleGroup(group);
            item.setSelected(value == selected);
            item.setOnAction(event -> this.setAgentMaxSteps(value));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 获取FailurePolicy名称
     *
     * @param policy 参数
     * @return 获取到的FailurePolicy名称
     */
    private String getFailurePolicyName(LLMAgentFailurePolicy policy) {
        return switch (policy) {
            case CONTINUE -> ShellI18nHelper.shellLlmAgentFailurePolicyContinue();
            case FAIL_FAST -> ShellI18nHelper.shellLlmAgentFailurePolicyFailFast();
            case RETRY -> ShellI18nHelper.shellLlmAgentFailurePolicyRetry();
        };
    }

    /**
     * 判断是否为MultiAgent配置Enabled
     *
     * @return 是否满足条件
     */
    private boolean isMultiAgentConfigurationEnabled() {
        return this.getSelectedAgentMode() == LLMAgentMode.MULTI;
    }

    /**
     * 构建Execution模式Menu
     *
     * @return 处理结果
     */
    private Menu buildExecutionModeMenu() {
        LLMExecutionMode selected = this.getSelectedExecutionMode();
        Menu menu = new Menu(ShellI18nHelper.shellLlmExecutionMode());
        ToggleGroup group = new ToggleGroup();
        for (LLMExecutionMode mode : LLMExecutionMode.values()) {
            RadioMenuItem item = new RadioMenuItem(this.getExecutionModeName(mode));
            item.setToggleGroup(group);
            item.setSelected(mode == selected);
            item.setOnAction(event -> this.setExecutionMode(mode));
            item.getProperties().put(EXECUTION_MODE_TOOLTIP, this.getExecutionModeDescription(mode));
            menu.getItems().add(item);
        }
        menu.setOnShown(event -> FXUtil.runLater(() -> {
            for (MenuItem item : menu.getItems()) {
                this.installMenuItemTooltip(item);
            }
        }));
        return menu;
    }

    /**
     * 构建ToolAccess模式Menu
     *
     * @return 处理结果
     */
    private Menu buildToolAccessModeMenu() {
        LLMToolAccessMode selected = this.getSelectedToolAccessMode();
        Menu menu = new Menu(ShellI18nHelper.shellLlmToolAccessMode());
        ToggleGroup group = new ToggleGroup();
        for (LLMToolAccessMode mode : LLMToolAccessMode.values()) {
            RadioMenuItem item = new RadioMenuItem(this.getToolAccessModeName(mode));
            item.setToggleGroup(group);
            item.setSelected(mode == selected);
            item.setOnAction(event -> this.setToolAccessMode(mode));
            item.getProperties().put(TOOL_ACCESS_MODE_TOOLTIP,
                    this.getToolAccessModeDescription(mode));
            menu.getItems().add(item);
        }
        menu.setOnShown(event -> FXUtil.runLater(() -> {
            for (MenuItem item : menu.getItems()) {
                this.installToolAccessModeTooltip(item);
            }
        }));
        return menu;
    }

    /**
     * 执行installToolAccess模式Tooltip处理
     *
     * @param item 参数
     */
    private void installToolAccessModeTooltip(MenuItem item) {
        Node node = item.getStyleableNode();
        Object text = item.getProperties().get(TOOL_ACCESS_MODE_TOOLTIP);
        if (node == null || !(text instanceof String tooltipText) || tooltipText.isBlank()) {
            return;
        }
        if (node.getProperties().containsKey(TOOL_ACCESS_MODE_TOOLTIP)) {
            return;
        }
        Tooltip tooltip = new Tooltip(tooltipText);
        tooltip.setWrapText(true);
        tooltip.setMaxWidth(380);
        tooltip.setShowDelay(Duration.millis(250));
        Tooltip.install(node, tooltip);
        node.getProperties().put(TOOL_ACCESS_MODE_TOOLTIP, tooltip);
    }

    /**
     * 执行installMenuItemTooltip处理
     *
     * @param item 参数
     */
    private void installMenuItemTooltip(MenuItem item) {
        Node node = item.getStyleableNode();
        Object text = item.getProperties().get(EXECUTION_MODE_TOOLTIP);
        if (node == null || !(text instanceof String tooltipText) || tooltipText.isBlank()) {
            return;
        }
        if (node.getProperties().containsKey(EXECUTION_MODE_TOOLTIP)) {
            return;
        }
        Tooltip tooltip = new Tooltip(tooltipText);
        tooltip.setWrapText(true);
        tooltip.setMaxWidth(360);
        tooltip.setShowDelay(Duration.millis(250));
        Tooltip.install(node, tooltip);
        node.getProperties().put(EXECUTION_MODE_TOOLTIP, tooltip);
    }

    /**
     * 获取Execution模式名称
     *
     * @param mode 模式
     * @return 获取到的Execution模式名称
     */
    private String getExecutionModeName(LLMExecutionMode mode) {
        return switch (mode) {
            case SUGGEST -> ShellI18nHelper.shellLlmExecutionModeSuggest();
            case APPROVE -> ShellI18nHelper.shellLlmExecutionModeApprove();
            case UNRESTRICTED -> ShellI18nHelper.shellLlmExecutionModeUnrestricted();
        };
    }

    /**
     * 获取Execution模式Description
     *
     * @param mode 模式
     * @return 获取到的Execution模式Description
     */
    private String getExecutionModeDescription(LLMExecutionMode mode) {
        return switch (mode) {
            case SUGGEST -> ShellI18nHelper.shellLlmExecutionModeSuggestDesc();
            case APPROVE -> ShellI18nHelper.shellLlmExecutionModeApproveDesc();
            case UNRESTRICTED -> ShellI18nHelper.shellLlmExecutionModeUnrestrictedDesc();
        };
    }

    /**
     * 获取ToolAccess模式名称
     *
     * @param mode 模式
     * @return 获取到的ToolAccess模式名称
     */
    private String getToolAccessModeName(LLMToolAccessMode mode) {
        return switch (mode) {
            case SESSION_WITH_LOCAL ->
                    ShellI18nHelper.shellLlmToolAccessModeSessionLocal();
            case SESSION_ONLY ->
                    ShellI18nHelper.shellLlmToolAccessModeSessionOnly();
            case COMPLETE ->
                    ShellI18nHelper.shellLlmToolAccessModeComplete();
        };
    }

    /**
     * 获取ToolAccess模式Description
     *
     * @param mode 模式
     * @return 获取到的ToolAccess模式Description
     */
    private String getToolAccessModeDescription(LLMToolAccessMode mode) {
        return switch (mode) {
            case SESSION_WITH_LOCAL ->
                    ShellI18nHelper.shellLlmToolAccessModeSessionLocalDesc();
            case SESSION_ONLY ->
                    ShellI18nHelper.shellLlmToolAccessModeSessionOnlyDesc();
            case COMPLETE ->
                    ShellI18nHelper.shellLlmToolAccessModeCompleteDesc();
        };
    }

    /**
     * 构建StreamingMenu
     *
     * @return 处理结果
     */
    private Menu buildStreamingMenu() {
        boolean streaming = this.isStreamingEnabled();
        Menu menu = new Menu(I18nHelper.streaming());
        ToggleGroup group = new ToggleGroup();
        RadioMenuItem enabledItem = new RadioMenuItem(I18nHelper.enable());
        enabledItem.setToggleGroup(group);
        enabledItem.setSelected(streaming);
        enabledItem.setOnAction(event -> this.setStreamingEnabled(true));
        RadioMenuItem disabledItem = new RadioMenuItem(I18nHelper.disable());
        disabledItem.setToggleGroup(group);
        disabledItem.setSelected(!streaming);
        disabledItem.setOnAction(event -> this.setStreamingEnabled(false));
        menu.getItems().addAll(enabledItem, disabledItem);
        return menu;
    }

    /**
     * 构建超时时间Menu
     *
     * @return 处理结果
     */
    private Menu buildTimeoutMenu() {
        LLMRequestTimeout selected = LLMRequestTimeout.fromMinutes(this.setting.getLlmTimeoutMinutes());
        Menu menu = new Menu(ShellI18nHelper.shellLlmTimeout());
        ToggleGroup group = new ToggleGroup();
        for (LLMRequestTimeout timeout : LLMRequestTimeout.values()) {
            RadioMenuItem item = new RadioMenuItem(this.getTimeoutName(timeout));
            item.setToggleGroup(group);
            item.setSelected(timeout == selected);
            item.setOnAction(event -> this.setLlmTimeout(timeout));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 获取超时时间名称
     *
     * @param timeout 超时时间
     * @return 获取到的超时时间名称
     */
    private String getTimeoutName(LLMRequestTimeout timeout) {
        if (timeout == LLMRequestTimeout.UNLIMITED) {
            return ShellI18nHelper.shellLlmTimeoutUnlimited();
        }
        return String.format(Locale.ROOT, ShellI18nHelper.shellLlmTimeoutMinutes(), timeout.getMinutes());
    }

    /**
     * LLM消息上限可选项
     */
    public static final List<Integer> LLM_MAX_MESSAGE_OPTIONS = List.of(10, 20, 50, 100);

    /**
     * 构建消息限制Menu
     *
     * @return 处理结果
     */
    private Menu buildMessageLimitMenu() {
        int selected = this.setting.getLlmMaxMessages();
        Menu menu = new Menu(ShellI18nHelper.shellLlmMessageLimit());
        ToggleGroup group = new ToggleGroup();
        for (Integer limit : LLM_MAX_MESSAGE_OPTIONS) {
            RadioMenuItem item = new RadioMenuItem(String.valueOf(limit));
            item.setToggleGroup(group);
            item.setSelected(limit == selected);
            item.setOnAction(event -> this.setLlmMaxMessages(limit));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * LLM单次响应最大输出Token可选项
     */
    // 旧实现：选项在本类内重复维护，现统一由 LLMModelOutputTokenUtil 提供
    // public static final List<Integer> LLM_MAX_OUTPUT_TOKEN_OPTIONS =
    //         List.of(2048, 4096, 8192, 16384, 32768, 65536, 131072);
    public static final List<Integer> LLM_MAX_OUTPUT_TOKEN_OPTIONS =
            LLMModelOutputTokenUtil.OPTIONS;

    /**
     * 构建最大值输出TokensMenu
     *
     * @return 处理结果
     */
    private Menu buildMaxOutputTokensMenu() {
        // 旧实现：全局设置中的输出Token与模型能力无关，选项直接显示原始数字且自定义模型下仍可修改
        // int selected = this.setting.getLlmMaxOutputTokens();
        // Menu menu = new Menu(ShellI18nHelper.shellLlmMaxOutputTokens());
        // ToggleGroup group = new ToggleGroup();
        // for (Integer limit : LLM_MAX_OUTPUT_TOKEN_OPTIONS) {
        //     RadioMenuItem item = new RadioMenuItem(String.valueOf(limit));
        //     item.setToggleGroup(group);
        //     item.setSelected(limit == selected);
        //     item.setOnAction(event -> this.setLlmMaxOutputTokens(limit));
        //     menu.getItems().add(item);
        // }
        // return menu;
        LLMModelChoice choice = this.modelComboBox.getValue();
        Menu menu = new Menu(I18nResourceBundle.i18nString(
                "shell.llm.maxOutputTokens"));
        if (choice == null || (!choice.isCustom() && this.getSelectedProvider() == null)) {
            MenuItem unavailable = new MenuItem(
                    ShellI18nHelper.shellLlmModelCapabilityUnavailable());
            unavailable.setDisable(true);
            menu.getItems().add(unavailable);
            return menu;
        }
        boolean readOnly = choice.isCustom();
        int selected = this.modelCapability.getMaxOutputTokens();
        ToggleGroup outputGroup = new ToggleGroup();
        for (Integer tokens : LLMModelOutputTokenUtil.OPTIONS) {
            RadioMenuItem item = new RadioMenuItem(
                    LLMModelOutputTokenUtil.label(tokens));
            item.setToggleGroup(outputGroup);
            item.setSelected(tokens == selected);
            item.setDisable(readOnly);
            item.setOnAction(event -> this.updateModelCapability(
                    capability -> capability.setMaxOutputTokens(tokens)));
            menu.getItems().add(item);
        }
        return menu;
    }

    /**
     * 初始化Selectors
     */
    private void initSelectors() {
        this.providerComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            this.syncProviderSetting(newValue);
            this.updateModels(newValue);
            this.refreshModelCapabilities();
            this.refreshContextUsage();
        });
        this.modelComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (!this.updatingModels && newValue != null) {
                this.persistModel(newValue.getKey());
            }
            this.refreshModelCapabilities();
            this.refreshContextUsage();
        });
        this.thinkingLevelComboBox.selectLevel(this.getSavedThinkingLevel());
        this.thinkingLevelComboBox.valueProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null) {
                this.setting.setLlmThinkingLevel(newValue.ordinal());
                this.settingStore.replace(this.setting);
            }
        });
        LLMProvider provider = this.providerComboBox.getSelectedProvider();
        this.syncProviderSetting(provider);
        this.updateModels(provider);
    }

    /**
     * 获取SavedThinking级别
     *
     * @return 获取到的SavedThinking级别
     */
    private LLMThinkingLevel getSavedThinkingLevel() {
        LLMThinkingLevel[] levels = LLMThinkingLevel.values();
        int ordinal = this.setting.getLlmThinkingLevel();
        if (ordinal < 0 || ordinal >= levels.length) {
            return LLMThinkingLevel.MEDIUM;
        }
        return levels[ordinal];
    }

    /**
     * 更新Models
     *
     * @param provider 参数
     */
    private void updateModels(LLMProvider provider) {
        List<LLMModelChoice> choices = new ArrayList<>();
        if (provider != null) {
            List<String> models = new ArrayList<>(provider.getModels());
            if (StringUtil.isNotBlank(provider.getDefaultModel())
                    && !models.contains(provider.getDefaultModel())) {
                models.addFirst(provider.getDefaultModel());
            }
            for (String model : models) {
                if (StringUtil.isNotBlank(model)) {
                    choices.add(LLMModelChoice.provider(model));
                }
            }
        }
        // 自定义模型与当前供应商模型共存，仅展示启用项
        LLMCustomModelStore.INSTANCE.selectEnabled()
                .forEach(model -> choices.add(LLMModelChoice.custom(model)));
        LLMModelChoice current = this.modelComboBox.getValue();
        LLMModelChoice target = this.findModelChoice(choices,
                current == null ? null : current.getKey());
        if (target == null) {
            target = this.findModelChoice(choices, this.setting.getLlmModel());
        }
        if (target == null && provider != null) {
            target = this.findModelChoice(choices, provider.getDefaultModel());
        }
        if (target == null && !choices.isEmpty()) {
            target = choices.getFirst();
        }
        this.updatingModels = true;
        try {
            this.modelComboBox.getItems().setAll(choices);
            this.modelComboBox.setValue(target);
        } finally {
            this.updatingModels = false;
        }
        if (target != null) {
            this.persistModel(target.getKey());
        }
    }

    /**
     * 查找模型Choice
     *
     * @param choices 参数
     * @param key 键
     * @return 处理结果
     */
    private LLMModelChoice findModelChoice(List<LLMModelChoice> choices, String key) {
        if (key == null) {
            return null;
        }
        for (LLMModelChoice choice : choices) {
            if (Objects.equals(choice.getKey(), key)) {
                return choice;
            }
        }
        return null;
    }

    /**
     * 执行persist模型处理
     *
     * @param modelKey 模型键
     */
    private void persistModel(String modelKey) {
        if (!Objects.equals(this.setting.getLlmModel(), modelKey)) {
            this.setting.setLlmModel(modelKey);
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 执行choose文件处理
     */
    private void chooseFile() {
        List<File> files = FXChooserHelper.chooseMultiple(
                I18nHelper.pleaseSelectFile(), List.of(), this.getWindow());
        if (files != null && !files.isEmpty()) {
            this.addSelectedFiles(files);
        }
    }

    /**
     * 判断是否为PasteShortcut
     *
     * @param event 事件
     * @return 是否满足条件
     */
    private boolean isPasteShortcut(KeyEvent event) {
        return event.getCode() == KeyCode.V && event.isShortcutDown()
                || event.getCode() == KeyCode.INSERT && event.isControlDown() && event.isShiftDown();
    }

    /**
     * 判断是否pasteAttachment
     *
     * @return 是否满足条件
     */
    private boolean pasteAttachment() {
        Clipboard clipboard = Clipboard.getSystemClipboard();
        // 文件/图片附件优先，保持原有文件管理器式粘贴行为
        if (LLMAttachmentCache.hasAttachment(clipboard)) {
            try {
                List<File> attachments = LLMAttachmentCache.fromClipboardFiles(clipboard);
                if (attachments.isEmpty()) {
                    return false;
                }
                this.addSelectedFiles(attachments);
                return true;
            } catch (Exception ex) {
                JulLog.error("cache pasted llm attachment failed", ex);
                MessageBox.warn(ex.getMessage(), this.getWindow());
                return true;
            }
        }
        // 无文件/图片时检查纯文本：超大文本不直接粘进输入框，改为生成临时附件
        return this.pasteLargeText(clipboard);
    }

    /**
     * 剪贴板为超大纯文本时，写入临时 txt 文件并作为附件插入，返回 true 表示已处理。
     * 普通文本返回 false，交由编辑器默认的 super.paste() 直接粘贴。
     */
    private boolean pasteLargeText(Clipboard clipboard) {
        if (clipboard == null) {
            return false;
        }
        String text;
        try {
            text = clipboard.getString();
        } catch (Exception ex) {
            // 某些平台在非文本格式下读取字符串会抛异常，按普通粘贴处理
            return false;
        }
        if (!LLMAttachmentCache.isLargeText(text)) {
            return false;
        }
        try {
            File cached = LLMAttachmentCache.cacheLargeText(text);
            this.addSelectedFiles(List.of(cached));
            return true;
        } catch (Exception ex) {
            JulLog.error("cache oversized pasted text failed", ex);
            MessageBox.warn(ex.getMessage(), this.getWindow());
            // 已判定为超大文本，即使缓存失败也阻止原文直接粘贴，避免卡死输入框
            return true;
        }
    }

    /**
     * 加载Style
     */
    private void loadStyle() {
        URL style = LLMView.class.getResource("/css/llm/llm-chat.css");
        if (style != null) {
            this.getStylesheets().add(style.toExternalForm());
        }
    }

    /**
     * 发送消息
     */
    public void sendMessage() {
        if (this.busy) {
            return;
        }
        if (this.sendValidator != null && !this.sendValidator.getAsBoolean()) {
            return;
        }
        String rawText = this.inputArea.getText();
        // 附件以文本标记混排在正文中，发送时解析标记并从正文移除。
        List<File> attachments = new ArrayList<>();
        for (LLMAttachmentToken.Span span : LLMAttachmentToken.parse(rawText)) {
            File file = this.findAttachmentById(span.id());
            if (file != null) {
                // 同名文件多次粘贴视为多个附件，不去重
                attachments.add(file);
            }
        }
        String text = LLMAttachmentToken.strip(rawText).trim();
        if (StringUtil.isBlank(text) && attachments.isEmpty()) {
            return;
        }
        // 用户主动发送新消息时恢复自动跟随，不能沿用上一次手动上翻产生的滚动锁。
        this.messageListView.scrollToBottom();
        LLMMessage message = this.addUserMessage(text, attachments, rawText);
        this.inputArea.clear();
        this.clearSelectedFiles();
        this.updateSendState();
        if (this.sendHandler != null) {
            this.sendHandler.send(message);
        }
    }

    /**
     * 更新Send状态
     */
    private void updateSendState() {
        String text = this.inputArea.getText();
        boolean hasText = StringUtil.isNotBlank(LLMAttachmentToken.strip(text));
        this.sendButton.setDisable(!this.busy && !hasText && this.selectedFiles.isEmpty());
        // 内容为空时显示占位提示
        this.updateInputPrompt(text);
    }

    /**
     * 根据输入文本更新占位提示可见性
     *
     * @param text 输入文本
     */
    private void updateInputPrompt(String text) {
        boolean visible = StringUtil.isEmpty(text);
        if (this.inputPrompt.isVisible() != visible) {
            this.inputPrompt.setVisible(visible);
        }
    }

    /**
     * 初始化全量消息，用于会话恢复
     *
     * @param messages 完整消息列表
     */
    public void setMessages(List<LLMMessage> messages) {
        this.messageListView.setMessages(messages);
        this.resetTaskStatus();
    }

    /**
     * 获取当前消息快照，用于会话持久化
     *
     * @return 当前消息列表
     */
    public List<LLMMessage> getMessages() {
        return this.messageListView.getMessages();
    }

    /**
     * 执行flush消息Updates处理
     */
    public void flushMessageUpdates() {
        this.messageListView.flushMessageUpdates();
    }

    /**
     * 判断是否为消息Empty
     *
     * @return 是否满足条件
     */
    public boolean isMessageEmpty() {
        return CollectionUtil.isEmpty(this.getMessages());
    }

    /**
     * 添加Assistant消息
     *
     * @param text 文本
     * @return 处理结果
     */
    public LLMMessage addAssistantMessage(String text) {
        return this.addAssistantMessage(text, this.getSelectedSessionTabId());
    }

    /**
     * 添加Assistant消息
     *
     * @param text 文本
     * @param sessionTabId 会话Tab标识
     * @return 处理结果
     */
    public LLMMessage addAssistantMessage(String text, String sessionTabId) {
        LLMMessage message = LLMMessage.llm(text);
        message.setModel(this.getSelectedModel());
        message.setSessionTabId(sessionTabId);
        this.messageListView.addMessage(message);
        return message;
    }

    /**
     * 添加用户消息
     *
     * @param text 文本
     * @return 处理结果
     */
    public LLMMessage addUserMessage(String text) {
        return this.addUserMessage(text, List.of());
    }

    /**
     * 添加用户消息
     *
     * @param text 文本
     * @param file 文件
     * @return 处理结果
     */
    public LLMMessage addUserMessage(String text, File file) {
        return this.addUserMessage(text, file == null ? List.of() : List.of(file));
    }

    /**
     * 添加带多个附件的用户消息。
     *
     * @param text 文本
     * @param files 附件列表
     * @return 处理结果
     */
    public LLMMessage addUserMessage(String text, List<File> files) {
        return this.addUserMessage(text, files, "");
    }

    /**
     * 添加带多个附件的用户消息，并保留正文与附件的原始混排顺序用于展示。
     *
     * @param text          剥离附件后的纯文本
     * @param files         附件列表
     * @param displayText   含附件 token 的展示原文
     * @return 用户消息
     */
    public LLMMessage addUserMessage(String text, List<File> files, String displayText) {
        LLMMessage message = LLMMessage.user(text, files, displayText);
        message.setSessionTabId(this.getSelectedSessionTabId());
        this.messageListView.addMessage(message);
        return message;
    }

    /**
     * 添加错误消息
     *
     * @param text 文本
     * @return 处理结果
     */
    public LLMMessage addErrorMessage(String text) {
        return this.addErrorMessage(text, this.getSelectedSessionTabId());
    }

    /**
     * 添加错误消息
     *
     * @param text 文本
     * @param sessionTabId 会话Tab标识
     * @return 处理结果
     */
    public LLMMessage addErrorMessage(String text, String sessionTabId) {
        LLMMessage message = LLMMessage.error(text);
        message.setSessionTabId(sessionTabId);
        this.messageListView.addMessage(message);
        return message;
    }

    /**
     * 添加系统提示消息（居中的会话事件提示，不进入模型上下文）。
     *
     * @param text       提示文本
     * @param persistent 是否写入会话历史
     * @return 系统消息
     */
    public LLMMessage addSystemMessage(String text, boolean persistent) {
        LLMMessage message = LLMMessage.system(text, persistent);
        message.setSessionTabId(this.getSelectedSessionTabId());
        this.messageListView.addMessage(message);
        return message;
    }

    /**
     * 移除系统提示消息。
     *
     * @param message 目标消息
     */
    public void removeSystemMessage(LLMMessage message) {
        this.messageListView.removeMessage(message);
    }

    /**
     * 追加消息
     *
     * @param message 消息
     * @param text 文本
     */
    public void appendMessage(LLMMessage message, String text) {
        this.messageListView.appendMessage(message, text);
    }

    /**
     * 追加Thinking
     *
     * @param message 消息
     * @param text 文本
     */
    public void appendThinking(LLMMessage message, String text) {
        this.messageListView.appendThinking(message, text);
    }

    /**
     * 覆盖已有消息内容，可用于将思考占位消息替换为真实回复
     *
     * @param message 目标消息
     * @param text    新内容
     */
    public void replaceMessage(LLMMessage message, String text) {
        this.messageListView.replaceMessage(message, text);
    }

    /**
     * 替换Thinking
     *
     * @param message 消息
     * @param text 文本
     */
    public void replaceThinking(LLMMessage message, String text) {
        this.messageListView.replaceThinking(message, text);
    }

    /**
     * 替换Agent跟踪信息
     *
     * @param message 消息
     * @param text 文本
     */
    public void replaceAgentTrace(LLMMessage message, String text) {
        this.messageListView.replaceAgentTrace(message, text);
    }

    /**
     * 清空Messages
     */
    public void clearMessages() {
        this.messageListView.clearMessages();
        this.resetTaskStatus();
    }

    /**
     * 设置上下文Usage
     *
     * @param usedTokens usedTokens
     * @param maxTokens 最大值Tokens
     */
    public void setContextUsage(long usedTokens, long maxTokens) {
        this.tokenUsageStats = new LLMTokenUsageStats(
                usedTokens, LLMTokenUsageStats.UNKNOWN, usedTokens,
                usedTokens, LLMTokenUsageStats.UNKNOWN, usedTokens,
                false, LLMTokenUsageStats.UNKNOWN);
        this.contextWindowOverride = new LLMModelContextWindowUtil.ContextWindow(
                maxTokens, false);
        this.refreshContextUsage();
    }

    /**
     * 设置上下文Usage
     *
     * @param ratio 比率
     */
    public void setContextUsage(double ratio) {
        this.tokenUsageStats = LLMTokenUsageStats.EMPTY;
        this.contextWindowOverride = ratio < 0
                ? LLMModelContextWindowUtil.ContextWindow.UNKNOWN
                : new LLMModelContextWindowUtil.ContextWindow(
                        100_000, false);
        if (ratio >= 0) {
            long used = Math.round(Math.max(0, Math.min(1, ratio)) * 100_000);
            this.tokenUsageStats = this.tokenUsageStats.record(
                    new TokenUsage((int) used, 0), 0);
        }
        this.refreshContextUsage();
    }

    /**
     * Updates real token usage and context occupancy for the current session.
     *
     * @param stats token usage statistics
     */
    public void setTokenUsageStats(LLMTokenUsageStats stats) {
        this.tokenUsageStats = stats == null ? LLMTokenUsageStats.EMPTY : stats;
        this.contextWindowOverride = null;
        this.refreshContextUsage();
    }

    /**
     * 获取上下文UsageIndicator
     *
     * @return 获取到的上下文UsageIndicator
     */
    public LLMContextUsageIndicator getContextUsageIndicator() {
        return this.contextUsageIndicator;
    }

    /**
     * 刷新上下文Usage
     */
    private void refreshContextUsage() {
        LLMModelContextWindowUtil.ContextWindow window = this.contextWindowOverride;
        if (window == null) {
            window = new LLMModelContextWindowUtil.ContextWindow(
                    this.modelCapability.getContextWindowTokens(), false);
        }
        LLMTokenUsageStats stats = this.tokenUsageStats;
        LLMModelContextWindowUtil.ContextWindow targetWindow = window;
        FXUtil.runLater(() -> this.contextUsageIndicator.update(stats, targetWindow));
    }

    /**
     * 刷新模型Capabilities
     */
    private void refreshModelCapabilities() {
        LLMModelChoice choice = this.modelComboBox.getValue();
        this.modelCapability = choice == null
                ? new LLMModelCapability()
                : choice.capability(this.getSelectedProvider());
        boolean thinking = this.modelCapability.isThinking();
        this.thinkingLevelComboBox.setDisable(!thinking);
        this.thinkingLevelComboBox.setTooltip(thinking ? null : new Tooltip(
                I18nResourceBundle.i18nString(
                        "shell.llm.modelCapability.thinkingDisabled")));
        String supported = LLMModelCapabilityResolver.attachmentSummary(
                this.modelCapability);
        this.attachButton.setTooltip(new Tooltip(String.format(Locale.ROOT,
                I18nResourceBundle.i18nString(
                        "shell.llm.modelCapability.attachmentHint"), supported)));
    }

    /**
     * 获取模型Capability
     *
     * @return 获取到的模型Capability
     */
    public LLMModelCapability getModelCapability() {
        return this.modelCapability.copy();
    }

    /**
     * 设置Busy
     *
     * @param busy 参数
     */
    public synchronized void setBusy(boolean busy) {
        boolean wasBusy = this.busy;
        if (busy && !wasBusy) {
            this.taskEverStarted = true;
            this.taskStartedAt = System.currentTimeMillis();
        } else if (!busy && wasBusy && this.taskEverStarted) {
            this.lastTaskDuration = Math.max(0, System.currentTimeMillis() - this.taskStartedAt);
        }
        this.busy = busy;
        FXUtil.runLater(() -> this.applyBusyState(busy));
    }

    /**
     * 应用Busy状态
     *
     * @param targetBusy 目标Busy
     */
    private void applyBusyState(boolean targetBusy) {
        this.sendButton.setGraphic(targetBusy ? this.stopGlyph : this.sendGlyph);
        this.sendButtonTooltip.setText(targetBusy ? I18nHelper.stop() : I18nHelper.send());
        this.sendButton.getStyleClass().removeAll("llm-send-button", "llm-stop-button");
        this.sendButton.getStyleClass().add(targetBusy ? "llm-stop-button" : "llm-send-button");
        if (targetBusy) {
            this.startTaskTimer();
        } else {
            this.stopTaskTimer();
            this.updateTaskStatus();
        }
        this.updateSendState();
    }

    /**
     * 启动任务Timer
     */
    private void startTaskTimer() {
        if (this.taskTimeline == null) {
            this.taskTimeline = new Timeline(new KeyFrame(Duration.seconds(1), event -> this.updateTaskStatus()));
            this.taskTimeline.setCycleCount(Animation.INDEFINITE);
        }
        this.updateTaskStatus();
        this.taskTimeline.playFromStart();
    }

    /**
     * 停止任务Timer
     */
    private void stopTaskTimer() {
        if (this.taskTimeline != null) {
            this.taskTimeline.stop();
        }
    }

    /**
     * 更新任务状态
     */
    private void updateTaskStatus() {
        if (!this.taskEverStarted) {
            this.taskStatusLabel.setText("");
            this.taskStatusLabel.getStyleClass().removeAll("llm-task-running", "llm-task-finished");
            this.taskStatusLabel.setVisible(false);
            this.taskStatusLabel.setManaged(false);
            return;
        }
        long duration = this.busy
                ? Math.max(0, System.currentTimeMillis() - this.taskStartedAt)
                : this.lastTaskDuration;
        String state = I18nResourceBundle.i18nString(
                this.busy ? "shell.llm.taskRunning" : "shell.llm.taskFinished");
        this.taskStatusLabel.getStyleClass().removeAll("llm-task-running", "llm-task-finished");
        this.taskStatusLabel.getStyleClass().add(this.busy ? "llm-task-running" : "llm-task-finished");
        this.taskStatusLabel.setText(state + " · " + LLMDurationUtil.format(duration));
        this.taskStatusLabel.setVisible(true);
        this.taskStatusLabel.setManaged(true);
    }

    /**
     * 重置任务状态
     */
    private synchronized void resetTaskStatus() {
        this.taskEverStarted = false;
        this.taskStartedAt = 0;
        this.lastTaskDuration = 0;
        FXUtil.runLater(() -> {
            this.stopTaskTimer();
            this.updateTaskStatus();
        });
    }

    /**
     * 判断是否为Busy
     *
     * @return 是否满足条件
     */
    public boolean isBusy() {
        return busy;
    }

    /**
     * 设置Send处理器
     *
     * @param sendHandler send处理器
     */
    public void setSendHandler(LLMSendHandler sendHandler) {
        this.sendHandler = sendHandler;
    }

    /**
     * 设置停止当前回复处理器
     *
     * @param stopHandler 停止处理器
     */
    public void setStopHandler(Runnable stopHandler) {
        this.stopHandler = stopHandler;
    }

    /**
     * 设置发送前校验器
     *
     * @param sendValidator 发送前校验器
     */
    public void setSendValidator(BooleanSupplier sendValidator) {
        this.sendValidator = sendValidator;
    }

    /**
     * 获取消息列表视图
     *
     * @return 获取到的消息列表视图
     */
    public LLMListView getMessageListView() {
        return messageListView;
    }

    /**
     * 获取输入区域
     *
     * @return 获取到的输入区域
     */
    public Editor getInputArea() {
        return inputArea;
    }

    /**
     * 刷新Providers
     */
    public void refreshProviders() {
        this.providerComboBox.reloadProviders();
        LLMProvider provider = this.providerComboBox.getSelectedProvider();
        this.syncProviderSetting(provider);
        this.updateModels(provider);
    }

    /**
     * 刷新自定义模型列表。
     */
    public void refreshModels() {
        this.updateModels(this.getSelectedProvider());
        this.refreshModelCapabilities();
        this.refreshContextUsage();
    }

    /**
     * 执行syncProviderSetting处理
     *
     * @param provider 参数
     */
    private void syncProviderSetting(LLMProvider provider) {
        String uid = provider == null ? null : provider.getUid();
        if (Objects.equals(this.setting.getLlmProviderUid(), uid)) {
            return;
        }
        this.setting.setLlmProviderUid(uid);
        this.settingStore.replace(this.setting);
    }

    /**
     * 刷新Sessions
     */
    public void refreshSessions() {
        if (!this.sessionTabComboBox.isItemEmpty() && this.sessionTabComboBox.getSelectedIndex() < 0) {
            this.sessionTabComboBox.selectFirst();
        }
    }

    /**
     * 获取ProviderComboBox
     *
     * @return 获取到的ProviderComboBox
     */
    public LLMProviderComboBox getProviderComboBox() {
        return providerComboBox;
    }

    /**
     * 获取模型ComboBox
     *
     * @return 获取到的模型ComboBox
     */
    public FXComboBox<LLMModelChoice> getModelComboBox() {
        return modelComboBox;
    }

    /**
     * 获取Thinking级别ComboBox
     *
     * @return 获取到的Thinking级别ComboBox
     */
    public LLMThinkingLevelComboBox getThinkingLevelComboBox() {
        return thinkingLevelComboBox;
    }

    /**
     * 获取SelectedProvider
     *
     * @return 获取到的SelectedProvider
     */
    public LLMProvider getSelectedProvider() {
        return providerComboBox.getSelectedProvider();
    }

    /**
     * 获取Selected会话
     *
     * @return 获取到的Selected会话
     */
    public LLMSessionTab getSelectedSession() {
        return sessionTabComboBox.getSelectedTab();
    }

    /**
     * 获取Selected会话Tab标识
     *
     * @return 获取到的Selected会话Tab标识
     */
    private String getSelectedSessionTabId() {
        LLMSessionTab sessionTab = this.getSelectedSession();
        return sessionTab == null ? null : sessionTab.getId();
    }

    /**
     * 获取Selected模型
     *
     * @return 获取到的Selected模型
     */
    public String getSelectedModel() {
        LLMModelChoice choice = modelComboBox.getValue();
        return choice == null ? null : choice.getModelId();
    }

    /**
     * 获取当前模型选项
     *
     * @return 模型选项
     */
    public LLMModelChoice getSelectedModelChoice() {
        return this.modelComboBox.getValue();
    }

    /**
     * 获取当前模型显示名称
     *
     * @return 显示名称
     */
    public String getSelectedModelName() {
        LLMModelChoice choice = modelComboBox.getValue();
        return choice == null ? null : choice.getName();
    }

    /**
     * 获取SelectedPromptUid
     *
     * @return 获取到的SelectedPromptUid
     */
    public String getSelectedPromptUid() {
        return this.setting.getLlmPromptUid();
    }

    /**
     * 设置PromptUid
     *
     * @param promptUid promptUid
     */
    public void setPromptUid(String promptUid) {
        this.setting.setLlmPromptUid(promptUid);
        this.settingStore.replace(this.setting);
    }

    /**
     * 获取SelectedSkillScript模式
     *
     * @return 获取到的SelectedSkillScript模式
     */
    public LLMSkillScriptMode getSelectedSkillScriptMode() {
        return LLMSkillScriptMode.fromOrdinal(this.setting.getLlmSkillScriptMode());
    }

    /**
     * 设置SkillScript模式
     *
     * @param mode 模式
     */
    public void setSkillScriptMode(LLMSkillScriptMode mode) {
        if (mode != null) {
            this.setting.setLlmSkillScriptMode(mode.ordinal());
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 获取SelectedThinking级别
     *
     * @return 获取到的SelectedThinking级别
     */
    public LLMThinkingLevel getSelectedThinkingLevel() {
        return thinkingLevelComboBox.getSelectedLevel();
    }

    /**
     * 获取执行模式
     *
     * @return 执行模式
     */
    public LLMExecutionMode getSelectedExecutionMode() {
        return LLMExecutionMode.fromOrdinal(this.setting.getLlmExecutionMode());
    }

    /**
     * 设置执行模式，并持久化到设置
     *
     * @param executionMode 执行模式
     */
    public void setExecutionMode(LLMExecutionMode executionMode) {
        if (executionMode != null) {
            this.setting.setLlmExecutionMode(executionMode.ordinal());
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 获取工具访问模式
     *
     * @return 工具访问模式
     */
    public LLMToolAccessMode getSelectedToolAccessMode() {
        return LLMToolAccessMode.fromOrdinal(this.setting.getLlmToolAccessMode());
    }

    /**
     * 设置工具访问模式，并持久化到设置
     *
     * @param accessMode 工具访问模式
     */
    public void setToolAccessMode(LLMToolAccessMode accessMode) {
        if (accessMode != null) {
            this.setting.setLlmToolAccessMode(accessMode.ordinal());
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 设置思考强度，并持久化到设置
     *
     * @param level 思考强度
     */
    public void setThinkingLevel(LLMThinkingLevel level) {
        if (level != null) {
            this.thinkingLevelComboBox.selectLevel(level);
        }
    }

    /**
     * 是否显示模型思考过程
     *
     * @return 是否显示
     */
    public boolean isShowThinking() {
        return this.setting.isLlmShowThinking();
    }

    /**
     * 设置是否显示模型思考过程，不影响模型实际思考等级
     *
     * @param show 是否显示
     */
    public void setShowThinking(boolean show) {
        this.setting.setLlmShowThinking(show);
        this.settingStore.replace(this.setting);
        this.messageListView.setThinkingVisible(show);
    }

    /**
     * 获取Agent模式
     *
     * @return Agent模式
     */
    public LLMAgentMode getSelectedAgentMode() {
        return LLMAgentMode.fromOrdinal(this.setting.getLlmAgentMode());
    }

    /**
     * 设置Agent模式并持久化
     *
     * @param mode Agent模式
     */
    public void setAgentMode(LLMAgentMode mode) {
        if (mode != null) {
            this.setting.setLlmAgentMode(mode.ordinal());
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 获取SelectedOrchestration模式
     *
     * @return 获取到的SelectedOrchestration模式
     */
    public LLMAgentOrchestrationMode getSelectedOrchestrationMode() {
        return LLMAgentOrchestrationMode.fromOrdinal(
                this.setting.getLlmAgentOrchestrationMode());
    }

    /**
     * 设置Orchestration模式
     *
     * @param mode 模式
     */
    public void setOrchestrationMode(LLMAgentOrchestrationMode mode) {
        if (mode != null) {
            this.setting.setLlmAgentOrchestrationMode(mode.ordinal());
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 获取SelectedAgent最大值Concurrency
     *
     * @return 获取到的SelectedAgent最大值Concurrency
     */
    public int getSelectedAgentMaxConcurrency() {
        return this.setting.getLlmAgentMaxConcurrency();
    }

    /**
     * 设置Agent最大值Concurrency
     *
     * @param concurrency 参数
     */
    public void setAgentMaxConcurrency(int concurrency) {
        this.setting.setLlmAgentMaxConcurrency(concurrency);
        this.settingStore.replace(this.setting);
    }

    /**
     * 获取SelectedAgent最大值Steps
     *
     * @return 获取到的SelectedAgent最大值Steps
     */
    public int getSelectedAgentMaxSteps() {
        return this.setting.getLlmAgentMaxSteps();
    }

    /**
     * 设置Agent最大值Steps
     *
     * @param maxSteps 最大值Steps
     */
    public void setAgentMaxSteps(int maxSteps) {
        this.setting.setLlmAgentMaxSteps(maxSteps);
        this.settingStore.replace(this.setting);
    }

    /**
     * 获取SelectedAgentFailurePolicy
     *
     * @return 获取到的SelectedAgentFailurePolicy
     */
    public LLMAgentFailurePolicy getSelectedAgentFailurePolicy() {
        return LLMAgentFailurePolicy.fromOrdinal(this.setting.getLlmAgentFailurePolicy());
    }

    /**
     * 设置AgentFailurePolicy
     *
     * @param policy 参数
     */
    public void setAgentFailurePolicy(LLMAgentFailurePolicy policy) {
        if (policy != null) {
            this.setting.setLlmAgentFailurePolicy(policy.ordinal());
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 是否启用流式传输
     *
     * @return 是否启用
     */
    public boolean isStreamingEnabled() {
        return this.setting.isLlmStreaming();
    }

    /**
     * 获取消息上限
     *
     * @return 消息上限
     */
    public int getLlmMaxMessages() {
        return this.setting.getLlmMaxMessages();
    }

    /**
     * 设置消息上限，并持久化到设置
     *
     * @param limit 消息上限
     */
    public void setLlmMaxMessages(int limit) {
        this.setting.setLlmMaxMessages(limit);
        this.settingStore.replace(this.setting);
    }

    /**
     * 获取单次响应最大输出Token数
     *
     * @return 最大输出Token数
     */
    public int getLlmMaxOutputTokens() {
        // 旧实现：全局设置值，与当前模型脱节
        // return this.setting.getLlmMaxOutputTokens();
        return this.modelCapability.getMaxOutputTokens();
    }

    /**
     * 设置单次响应最大输出Token数，并持久化到模型能力配置
     *
     * @param limit 最大输出Token数
     */
    public void setLlmMaxOutputTokens(int limit) {
        // 旧实现：全局设置持久化；现输出Token随模型能力参数保存，自定义模型只读绑定模型配置
        // this.setting.setLlmMaxOutputTokens(limit);
        // this.settingStore.replace(this.setting);
        this.updateModelCapability(capability -> capability.setMaxOutputTokens(limit));
    }

    /**
     * 设置请求超时时间，并持久化到设置
     *
     * @param timeout 超时时间
     */
    public void setLlmTimeout(LLMRequestTimeout timeout) {
        if (timeout != null) {
            this.setting.setLlmTimeoutMinutes(timeout.getMinutes());
            this.settingStore.replace(this.setting);
        }
    }

    /**
     * 获取请求超时时间（分钟）
     *
     * @return 分钟数，0表示无限制
     */
    public int getLlmTimeoutMinutes() {
        return this.setting.getLlmTimeoutMinutes();
    }

    /**
     * 设置是否启用流式传输，并持久化到设置
     *
     * @param streaming 是否启用
     */
    public void setStreamingEnabled(boolean streaming) {
        this.setting.setLlmStreaming(streaming);
        this.settingStore.replace(this.setting);
    }

    /**
     * 获取会话TabComboBox
     *
     * @return 获取到的会话TabComboBox
     */
    public LLMSessionTabComboBox getSessionTabComboBox() {
        return sessionTabComboBox;
    }

    /**
     * 获取当前会话绑定的Tab
     *
     * @return 当前会话绑定的Tab
     */
    public LLMSessionTab getBoundTab() {
        return this.sessionTabComboBox.getSelectedTab();
    }

    /**
     * 设置当前会话绑定的Tab
     *
     * @param tab Tab
     */
    public void setBoundTab(LLMSessionTab tab) {
        this.sessionTabComboBox.selectTab(tab);
    }

    /**
     * 获取第一个待发送附件（兼容旧调用方）。
     *
     * @return 第一个附件，可能为空
     */
    public File getSelectedFile() {
        return this.selectedFiles.isEmpty() ? null : this.selectedFiles.getFirst();
    }

    /**
     * 获取全部待发送附件。
     *
     * @return 附件列表副本
     */
    public List<File> getSelectedFiles() {
        return List.copyOf(this.selectedFiles);
    }

    /**
     * 替换待发送附件（兼容旧调用方）。
     *
     * @param file 附件
     */
    public void setSelectedFile(File file) {
        this.setSelectedFiles(file == null ? List.of() : List.of(file));
    }

    /**
     * 替换全部待发送附件：移除编辑器中的旧标记，再插入新标记。
     *
     * @param files 附件列表
     */
    public void setSelectedFiles(List<File> files) {
        this.hideAttachmentPreview();
        this.removeAllAttachmentTokens();
        this.attachmentFiles.clear();
        this.selectedFiles.clear();
        this.attachmentSeq = 0;
        if (files != null) {
            for (File file : files) {
                this.insertAttachmentToken(file);
            }
        }
        this.syncSelectedFiles();
        this.updateSendState();
    }

    /**
     * 追加待发送附件：把标记文本插入编辑器光标处。
     *
     * @param files 附件列表
     */
    public void addSelectedFiles(List<File> files) {
        if (files == null || files.isEmpty()) {
            return;
        }
        for (File file : files) {
            this.insertAttachmentToken(file);
        }
        this.syncSelectedFiles();
        this.updateSendState();
    }

    /**
     * 校验一个附件是否可发送。
     *
     * @return 校验通过返回 true
     */
    private boolean validateSelectedFile(File file) {
        if (file == null) {
            return false;
        }
        if (!this.modelCapability.supports(LLMFileContentUtil.contentType(file))) {
            String type = LLMFileContentUtil.contentType(file).name();
            MessageBox.warn(String.format(Locale.ROOT,
                    I18nResourceBundle.i18nString(
                            "shell.llm.modelCapability.unsupportedAttachment"),
                    this.getSelectedModelName(), type), this.getWindow());
            return false;
        }
        return true;
    }

    /**
     * 附件边界被误编辑破坏时，回滚到上一个结构完整的文本。
     */
    private void restoreWellFormedText(String fallback) {
        String target = LLMAttachmentToken.isWellFormed(fallback) ? fallback : "";
        String current = this.inputArea.getText();
        if (target.equals(current)) {
            this.syncSelectedFilesFromText();
            this.updateSendState();
            return;
        }
        this.guardingAttachmentText = true;
        try {
            this.inputArea.replaceText(0, current == null ? 0 : current.length(), target);
        } finally {
            this.guardingAttachmentText = false;
        }
        this.syncSelectedFilesFromText();
        this.updateSendState();
    }

    /**
     * 输入法事件处理完成后恢复附件结构校验。
     *
     * <p>组合期间跳过了 textProperty 的回滚，这里在皮肤处理完 IME 事件后统一检查：
     * 若附件边界被破坏则回滚，否则同步附件列表与发送状态。</p>
     */
    private void finishImeComposing() {
        this.composingIme = false;
        String text = this.inputArea.getText();
        if (!LLMAttachmentToken.isWellFormed(text)) {
            // 组合输入意外破坏了边界：回退到最近一次写入的可信文本
            String fallback = this.lastWellFormedText == null ? "" : this.lastWellFormedText;
            this.restoreWellFormedText(fallback);
            return;
        }
        this.rememberWellFormedText(text);
        this.syncSelectedFilesFromText();
        this.updateSendState();
    }

    /** 记录最近一次结构完整的编辑器文本，输入法破坏边界时作为回滚目标 */
    private void rememberWellFormedText(String text) {
        this.lastWellFormedText = text;
    }

    /**
     * 光标落入附件标记内部时，按移动方向推到对应边界，避免从中间拆散附件。
     *
     * @param oldPos 移动前光标位置
     * @param newPos 移动后光标位置
     */
    private void guardAttachmentCaret(int oldPos, int newPos) {
        if (this.guardingAttachmentCaret || this.composingIme) {
            return;
        }
        String text = this.inputArea.getText();
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
        if (spans.isEmpty()) {
            return;
        }
        int caret = this.inputArea.caretPosition();
        if (caret < 0) {
            caret = newPos;
        }
        LLMAttachmentToken.Span hit = LLMAttachmentToken.spanAt(spans, caret);
        if (hit == null) {
            return;
        }
        int target = caret;
        if (oldPos < caret) {
            target = LLMAttachmentToken.caretAfterHorizontalMove(spans, caret, true);
        } else if (oldPos > caret) {
            target = LLMAttachmentToken.caretAfterHorizontalMove(spans, caret, false);
        } else if (caret != hit.start() && caret != hit.end()) {
            // 鼠标点击等原地落入内部时，退到最近边界
            target = caret - hit.start() <= hit.end() - caret ? hit.start() : hit.end();
        }
        if (target == caret) {
            return;
        }
        this.guardingAttachmentCaret = true;
        try {
            this.inputArea.positionCaret(target);
        } finally {
            this.guardingAttachmentCaret = false;
        }
    }

    /**
     * 处理左右方向键：光标碰到附件时一次跨过整个附件。
     *
     * @return 已处理返回 true（调用方消费事件），否则 false
     */
    private boolean handleAttachmentCaretMove(KeyEvent event) {
        KeyCode code = event.getCode();
        if (code != KeyCode.LEFT && code != KeyCode.RIGHT) {
            return false;
        }
        // 交给编辑器处理的组合键（分词/行首行尾等）不拦截
        if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
            return false;
        }
        String text = this.inputArea.getText();
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
        if (spans.isEmpty()) {
            return false;
        }
        int caret = this.inputArea.caretPosition();
        int target = LLMAttachmentToken.caretAfterHorizontalMove(spans, caret, code == KeyCode.RIGHT);
        if (target == caret) {
            return false;
        }
        this.guardingAttachmentCaret = true;
        try {
            this.inputArea.positionCaret(target);
        } finally {
            this.guardingAttachmentCaret = false;
        }
        return true;
    }

    /**
     * 处理退格/删除键：若删除区间触及附件标记，则整块删除附件。
     *
     * @return 已处理返回 true（调用方消费事件），否则 false
     */
    private boolean handleAttachmentDeletion(KeyEvent event) {
        KeyCode code = event.getCode();
        if (code != KeyCode.BACK_SPACE && code != KeyCode.DELETE) {
            return false;
        }
        String text = this.inputArea.getText();
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
        if (spans.isEmpty()) {
            return false;
        }
        // 无选区时，退格取光标前一字符，删除取光标后一字符
        int from;
        int to;
        javafx.scene.control.IndexRange selection = this.inputArea.getSelectionRange();
        if (selection != null && selection.getLength() > 0) {
            from = selection.getStart();
            to = selection.getEnd();
        } else {
            int caret = this.inputArea.caretPosition();
            if (code == KeyCode.BACK_SPACE) {
                from = Math.max(0, caret - 1);
                to = caret;
            } else {
                from = caret;
                to = Math.min(text.length(), caret + 1);
            }
        }
        // 找出与删除区间重叠的所有附件，扩展区间为整块附件
        int mergeFrom = from;
        int mergeTo = to;
        boolean touched = false;
        for (LLMAttachmentToken.Span span : spans) {
            if (span.start() < to && span.end() > from) {
                mergeFrom = Math.min(mergeFrom, span.start());
                mergeTo = Math.max(mergeTo, span.end());
                touched = true;
            }
        }
        if (!touched || mergeFrom == from && mergeTo == to) {
            return false;
        }
        this.guardingAttachmentText = true;
        try {
            this.inputArea.replaceText(mergeFrom, mergeTo, "");
            this.inputArea.positionCaret(mergeFrom);
        } finally {
            this.guardingAttachmentText = false;
        }
        this.syncSelectedFilesFromText();
        this.updateSendState();
        return true;
    }

    /**
     * 在编辑器光标处插入附件标记文本。
     */
    private void insertAttachmentToken(File file) {
        if (!this.validateSelectedFile(file)) {
            return;
        }
        int id = ++this.attachmentSeq;
        String token = LLMAttachmentToken.wrap(file.getName(), id);
        int caret = this.inputArea.caretPosition();
        int length = this.inputArea.getLength();
        int pos = caret < 0 || caret > length ? length : caret;
        this.guardingAttachmentText = true;
        try {
            // 前后都不补空格，附件就是光标处的一段彩色文件名
            this.inputArea.replaceText(pos, pos, token);
            // 落在附件之后（end 边界），保证光标不在附件内部
            this.inputArea.positionCaret(pos + token.length());
        } finally {
            this.guardingAttachmentText = false;
        }
        this.attachmentFiles.put(id, file);
    }

    /**
     * 移除编辑器文本中的所有附件标记。
     */
    private void removeAllAttachmentTokens() {
        String text = this.inputArea.getText();
        String stripped = LLMAttachmentToken.strip(text);
        if (!stripped.equals(text)) {
            this.guardingAttachmentText = true;
            try {
                this.inputArea.replaceText(0, text.length(), stripped);
            } finally {
                this.guardingAttachmentText = false;
            }
        }
    }

    /**
     * 清空附件池与待发送附件列表。
     */
    private void clearSelectedFiles() {
        this.hideAttachmentPreview();
        this.attachmentFiles.clear();
        this.selectedFiles.clear();
        this.attachmentSeq = 0;
    }

    /**
     * 从附件池同步待发送附件列表，并清理文本中已被删除的标记对应的池条目。
     */
    private void syncSelectedFiles() {
        String text = this.inputArea.getText();
        // 能走到这里说明文本结构可信（插入/删除/回滚后的文本），更新输入法回滚快照
        if (LLMAttachmentToken.isWellFormed(text)) {
            this.rememberWellFormedText(text);
        }
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(text);
        Set<Integer> liveIds = new HashSet<>();
        for (LLMAttachmentToken.Span span : spans) {
            liveIds.add(span.id());
        }
        this.attachmentFiles.keySet().removeIf(id -> !liveIds.contains(id));
        this.selectedFiles.clear();
        for (LLMAttachmentToken.Span span : spans) {
            File file = this.attachmentFiles.get(span.id());
            if (file != null) {
                this.selectedFiles.add(file);
            }
        }
    }

    /**
     * 文本变化时重建附件列表，使用户手动删除标记即时生效。
     */
    private void syncSelectedFilesFromText() {
        this.syncSelectedFiles();
    }

    /**
     * 查找会话Tab
     *
     * @param tabId tab标识
     * @return 处理结果
     */
    public LLMSessionTab findSessionTab(String tabId) {
        if (tabId == null) {
            return null;
        }
        for (LLMSessionTab tab : this.getSessionTabComboBox().getItems()) {
            if (Objects.equals(tab.getId(), tabId)) {
                return tab;
            }
        }
        return null;
    }

    /**
     * 清空会话Tab
     */
    public void clearSessionTab() {
        this.sessionTabComboBox.clearSelection();
    }

    @FunctionalInterface
    private interface CapabilitySetter {
        /**
         * 设置
         *
         * @param capability 参数
         * @param value 值
         */
        void set(LLMModelCapability capability, boolean value);
    }
}
