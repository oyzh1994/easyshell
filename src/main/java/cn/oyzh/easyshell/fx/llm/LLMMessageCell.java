package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.LLMAttachmentCache;
import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.agent.LLMAgentTraceFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.editor.incubator.EditorFold;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.plus.controls.FXListCell;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.theme.ThemeManager;
import cn.oyzh.fx.plus.theme.ThemeStyle;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.animation.PauseTransition;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.OverrunStyle;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import javafx.scene.text.TextFlow;
import javafx.stage.Popup;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * LLMMessageCell 类。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public final class LLMMessageCell extends FXListCell<LLMMessage> {

    private final HBox row = new HBox();

    private final VBox bubble = new VBox(5);

    private final Label meta = new Label();

    /** 用户消息的行内内容：正文与附件文件名在同一段 TextFlow 中顺序混排 */
    private final TextFlow attachments = new TextFlow();

    /** 消息内图片附件的悬停缩略图预览 */
    private final Popup attachmentPreview = new Popup();

    private final ImageView attachmentPreviewImage = new ImageView();

    /** 当前正在预览的附件文件，点击预览图时据此打开原文件 */
    private File attachmentPreviewFile;

    /** 延迟隐藏预览，允许鼠标从文件名移到弹层上 */
    private final PauseTransition attachmentHideDelay = new PauseTransition(Duration.millis(200));

    private final VBox bubbleStack = new VBox(4);

    /** 承载“询问用户”内联卡片的容器 */
    private final VBox askHost = new VBox();

    /** 系统提示（如上下文压缩）居中展示的标签 */
    private final FXLabel systemLabel = new FXLabel();

    private LLMAskUserCard boundAskCard;

    private final LLMMessageView text = new LLMMessageView();

    /**
     * 流式输出期间的轻量 Canvas 视图，流式结束后切回 {@link #text}
     */
    private final LLMStreamingMessageView streamingText = new LLMStreamingMessageView();

    /**
     * 当前是否处于流式展示模式
     */
    private boolean streamingDisplay;

    /**
     * 当前绑定的消息
     */
    private LLMMessage boundMessage;

    private final BooleanProperty thinkingVisible;

    /**
     * 已应用到消息编辑器的主题标识
     */
    private String appliedThemeKey;

    /**
     * 消息内容变更监听
     */
    private final ChangeListener<String> messageListener = (observable, oldValue, newValue) -> {
        LLMMessage bound = this.boundMessage;
        if (bound != null && bound.isSystem()) {
            this.systemLabel.text(newValue);
            return;
        }
        this.refreshText();
    };

    /** 展示原文变更监听：用户消息的正文/附件顺序需要立即重建行内流 */
    private final ChangeListener<String> displayMessageListener = (observable, oldValue, newValue) -> {
        if (this.boundMessage != null && this.boundMessage.isSystem()) {
            return;
        }
        this.refreshDisplay(true);
    };

    /**
     * 思考内容变更监听
     */
    private final ChangeListener<String> thinkingListener = (observable, oldValue, newValue) -> {
        if (this.boundMessage != null && this.boundMessage.isSystem()) {
            return;
        }
        this.refreshText();
    };

    /**
     * Agent 轨迹变更监听
     */
    private final ChangeListener<String> agentTraceListener = (observable, oldValue, newValue) -> {
        if (this.boundMessage != null && this.boundMessage.isSystem()) {
            return;
        }
        this.refreshText();
    };

    /**
     * 流式状态变更监听：进入/结束流式输出时切换轻量视图与富文本视图
     */
    private final ChangeListener<Boolean> streamingListener = (observable, oldValue, newValue) -> {
        if (this.boundMessage != null && this.boundMessage.isSystem()) {
            return;
        }
        this.refreshDisplay(false);
    };

    /**
     * 思考链折叠状态变更监听。
     * 思考结束（false→true）是离散事件，必须立即应用折叠，不能走流式节流通道——
     * 否则折叠会被 120ms 节流窗口和 markdown 结构完整判定反复推迟，
     * 观感上变成“等整段会话输出完才折叠”。用户展开/收起（true→false/true）同理即时响应。
     */
    private final ChangeListener<Boolean> thinkingCollapsedListener = (observable, oldValue, newValue) -> {
        if (this.boundMessage != null && this.boundMessage.isSystem()) {
            return;
        }
        this.refreshTextNow();
    };

    /**
     * 构造LLMMessageCell实例
     *
     * @param thinkingVisible thinkingVisible
     */
    public LLMMessageCell(BooleanProperty thinkingVisible) {
        this.thinkingVisible = thinkingVisible;
        this.getStyleClass().add("llm-message-cell");
        this.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        this.setPadding(Insets.EMPTY);

        this.row.getStyleClass().add("llm-message-row");
        this.row.setAlignment(Pos.CENTER_LEFT);
        this.row.setMinWidth(0);
        this.row.prefWidthProperty().bind(Bindings.createDoubleBinding(
                () -> Math.max(0, this.getWidth() - this.getInsets().getLeft() - this.getInsets().getRight()),
                this.widthProperty(), this.insetsProperty()));
        this.row.maxWidthProperty().bind(this.row.prefWidthProperty());

        this.bubbleStack.getStyleClass().add("llm-bubble-stack");
        this.bubbleStack.setFillWidth(true);
        // 气泡栈铺满整行宽度，消除右侧/左侧留白。用 hgrow 在布局阶段一次性分配宽度，
        // 不引入 prefWidth 与 cell.width 的反向依赖（避免虚拟列表布局期反复重测导致跳动）。
        HBox.setHgrow(this.bubbleStack, Priority.ALWAYS);

        this.bubble.getStyleClass().add("llm-bubble");
        this.bubble.setFillWidth(true);
        // 气泡宽度跟随铺满后的栈宽，铺满整个消息组件而非固定比例。
        this.bubble.maxWidthProperty().bind(this.bubbleStack.widthProperty());

        this.text.getStyleClass().add("llm-bubble-text");
        this.text.setWrapText(true);
        this.text.setMaxWidth(Double.MAX_VALUE);
        this.text.setMinWidth(0);
        this.text.measurementWidthProperty().bind(this.text.maxWidthProperty());
        this.text.maxWidthProperty().bind(Bindings.max(40, this.bubble.maxWidthProperty().subtract(28)));
        this.text.maxWidthProperty().addListener((observable, oldValue, newValue) -> this.requestLayout());
        // 富文本实际高度超过估算值时，让列表重新测量本单元格，
        // 防止正文与 meta 溢出气泡（流式追加代码块的场景尤其明显）
        this.text.setHeightChangeHandler(() -> {
            if (this.getListView() instanceof LLMListView listView) {
                listView.refreshMessageLayoutForFold(this);
            } else {
                this.requestLayout();
            }
        });
        this.text.setFoldChangeHandler(folds -> {
            Map<String, Boolean> states = new HashMap<>();
            for (EditorFold fold : folds) {
                states.put(fold.id(), fold.collapsed());
            }
            if (this.boundMessage != null) {
                this.boundMessage.setThinkingFoldStates(states);
            }
            FXUtil.runLater(() -> {
                this.requestLayout();
                if (this.getListView() instanceof LLMListView listView) {
                    listView.refreshMessageLayoutForFold(this);
                }
            });
        });

        this.streamingText.setMaxWidth(Double.MAX_VALUE);
        this.streamingText.setMinWidth(0);
        this.streamingText.maxWidthProperty().bind(
                Bindings.max(40, this.bubble.maxWidthProperty().subtract(28)));
        this.streamingText.measurementWidthProperty().bind(
                this.streamingText.maxWidthProperty());
        this.streamingText.maxWidthProperty().addListener(
                (observable, oldValue, newValue) -> this.requestLayout());
        this.streamingText.setHeightChangeHandler(() -> {
            if (this.getListView() instanceof LLMListView listView) {
                listView.refreshMessageLayoutForFold(this);
            } else {
                this.requestLayout();
            }
        });
        this.streamingText.setManaged(false);
        this.streamingText.setVisible(false);

        this.attachments.getStyleClass().addAll("llm-bubble-attachments", "llm-bubble-inline");
        this.attachments.setMinWidth(0);
        this.attachments.maxWidthProperty().bind(
                Bindings.max(40, this.bubble.maxWidthProperty().subtract(28)));
        this.buildAttachmentPreview();

        this.meta.getStyleClass().add("llm-meta");
        this.meta.setMaxWidth(Double.MAX_VALUE);

        this.askHost.getStyleClass().add("llm-ask-host");
        this.askHost.setFillWidth(true);
        this.askHost.setMinWidth(0);
        this.askHost.setVisible(false);
        this.askHost.setManaged(false);

        this.systemLabel.getStyleClass().add("llm-system-notice");
        // 让提示条随 row 单行铺满：用 hgrow 由父容器在布局阶段一次性分配宽度。
        // 早期版本把 prefWidth 绑定到 row.prefWidth，而 row.prefWidth 又依赖 cell.width，
        // 虚拟列表布局时 cell.width 逐步确定，会反复触发本标签重算、列表重测高度、
        // 强制滚到底，表现为打开会话时上下跳动。hgrow 不引入反向依赖，避免该抖动。
        this.systemLabel.setMinWidth(0);
        this.systemLabel.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(this.systemLabel, Priority.ALWAYS);
        this.systemLabel.setAlignment(Pos.CENTER);
        // 单行提示：锁定高度为 pref，避免虚拟列表布局期 cell.width 逐步确定时
        // 文字被判定换行导致高度忽大忽小（配合强制滚底表现为打开会话上下跳动）。
        this.systemLabel.setWrapText(false);
        this.systemLabel.setMinHeight(Region.USE_PREF_SIZE);
        this.systemLabel.setMaxHeight(Region.USE_PREF_SIZE);
        this.systemLabel.setManaged(false);
        this.systemLabel.setVisible(false);

        // 流式视图与富文本视图互斥显示（同一时刻仅一个 managed），
        // 保持 text 在首个子节点，避免改变既有气泡结构断言
        this.bubble.getChildren().addAll(this.text, this.streamingText, this.attachments);
        this.bubbleStack.getChildren().addAll(this.bubble, this.askHost, this.meta);
        this.row.getChildren().addAll(this.bubbleStack, this.systemLabel);
        this.setGraphic(this.row);
    }

    /**
     * 将当前主题应用到消息编辑器。
     */
    private void applyTheme() {
        ThemeStyle style = ThemeManager.currentTheme();
        if (style != null) {
            String key = style.getName() + "|" + style.getForegroundColorHex()
                    + "|" + style.getBackgroundColorHex() + "|" + style.getAccentColorHex();
            this.streamingText.setBaseFont(this.text.getEditorFont() == null
                    ? this.text.getFont() : this.text.getEditorFont());
            if (!key.equals(this.appliedThemeKey)) {
                this.appliedThemeKey = key;
                this.text.changeTheme(style);
                this.streamingText.changeTheme(style);
            }
        }
    }

    @Override
    protected void updateItem(LLMMessage item, boolean empty) {
        super.updateItem(item, empty);
        // 单元格复用时先收起上一条消息可能残留的预览
        this.hideAttachmentPreview();
        if (this.boundMessage != null && this.boundMessage != item) {
            this.boundMessage.messageProperty().removeListener(this.messageListener);
            this.boundMessage.displayMessageProperty().removeListener(this.displayMessageListener);
            this.boundMessage.thinkingProperty().removeListener(this.thinkingListener);
            this.boundMessage.agentTraceProperty().removeListener(this.agentTraceListener);
            this.boundMessage.thinkingCollapsedProperty()
                    .removeListener(this.thinkingCollapsedListener);
            this.boundMessage.streamingProperty().removeListener(this.streamingListener);
            this.boundMessage = null;
            this.streamingDisplay = false;
            this.text.resetFoldState();
        }
        if (empty || item == null) {
            this.hideAttachmentPreview();
            this.streamingDisplay = false;
            this.hideStreamingText();
            this.text.resetFoldState();
            this.text.setFoldStates(Map.of());
            this.text.setMessageNow("", EditorFormatType.RAW);
            this.text.setManaged(false);
            this.text.setVisible(false);
            this.attachments.getChildren().clear();
            this.attachments.setVisible(false);
            this.attachments.setManaged(false);
            this.hideAskCard();
            this.systemLabel.setManaged(false);
            this.systemLabel.setVisible(false);
            this.setGraphic(null);
            return;
        }
        this.setGraphic(this.row);
        // 虚拟列表复用单元格时，恢复气泡布局并收起系统提示
        this.bubbleStack.setManaged(true);
        this.bubbleStack.setVisible(true);
        this.streamingDisplay = false;
        this.hideStreamingText();
        this.systemLabel.setManaged(false);
        this.systemLabel.setVisible(false);
        // 虚拟列表复用单元格时，确保编辑器使用当前主题
        this.applyTheme();
        boolean user = item.isUser();
        boolean error = item.isError();
        this.row.setAlignment(user ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        this.row.getStyleClass().removeAll("llm-message-row-user", "llm-message-row-llm",
                "llm-message-row-error", "llm-message-row-system", "llm-message-row-ask");
        this.row.getStyleClass().add(error ? "llm-message-row-error"
                : user ? "llm-message-row-user" : "llm-message-row-llm");

        this.bubble.getStyleClass().removeAll("llm-bubble-user", "llm-bubble-assistant", "llm-bubble-error");
        this.bubble.getStyleClass().add(error ? "llm-bubble-error"
                : user ? "llm-bubble-user" : "llm-bubble-assistant");

        this.text.getStyleClass().removeAll("llm-bubble-text-user", "llm-bubble-text-assistant",
                "llm-bubble-text-error");
        this.text.getStyleClass().add(error ? "llm-bubble-text-error"
                : user ? "llm-bubble-text-user" : "llm-bubble-text-assistant");
        item.messageProperty().removeListener(this.messageListener);
        item.messageProperty().addListener(this.messageListener);
        item.displayMessageProperty().removeListener(this.displayMessageListener);
        item.displayMessageProperty().addListener(this.displayMessageListener);
        item.thinkingProperty().removeListener(this.thinkingListener);
        item.thinkingProperty().addListener(this.thinkingListener);
        item.agentTraceProperty().removeListener(this.agentTraceListener);
        item.agentTraceProperty().addListener(this.agentTraceListener);
        item.thinkingCollapsedProperty().removeListener(this.thinkingCollapsedListener);
        item.thinkingCollapsedProperty().addListener(this.thinkingCollapsedListener);
        item.streamingProperty().removeListener(this.streamingListener);
        item.streamingProperty().addListener(this.streamingListener);
        this.boundMessage = item;
        this.text.setFoldStates(item.getThinkingFoldStates());

        if (item.isSystem()) {
            this.showSystemNotice(item);
            return;
        }

        if (item.isAskUser()) {
            this.showAskCard(item);
            this.row.getStyleClass().removeAll("llm-message-row-user",
                    "llm-message-row-llm", "llm-message-row-error",
                    "llm-message-row-system");
            this.row.getStyleClass().add("llm-message-row-ask");
            this.meta.setText("");
            return;
        }

        this.refreshDisplay(true);
        this.hideAskCard();

        String model = item.getModel();
        String prefix;
        if (user) {
            prefix = "";
        } else if (error) {
            prefix = ShellI18nHelper.errorPrefix();
        } else {
            prefix = (StringUtil.isBlank(model) ? "AI" : model) + " · ";
        }
        this.meta.setText(prefix + item.getTimeText());
        this.meta.setAlignment(user ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
    }

    /**
     * 构建消息内图片附件的悬停预览弹层：与输入框一致，仅完整显示缩略图。
     */
    private void buildAttachmentPreview() {
        this.attachmentPreview.setAutoHide(true);
        this.attachmentPreview.setHideOnEscape(true);
        // 弹层自动隐藏时不要吞掉鼠标事件：否则图片附件悬浮预览弹出后，
        // 首次点击会被 Popup 消费，文件名上的打开处理器永远收不到点击。
        this.attachmentPreview.setConsumeAutoHidingEvents(false);
        this.attachmentPreviewImage.setPreserveRatio(true);
        this.attachmentPreviewImage.setFitWidth(LLMAttachmentThumbnail.MAX_WIDTH);
        this.attachmentPreviewImage.setFitHeight(LLMAttachmentThumbnail.MAX_HEIGHT);
        this.attachmentPreviewImage.getStyleClass().add("llm-attachment-preview-image");
        VBox card = new VBox(0);
        card.getStyleClass().add("llm-attachment-preview-card");
        card.getChildren().add(this.attachmentPreviewImage);
        card.setCursor(Cursor.HAND);
        card.setOnMouseEntered(event -> this.attachmentHideDelay.stop());
        card.setOnMouseExited(event -> this.attachmentHideDelay.playFromStart());
        // 点击预览图同样打开原文件，鼠标不必精确回到文件名上
        card.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 1) {
                File previewed = this.attachmentPreviewFile;
                this.hideAttachmentPreview();
                if (previewed != null) {
                    this.openAttachment(previewed);
                }
            }
        });
        this.attachmentHideDelay.setOnFinished(event -> this.attachmentPreview.hide());
        this.attachmentPreview.getContent().add(card);
    }

    /**
     * 创建消息气泡中的附件节点：可见序号 + 淡色高亮文件名。
     * 图片悬停弹出缩略图，点击用系统默认程序打开本地文件。
     *
     * @param file 附件文件
     * @param user 是否用户消息
     * @param seq  可见序号，大于 0 时显示 "n. " 前缀
     */
    private Node createAttachmentNode(File file, boolean user, int seq) {
        String text = LLMAttachmentToken.displayName(file.getName(), seq);
        Label name = new Label(text);
        name.getStyleClass().add("llm-bubble-attachment");
        name.getStyleClass().add(user ? "llm-bubble-attachment-user"
                : "llm-bubble-attachment-assistant");
        name.setTextOverrun(OverrunStyle.CENTER_ELLIPSIS);
        name.setMaxWidth(220);
        name.setTooltip(new Tooltip(file.getAbsolutePath()));
        name.setCursor(Cursor.HAND);
        // 用 MOUSE_PRESSED + getButton 判断，避免 CLICKED 阶段按钮状态或父级事件消费导致漏开。
        name.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 1) {
                this.openAttachment(file);
            }
        });
        if (LLMAttachmentThumbnail.isImage(file)) {
            name.setOnMouseEntered(event -> {
                this.attachmentHideDelay.stop();
                this.showAttachmentPreview(file, event.getScreenX() + 14, event.getScreenY() + 12);
            });
            name.setOnMouseExited(event -> this.attachmentHideDelay.playFromStart());
        }
        return name;
    }

    /**
     * 在应用内查看消息附件的本地文件。
     *
     * <p>优先使用聊天文件查看器（不依赖系统扩展名关联程序，SVG/PDF 等也能看）；
     * 查看器自身异常时回退到系统默认程序，保证始终有可用的打开方式。</p>
     */
    private void openAttachment(File file) {
        File target = file;
        if (target == null || !target.isFile()) {
            // 历史会话里的缓存绝对路径可能失效，按显示名回查缓存目录
            target = file == null ? null : LLMAttachmentCache.findCached(file.getName());
        }
        if (target == null || !target.isFile()) {
            return;
        }
        try {
            ShellViewFactory.llmFileView(target, this.getScene() == null ? null : this.getScene().getWindow());
        } catch (Exception ex) {
            JulLog.error("view llm message attachment failed, fallback to system open", ex);
            try {
                FXUtil.open(target);
            } catch (Exception fallback) {
                MessageBox.warn(fallback.getMessage(), this.getScene() == null
                        ? null : this.getScene().getWindow());
            }
        }
    }

    /**
     * 显示消息附件的悬停缩略图预览。
     */
    private void showAttachmentPreview(File file, double screenX, double screenY) {
        Image thumbnail = LLMAttachmentThumbnail.load(file);
        if (thumbnail == null) {
            this.hideAttachmentPreview();
            return;
        }
        this.attachmentPreviewFile = file;
        this.attachmentPreviewImage.setImage(thumbnail);
        Window window = this.getScene() == null ? null : this.getScene().getWindow();
        if (window == null) {
            return;
        }
        this.attachmentPreview.show(window, screenX, screenY);
    }

    /**
     * 隐藏附件缩略图预览。
     */
    private void hideAttachmentPreview() {
        this.attachmentHideDelay.stop();
        this.attachmentPreview.hide();
        this.attachmentPreviewFile = null;
    }

    /**
     * 显示“询问用户”卡片，隐藏普通气泡与正文。
     */
    private void showAskCard(LLMMessage item) {
        // 隐藏常规气泡内容，避免正文编辑器参与布局或抢占高度测量。
        this.hideStreamingText();
        this.streamingDisplay = false;
        this.text.setManaged(false);
        this.text.setVisible(false);
        this.attachments.getChildren().clear();
        this.attachments.setManaged(false);
        this.attachments.setVisible(false);
        this.bubble.setManaged(false);
        this.bubble.setVisible(false);
        this.meta.setManaged(false);
        this.meta.setVisible(false);

        LLMAskUserCard card = new LLMAskUserCard(item.getAskUserRequest());
        // 步骤切换后卡片高度可能变化，通知列表重新测量本行，避免后续消息被遮挡。
        card.setLayoutChangeHandler(() -> FXUtil.runLater(() -> {
            this.requestLayout();
            if (this.getListView() instanceof LLMListView listView) {
                listView.refreshMessageLayoutForFold(this);
            }
        }));
        this.boundAskCard = card;
        this.askHost.getChildren().setAll(card);
        this.askHost.setManaged(true);
        this.askHost.setVisible(true);
    }

    /**
     * 收起询问卡片，恢复常规气泡布局。
     */
    private void hideAskCard() {
        this.askHost.getChildren().clear();
        this.boundAskCard = null;
        this.askHost.setManaged(false);
        this.askHost.setVisible(false);
        this.bubble.setManaged(true);
        this.bubble.setVisible(true);
        this.meta.setManaged(true);
        this.meta.setVisible(true);
    }

    /**
     * 将单元格切换为居中的系统提示样式（用于上下文压缩等会话事件）。
     */
    private void showSystemNotice(LLMMessage item) {
        this.hideAskCard();
        this.attachments.getChildren().clear();
        this.attachments.setManaged(false);
        this.attachments.setVisible(false);
        // 清空复用残留的正文：否则上一条长消息的文本仍参与高度测量与折叠，
        // 与系统提示的矮高度反复竞争，导致虚拟列表高度估算抖动。
        this.streamingDisplay = false;
        this.hideStreamingText();
        this.text.resetFoldState();
        this.text.setMessageNow("", EditorFormatType.RAW);
        this.text.setManaged(false);
        this.text.setVisible(false);
        this.bubbleStack.setManaged(false);
        this.bubbleStack.setVisible(false);
        this.systemLabel.text(item.getMessage());
        this.systemLabel.setManaged(true);
        this.systemLabel.setVisible(true);
        this.row.setAlignment(Pos.CENTER);
        this.row.getStyleClass().removeAll("llm-message-row-user",
                "llm-message-row-llm", "llm-message-row-error",
                "llm-message-row-ask", "llm-message-row-system");
        this.row.getStyleClass().add("llm-message-row-system");
        this.meta.setText("");
    }

    /**
     * 获取消息内容格式：用户消息和错误消息按聊天语法显示，助手消息固定按 Markdown 渲染
     *
     * @param item 消息
     * @return 内容格式
     */
    static EditorFormatType messageFormat(LLMMessage item) {
        return item.isUser() || item.isError() ? EditorFormatType.LLM_CHAT : EditorFormatType.MARKDOWN;
    }

    /**
     * 刷新文本（流式内容更新走节流通道）。
     */
    private void refreshText() {
        this.refreshDisplay(false);
    }

    /**
     * 立即刷新文本（离散事件走立即通道，不经过节流）。
     * 用于思考结束后的自动折叠：思考链一旦结束就马上收起，而不是被流式节流窗口
     * 和 markdown 结构完整判定推迟到整段会话输出完成。
     */
    private void refreshTextNow() {
        this.refreshDisplay(true);
    }

    /**
     * 刷新气泡内容。用户消息带附件时，正文与附件在同一段行内流中顺序排列；
     * 其他消息继续使用支持 Markdown/思考链的只读编辑器。
     *
     * @param immediate true 表示跳过节流立即应用
     */
    private void refreshDisplay(boolean immediate) {
        LLMMessage item = this.getItem();
        if (item == null) {
            this.attachments.getChildren().clear();
            this.attachments.setManaged(false);
            this.attachments.setVisible(false);
            this.hideStreamingText();
            this.updateTextVisibility("");
            return;
        }
        if (item.isUser() && !item.getFiles().isEmpty()) {
            this.hideStreamingText();
            this.text.setManaged(false);
            this.text.setVisible(false);
            this.buildInlineContent(item);
            this.attachments.setManaged(true);
            this.attachments.setVisible(true);
            return;
        }
        this.attachments.getChildren().clear();
        this.attachments.setManaged(false);
        this.attachments.setVisible(false);
        if (this.isStreamingDisplay(item)) {
            this.refreshStreamingDisplay(item, immediate);
            return;
        }
        boolean wasStreaming = this.streamingDisplay;
        this.streamingDisplay = false;
        if (wasStreaming && LLMDiagnostics.ENABLED) {
            LLMDiagnostics.event("STREAM_DISPLAY_END idx=" + this.getIndex());
        }
        if (wasStreaming || this.streamingText.isManaged()
                || this.streamingText.isVisible()) {
            this.streamingText.clear();
            this.streamingText.setManaged(false);
            this.streamingText.setVisible(false);
            // 流式结束切回富文本时立即完整渲染最终内容，避免停留在流式中间态
            immediate = true;
        }
        String displayText = this.displayText(item);
        boolean foldReasoning = this.hasReasoningPrefix(item);
        this.text.setFoldStates(item.getThinkingFoldStates());
        if (immediate) {
            this.text.setMessageNow(displayText, messageFormat(item),
                    item.isThinkingCollapsed(), foldReasoning);
        } else {
            this.text.setMessage(displayText, messageFormat(item),
                    item.isThinkingCollapsed(), foldReasoning);
        }
        this.updateTextVisibility(displayText);
    }

    /**
     * 是否为流式展示模式的助手消息。
     *
     * @param item 消息
     * @return 是否走轻量流式视图
     */
    private boolean isStreamingDisplay(LLMMessage item) {
        return item != null && item.isStreaming()
                && !item.isUser() && !item.isError()
                && !item.isSystem() && !item.isAskUser();
    }

    /**
     * 刷新流式 Canvas 视图。正文只渲染回答文本，思考链与工具轨迹压缩成简短状态行，
     * 避免流式阶段反复解析与重排大量内容。
     *
     * @param item      消息
     * @param immediate 是否立即渲染
     */
    private void refreshStreamingDisplay(LLMMessage item, boolean immediate) {
        this.text.setManaged(false);
        this.text.setVisible(false);
        String answer = item.getMessage();
        String placeholder = ShellI18nHelper.thinkingPlaceholder();
        if (Objects.equals(answer, placeholder)) {
            answer = "";
        }
        List<String> statuses = this.buildStreamingStatuses(item, answer);
        boolean wasStreamingDisplay = this.streamingDisplay;
        if (immediate || !this.streamingDisplay) {
            this.streamingText.setContentNow(answer, statuses);
        } else {
            this.streamingText.setContent(answer, statuses);
        }
        this.streamingDisplay = true;
        if (!wasStreamingDisplay && LLMDiagnostics.ENABLED) {
            LLMDiagnostics.event("STREAM_DISPLAY_START idx=" + this.getIndex()
                    + " answerLen=" + answer.length() + " statuses=" + statuses.size()
                    + " thinking=" + item.getThinking().length()
                    + " trace=" + (item.getAgentTrace() == null ? 0 : item.getAgentTrace().length()));
        }
        this.updateStreamingVisibility(answer, statuses);
    }

    /**
     * 构建流式阶段的简短状态行（思考状态、工具执行进度）。
     *
     * @param item   消息
     * @param answer 已清理占位文本的回答正文
     * @return 状态行
     */
    private List<String> buildStreamingStatuses(LLMMessage item, String answer) {
        List<String> statuses = new ArrayList<>(2);
        String placeholder = ShellI18nHelper.thinkingPlaceholder();
        boolean placeholderShown = false;
        if (Objects.equals(item.getMessage(), placeholder)) {
            statuses.add(placeholder);
            placeholderShown = true;
        }
        if (this.thinkingVisible.get() && StringUtil.isNotBlank(item.getThinking())) {
            String label = item.isThinkingCollapsed()
                    ? "▸ " + ShellI18nHelper.thinkingLabel()
                    : placeholder;
            if (!placeholderShown || !Objects.equals(label, placeholder)) {
                statuses.add(label);
            }
        }
        String trace = item.getAgentTrace();
        if (StringUtil.isNotBlank(trace)) {
            String progress = this.agentTraceProgress(trace);
            if (StringUtil.isNotBlank(progress)) {
                statuses.add("▸ " + progress);
            }
        }
        if (statuses.isEmpty() && StringUtil.isBlank(answer)) {
            statuses.add(placeholder);
        }
        return statuses;
    }

    /**
     * 提取 Agent 轨迹中最新一步的简短进度。
     *
     * @param trace 轨迹文本
     * @return 进度摘要
     */
    private String agentTraceProgress(String trace) {
        String heading = null;
        String lastNonBlank = null;
        for (String line : trace.split("\\R")) {
            String stripped = line.strip();
            if (stripped.isEmpty()) {
                continue;
            }
            lastNonBlank = stripped;
            if (stripped.startsWith("### ") && stripped.length() > 4) {
                heading = stripped.substring(4).strip();
            }
        }
        String candidate = heading != null ? heading : lastNonBlank;
        if (candidate == null) {
            return "";
        }
        candidate = candidate.replace("**", "")
                .replace("`", "")
                .replace("###", "")
                .strip();
        if (candidate.length() > 120) {
            candidate = candidate.substring(0, 119) + "…";
        }
        return candidate;
    }

    /**
     * 控制流式视图显隐。
     *
     * @param answer   清理后的正文
     * @param statuses 状态行
     */
    private void updateStreamingVisibility(String answer, List<String> statuses) {
        boolean visible = StringUtil.isNotBlank(answer) || !statuses.isEmpty();
        this.streamingText.setManaged(visible);
        this.streamingText.setVisible(visible);
        this.text.setManaged(false);
        this.text.setVisible(false);
    }

    /**
     * 收起并清理流式视图。
     */
    private void hideStreamingText() {
        this.streamingText.setManaged(false);
        this.streamingText.setVisible(false);
        this.streamingText.clear();
    }

    /**
     * 按展示原文中的 token 位置，把正文与附件顺序还原到同一段行内流里。
     */
    private void buildInlineContent(LLMMessage item) {
        this.attachments.getChildren().clear();
        String raw = item.getDisplayMessage();
        List<File> files = item.getFiles();
        List<LLMAttachmentToken.Span> spans = LLMAttachmentToken.parse(raw);
        if (spans.isEmpty()) {
            // 历史消息没有保存展示原文时，退化为正文在前、附件在末尾
            String body = this.displayText(item);
            if (StringUtil.isBlank(body)) {
                body = raw;
            }
            this.addInlineText(body);
            for (int i = 0; i < files.size(); i++) {
                this.attachments.getChildren().add(this.createAttachmentNode(files.get(i), true, i + 1));
            }
            return;
        }
        int cursor = 0;
        for (int i = 0; i < spans.size(); i++) {
            LLMAttachmentToken.Span span = spans.get(i);
            this.addInlineText(raw.substring(cursor, span.start()));
            if (i < files.size()) {
                int seq = span.id() > 0 ? span.id() : i + 1;
                this.attachments.getChildren().add(this.createAttachmentNode(files.get(i), true, seq));
            } else {
                this.addInlineText(span.name());
            }
            cursor = span.end();
        }
        this.addInlineText(raw.substring(cursor));
        // 理论上不会多于 token 数，保底不丢附件
        for (int i = spans.size(); i < files.size(); i++) {
            this.attachments.getChildren().add(this.createAttachmentNode(files.get(i), true, i + 1));
        }
    }

    /**
     * 向行内流追加一段正文。
     */
    private void addInlineText(String value) {
        if (StringUtil.isBlank(value)) {
            return;
        }
        Text inlineText = new Text(value);
        inlineText.getStyleClass().add("llm-bubble-inline-text");
        this.attachments.getChildren().add(inlineText);
    }

    /**
     * 更新文本Visibility
     *
     * @param displayText display文本
     */
    private void updateTextVisibility(String displayText) {
        boolean visible = StringUtil.isNotBlank(displayText);
        this.text.setManaged(visible);
        this.text.setVisible(visible);
    }

    /**
     * 展示内容前面是否带思考链 / Agent 轨迹过程区。
     *
     * @param item 消息
     * @return 是否带过程区
     */
    private boolean hasReasoningPrefix(LLMMessage item) {
        if (item.isUser() || item.isError()) {
            return false;
        }
        if (StringUtil.isNotBlank(item.getAgentTrace())) {
            return true;
        }
        return this.thinkingVisible.get() && StringUtil.isNotBlank(item.getThinking());
    }

    /**
     * 获取display文本
     *
     * @param item 参数
     * @return 结果字符串
     */
    private String displayText(LLMMessage item) {
        String thinking = item.getThinking();
        String message = item.getMessage();
        String agentTrace = item.getAgentTrace();
        String result = "";
        if (!item.isUser() && StringUtil.isNotBlank(agentTrace)) {
            result = this.thinkingVisible.get()
                    ? agentTrace.strip()
                    : LLMAgentTraceFormatter.hideThinking(agentTrace);
        } else if (this.thinkingVisible.get() && StringUtil.isNotBlank(thinking)) {
            result = "**" + ShellI18nHelper.thinkingLabel() + "**\n\n" + thinking.strip();
        }
        if (StringUtil.isBlank(message)) {
            return result;
        }
        if (result.isBlank()) {
            return message;
        }
        return new StringBuilder(result)
                .append("\n\n---\n\n")
                .append("**").append(ShellI18nHelper.answerLabel()).append("**\n\n")
                .append(message)
                .toString();
    }
}
