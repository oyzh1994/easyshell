package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.llm.LLMAttachmentCache;
import cn.oyzh.easyshell.llm.LLMDurationUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMFileContentUtil;
import cn.oyzh.easyshell.llm.LLMFileContentType;
import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.LLMModelContextWindowUtil;
import cn.oyzh.easyshell.llm.LLMTokenUsageStats;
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
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.store.llm.LLMCustomModelStore;
import cn.oyzh.easyshell.store.llm.LLMProviderStore;
import cn.oyzh.easyshell.store.llm.LLMPromptStore;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.editor.incubator.control.LLMEditor;
import cn.oyzh.fx.gui.svg.glyph.SettingSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.StopSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.file.FileSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.llm.SendSVGGlyph;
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
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Orientation;
import javafx.geometry.Pos;
import javafx.geometry.Side;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.RadioMenuItem;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DataFormat;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.util.Duration;

import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class LLMView extends FXSplitPane {

    private static final double SELECTOR_LABEL_WIDTH = 44;

    private static final double SELECTOR_WIDTH = 160;

    private static final String EXECUTION_MODE_TOOLTIP = "llm.executionMode.tooltip";

    private static final String TOOL_ACCESS_MODE_TOOLTIP = "llm.toolAccessMode.tooltip";

    private final LLMListView messageListView = new LLMListView();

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

    private final FXLabel attachmentLabel = new FXLabel();

    private final FXHBox attachmentBar = new FXHBox();

    private final FXButton attachmentRemoveButton = new FXButton("×");

    private final ShellSetting setting = ShellSettingStore.SETTING;

    private final ShellSettingStore settingStore = ShellSettingStore.INSTANCE;

    private LLMSendHandler sendHandler;

    private Runnable stopHandler;

    private BooleanSupplier sendValidator;

    private File selectedFile;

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
        FXVBox composer = this.buildComposer();
        this.buildResizableLayout(composer);
        this.initSelectors();
        this.updateSendState();
        FXUtil.runLater(this.inputArea::requestFocus);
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

        this.attachmentBar.getStyleClass().add("llm-attachment-bar");
        this.attachmentBar.setAlignment(Pos.CENTER_LEFT);
        this.attachmentBar.setSpacing(6);
        this.attachmentLabel.getStyleClass().add("llm-attachment-chip");
        this.attachmentLabel.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        this.attachmentLabel.setMinWidth(0);
        this.attachmentLabel.setMaxWidth(360);
        this.attachmentLabel.setCursor(Cursor.HAND);
        this.attachmentLabel.setOnMouseClicked(event -> this.openSelectedFile());
        this.attachmentLabel.setVisible(false);
        this.attachmentLabel.setManaged(false);
        this.attachmentRemoveButton.getStyleClass().add("llm-attachment-remove");
        this.attachmentRemoveButton.setVisible(false);
        this.attachmentRemoveButton.setManaged(false);
        this.attachmentRemoveButton.setOnAction(event -> this.setSelectedFile(null));

        Region attachmentSpacer = new Region();
        FXHBox.setHgrow(attachmentSpacer, Priority.ALWAYS);
        this.attachmentBar.addChild(
                this.labeledCombo(I18nResourceBundle.i18nString(I18nHelper.SESSION), this.sessionTabComboBox),
                this.buildAttachButton(),
                this.attachmentLabel,
                this.attachmentRemoveButton,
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
        this.inputArea.setContentPadding(new Insets(6, 10, 6, 10));
        this.inputArea.setMaxWidth(Double.MAX_VALUE);
        this.inputArea.setMaxHeight(Double.MAX_VALUE);
        this.inputArea.textProperty().addListener((observable, oldValue, newValue) -> this.updateSendState());
        this.inputArea.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (this.isPasteShortcut(event) && this.pasteAttachment()) {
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
        this.inputPrompt.setText(I18nResourceBundle.i18nString("shell.llm.inputPlaceholder"));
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
        this.taskStatusLabel.setMinWidth(120);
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
     * 构建ResizableLayout
     *
     * @param composer 参数
     */
    private void buildResizableLayout(FXVBox composer) {
        this.getItems().addAll(this.messageListView, composer);
        this.setDividerPositions(0.7, 0.3);
        composer.setMinHeight(132);
        this.messageListView.setMinHeight(250);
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
                this.buildMessageLimitMenu(),
                this.buildMaxOutputTokensMenu()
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
                    I18nResourceBundle.i18nString("shell.llm.modelCapability.unavailable"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.modelCapability"));
        if (choice == null || (!choice.isCustom() && this.getSelectedProvider() == null)) {
            MenuItem unavailable = new MenuItem(
                    I18nResourceBundle.i18nString("shell.llm.modelCapability.unavailable"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.prompt"));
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
            case NONE -> I18nResourceBundle.i18nString("shell.llm.skill.scriptMode.none");
            case SAFE -> I18nResourceBundle.i18nString("shell.llm.skill.scriptMode.safe");
            case UNSAFE -> I18nResourceBundle.i18nString("shell.llm.skill.scriptMode.unsafe");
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.thinkingProcess"));
        ToggleGroup group = new ToggleGroup();
        RadioMenuItem showItem = new RadioMenuItem(
                I18nResourceBundle.i18nString("shell.llm.thinkingProcess.show"));
        showItem.setToggleGroup(group);
        showItem.setSelected(visible);
        showItem.setOnAction(event -> this.setShowThinking(true));
        RadioMenuItem hideItem = new RadioMenuItem(
                I18nResourceBundle.i18nString("shell.llm.thinkingProcess.hide"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.agentMode"));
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
            case MULTI -> I18nResourceBundle.i18nString("shell.llm.agentMode.multi");
            case SINGLE -> I18nResourceBundle.i18nString("shell.llm.agentMode.single");
        };
    }

    /**
     * 构建AgentOrchestrationMenu
     *
     * @return 处理结果
     */
    private Menu buildAgentOrchestrationMenu() {
        LLMAgentOrchestrationMode selected = this.getSelectedOrchestrationMode();
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.agent.orchestration"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.agent.maxConcurrency"));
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
                I18nResourceBundle.i18nString("shell.llm.agent.maxConcurrency.physical"));
        physical.setToggleGroup(group);
        physical.setSelected(selected == LLMAgentConcurrency.PHYSICAL_CORES);
        physical.setOnAction(event -> this.setAgentMaxConcurrency(LLMAgentConcurrency.PHYSICAL_CORES));
        RadioMenuItem unlimited = new RadioMenuItem(
                I18nResourceBundle.i18nString("shell.llm.agent.maxConcurrency.unlimited"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.agent.maxSteps"));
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
            case CONTINUE -> I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy.continue");
            case FAIL_FAST -> I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy.failFast");
            case RETRY -> I18nResourceBundle.i18nString("shell.llm.agent.failurePolicy.retry");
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.executionMode"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.toolAccessMode"));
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
            case SUGGEST -> I18nResourceBundle.i18nString("shell.llm.executionMode.suggest");
            case APPROVE -> I18nResourceBundle.i18nString("shell.llm.executionMode.approve");
            case UNRESTRICTED -> I18nResourceBundle.i18nString("shell.llm.executionMode.unrestricted");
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
            case SUGGEST -> I18nResourceBundle.i18nString("shell.llm.executionMode.suggest.desc");
            case APPROVE -> I18nResourceBundle.i18nString("shell.llm.executionMode.approve.desc");
            case UNRESTRICTED -> I18nResourceBundle.i18nString("shell.llm.executionMode.unrestricted.desc");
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
                    I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionLocal");
            case SESSION_ONLY ->
                    I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionOnly");
            case COMPLETE ->
                    I18nResourceBundle.i18nString("shell.llm.toolAccessMode.complete");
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
                    I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionLocal.desc");
            case SESSION_ONLY ->
                    I18nResourceBundle.i18nString("shell.llm.toolAccessMode.sessionOnly.desc");
            case COMPLETE ->
                    I18nResourceBundle.i18nString("shell.llm.toolAccessMode.complete.desc");
        };
    }

    /**
     * 构建StreamingMenu
     *
     * @return 处理结果
     */
    private Menu buildStreamingMenu() {
        boolean streaming = this.isStreamingEnabled();
        Menu menu = new Menu(I18nResourceBundle.i18nString("base.streaming"));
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.timeout"));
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
            return I18nResourceBundle.i18nString("shell.llm.timeout.unlimited");
        }
        return String.format(Locale.ROOT, I18nResourceBundle.i18nString("shell.llm.timeout.minutes"), timeout.getMinutes());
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
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.messageLimit"));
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
    public static final List<Integer> LLM_MAX_OUTPUT_TOKEN_OPTIONS =
            List.of(2048, 4096, 8192, 16384, 32768, 65536, 131072);

    /**
     * 构建最大值输出TokensMenu
     *
     * @return 处理结果
     */
    private Menu buildMaxOutputTokensMenu() {
        int selected = this.setting.getLlmMaxOutputTokens();
        Menu menu = new Menu(I18nResourceBundle.i18nString("shell.llm.maxOutputTokens"));
        ToggleGroup group = new ToggleGroup();
        for (Integer limit : LLM_MAX_OUTPUT_TOKEN_OPTIONS) {
            RadioMenuItem item = new RadioMenuItem(String.valueOf(limit));
            item.setToggleGroup(group);
            item.setSelected(limit == selected);
            item.setOnAction(event -> this.setLlmMaxOutputTokens(limit));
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
        File file = FXChooserHelper.choose(I18nHelper.pleaseSelectFile(), this.getWindow());
        if (file != null) {
            this.setSelectedFile(file);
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
        if (!LLMAttachmentCache.hasAttachment(clipboard)) {
            return false;
        }
        try {
            File attachment = LLMAttachmentCache.fromClipboard(clipboard);
            if (attachment == null) {
                return false;
            }
            this.setSelectedFile(attachment);
            return true;
        } catch (Exception ex) {
            JulLog.error("cache pasted llm attachment failed", ex);
            MessageBox.warn(ex.getMessage(), this.getWindow());
            return true;
        }
    }

    /**
     * 打开Selected文件
     */
    private void openSelectedFile() {
        File file = this.selectedFile;
        if (file == null || !file.isFile()) {
            return;
        }
        try {
            FXUtil.open(file);
        } catch (Exception ex) {
            JulLog.error("open llm attachment failed", ex);
            MessageBox.warn(ex.getMessage(), this.getWindow());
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
        String text = this.inputArea.getTextTrim();
        if (StringUtil.isBlank(text) && this.selectedFile == null) {
            return;
        }
        // 用户主动发送新消息时恢复自动跟随，不能沿用上一次手动上翻产生的滚动锁。
        this.messageListView.scrollToBottom();
        LLMMessage message = this.addUserMessage(text, this.selectedFile);
        this.inputArea.clear();
        this.setSelectedFile(null);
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
        boolean hasText = StringUtil.isNotBlank(text);
        this.sendButton.setDisable(!this.busy && !hasText && this.selectedFile == null);
        // 内容为空时显示占位提示
        this.inputPrompt.setVisible(StringUtil.isEmpty(text));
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
        return this.addUserMessage(text, null);
    }

    /**
     * 添加用户消息
     *
     * @param text 文本
     * @param file 文件
     * @return 处理结果
     */
    public LLMMessage addUserMessage(String text, File file) {
        LLMMessage message = LLMMessage.user(text, file);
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
        return this.setting.getLlmMaxOutputTokens();
    }

    /**
     * 设置单次响应最大输出Token数，并持久化到设置
     *
     * @param limit 最大输出Token数
     */
    public void setLlmMaxOutputTokens(int limit) {
        this.setting.setLlmMaxOutputTokens(limit);
        this.settingStore.replace(this.setting);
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
     * 获取Selected文件
     *
     * @return 获取到的Selected文件
     */
    public File getSelectedFile() {
        return selectedFile;
    }

    /**
     * 设置Selected文件
     *
     * @param file 文件
     */
    public void setSelectedFile(File file) {
        if (file != null
                && !this.modelCapability.supports(LLMFileContentUtil.contentType(file))) {
            String type = LLMFileContentUtil.contentType(file).name();
            MessageBox.warn(String.format(Locale.ROOT,
                    I18nResourceBundle.i18nString(
                            "shell.llm.modelCapability.unsupportedAttachment"),
                    this.getSelectedModelName(), type), this.getWindow());
            return;
        }
        this.selectedFile = file;
        boolean hasFile = file != null;
        this.attachmentLabel.setVisible(hasFile);
        this.attachmentLabel.setManaged(hasFile);
        this.attachmentRemoveButton.setVisible(hasFile);
        this.attachmentRemoveButton.setManaged(hasFile);
        if (hasFile) {
            this.attachmentLabel.setText(String.format(Locale.ROOT, I18nResourceBundle.i18nString("shell.llm.attachment"), file.getName()));
            this.attachmentLabel.setTooltip(new Tooltip(file.getAbsolutePath()));
        } else {
            this.attachmentLabel.setText("");
            this.attachmentLabel.setTooltip(null);
        }
        this.updateSendState();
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
