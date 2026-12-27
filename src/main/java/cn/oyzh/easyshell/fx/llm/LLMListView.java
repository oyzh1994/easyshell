package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.list.FXListView;
import cn.oyzh.fx.plus.theme.ThemeStyle;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollBar;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.text.Font;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * LLMListView 类。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMListView extends FXListView<LLMMessage> {

    private static final double BOTTOM_TOLERANCE = 0.0001;

    private Runnable messageUpdateHandler;

    private final BooleanProperty thinkingVisible =
            new SimpleBooleanProperty(ShellSettingStore.SETTING.isLlmShowThinking());

    /**
     * 构造LLMListView实例
     */
    public LLMListView() {
        this.getStyleClass().add("llm-message-list");
        this.setFocusTraversable(false);
        this.setPadding(Insets.EMPTY);
        this.setCellFactory(list -> new LLMMessageCell(this.thinkingVisible));
        this.setSkin(new LLMListViewSkin(this));
        Label placeholder = new Label(ShellI18nHelper.shellLlmChatPlaceholder());
        placeholder.getStyleClass().add("llm-placeholder");
        this.setPlaceholder(placeholder);
        this.addEventFilter(ScrollEvent.SCROLL, this::onUserScroll);
        // 消息列表只用于展示，选中后立即清除选择，避免单元格背景覆盖聊天背景。
        this.getSelectionModel().selectedIndexProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && newValue.intValue() >= 0) {
                FXUtil.runLater(() -> {
                    this.getSelectionModel().clearSelection();
                    this.getFocusModel().focus(-1);
                });
            }
        });
        this.sceneProperty().addListener((observable, oldScene, newScene) -> {
            if (newScene != null) {
                this.scheduleMessageLayoutRefresh();
            }
        });
        FXUtil.runLater(this::installScrollBarListener);
        LLMDiagnostics.hook(this);
    }

    @Override
    public void initNode() {
        super.initNode();
        this.setCursor(Cursor.DEFAULT);
    }

    @Override
    public void changeFont(Font font) {
        super.changeFont(font);
        FXUtil.runLater(this::resetMessageCellSizes);
    }

    @Override
    public void changeTheme(ThemeStyle style) {
        super.changeTheme(style);
        // ListView 不是 Parent，ThemeManager 不会继续遍历虚拟列表中的单元格，
        // 因此这里手动把新主题应用到当前可见的消息编辑器，重新生成语法高亮颜色。
        this.lookupAll(".llm-message-text").forEach(node -> {
            if (node instanceof LLMMessageView view) {
                view.changeTheme(style);
            }
        });
        // 主题变化会影响消息文本字体/行高，需要让虚拟列表重新测量单元格高度
        FXUtil.runLater(this::resetMessageCellSizes);
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        // skin 可能在会话切换时重建 scrollBar，这里幂等重挂监听（内部有同对象快速返回）。
        this.installScrollBarListener();
        ScrollBar scrollBar = this.verticalScrollBar;
        if (scrollBar == null) {
            scrollBar = this.getVerticalScrollBar();
        }
        // 必须全程贴底：这样视口底部始终是最新消息，测量期即使 max 剧烈重算，
        // 用户看到的底部内容也不变。之前「恢复期停贴底、结束再弹到底」反而造成一次明显跳动。
        if (this.autoScroll && !this.userScrolling) {
            // 内容不足一屏时不滚动，否则首条消息顶部会被裁掉
            if (this.canScroll(scrollBar) && scrollBar.getValue() < scrollBar.getMax()) {
                if (LLMDiagnostics.ENABLED) {
                    LLMDiagnostics.event("LIST_FOLLOW val=" + scrollBar.getValue()
                            + " max=" + scrollBar.getMax());
                }
                scrollBar.setValue(scrollBar.getMax());
            }
        }
    }

    /**
     * 添加用户消息
     *
     * @param message 消息
     * @return 处理结果
     */
    public LLMMessage addUserMessage(String message) {
        return this.addUserMessage(message, List.of());
    }

    /**
     * 添加用户消息
     *
     * @param message 消息
     * @param file 文件
     * @return 处理结果
     */
    public LLMMessage addUserMessage(String message, File file) {
        return this.addUserMessage(message, file == null ? List.of() : List.of(file));
    }

    /**
     * 添加带多个附件的用户消息。
     *
     * @param message 消息
     * @param files 附件列表
     * @return 处理结果
     */
    public LLMMessage addUserMessage(String message, List<File> files) {
        return this.callOnFx(() -> {
            this.scrollToBottom();
            LLMMessage result = LLMMessage.user(message, files);
            this.addMessageOnFx(result);
            return result;
        });
    }

    /**
     * 添加Assistant消息
     *
     * @param message 消息
     * @return 处理结果
     */
    public LLMMessage addAssistantMessage(String message) {
        LLMMessage result = LLMMessage.llm(message);
        this.addMessage(result);
        return result;
    }

    /**
     * 添加错误消息
     *
     * @param message 消息
     * @return 处理结果
     */
    public LLMMessage addErrorMessage(String message) {
        LLMMessage result = LLMMessage.error(message);
        this.addMessage(result);
        return result;
    }

    /**
     * 添加消息
     *
     * @param message 消息
     */
    public void addMessage(LLMMessage message) {
        this.runOnFx(() -> this.addMessageOnFx(message));
    }

    private void addMessageOnFx(LLMMessage message) {
        boolean shouldScroll = this.autoScroll && !this.userScrolling;
        this.addItem(message);
        this.notifyMessageUpdated();
        if (shouldScroll) {
            this.scheduleScrollToBottom();
        }
        this.scheduleMessageLayoutRefresh();
    }

    /**
     * 移除一条消息（如瞬时系统提示）。
     *
     * @param message 消息
     */
    public void removeMessage(LLMMessage message) {
        if (message == null) {
            return;
        }
        this.runOnFx(() -> {
            this.removeItem(message);
            this.notifyMessageUpdated();
            this.scheduleMessageLayoutRefresh();
        });
    }

    /**
     * 追加消息
     *
     * @param message 消息
     * @param text 文本
     */
    public void appendMessage(LLMMessage message, String text) {
        if (message == null || StringUtil.isBlank(text)) {
            return;
        }
        this.pendingAppends.offer(new MessageAppend(message, text, false));
        this.scheduleAppendFlush();
    }

    /**
     * 追加Thinking
     *
     * @param message 消息
     * @param text 文本
     */
    public void appendThinking(LLMMessage message, String text) {
        if (message == null || StringUtil.isBlank(text)) {
            return;
        }
        this.pendingAppends.offer(new MessageAppend(message, text, true));
        this.scheduleAppendFlush();
    }

    /**
     * 覆盖已有消息内容
     *
     * @param message 目标消息
     * @param text    新内容
     */
    public void replaceMessage(LLMMessage message, String text) {
        if (message == null) {
            return;
        }
        this.runOnFx(() -> {
            // 先按序应用此前排队的流式片段，避免替换后被延迟的旧片段追加回正文
            this.drainPendingAppends();
            boolean shouldScroll = this.autoScroll && !this.userScrolling;
            message.replaceMessage(text);
            this.notifyMessageUpdated();
            if (shouldScroll) {
                this.scheduleScrollToBottom();
            }
        });
    }

    /**
     * Replaces the thinking content of an existing message.
     *
     * @param message target message
     * @param text    new thinking content
     */
    public void replaceThinking(LLMMessage message, String text) {
        if (message == null) {
            return;
        }
        this.runOnFx(() -> {
            this.drainPendingAppends();
            boolean shouldScroll = this.autoScroll && !this.userScrolling;
            message.replaceThinking(text);
            this.notifyMessageUpdated();
            if (shouldScroll) {
                this.scheduleScrollToBottom();
            }
        });
    }

    /**
     * Replaces the composite-agent execution trace of an existing message.
     *
     * @param message target message
     * @param text    formatted trace
     */
    public void replaceAgentTrace(LLMMessage message, String text) {
        if (message == null) {
            return;
        }
        this.pendingAgentTraces.offer(new AgentTraceUpdate(message, text));
        this.scheduleAgentTraceFlush();
    }

    /**
     * 清空Messages
     */
    public void clearMessages() {
        this.runOnFx(() -> {
            this.discardPendingAppends();
            this.pendingAgentTraces.clear();
            this.clearItems();
            this.resetScrollState();
        });
    }

    /**
     * 初始化全量消息，用于会话恢复
     *
     * @param messages 完整消息列表
     */
    public void setMessages(List<LLMMessage> messages) {
        this.runOnFx(() -> {
            this.discardPendingAppends();
            this.pendingAgentTraces.clear();
            this.setItem(CollectionUtil.isEmpty(messages) ? List.of() : List.copyOf(messages));
            this.resetScrollState();
            // 全程贴底：layoutChildren 与 max 监听会把 value 顶到 max，视口底部始终是最新消息。
            // 富文本渲染会让内容从估算高度膨胀到真实高度，但 value 始终跟随 max，
            // 用户看到的底部内容稳定，不会「停在顶部再弹到底」。
            this.scrollToBottom();
        });
    }

    /**
     * 获取Messages
     *
     * @return 获取到的Messages
     */
    public List<LLMMessage> getMessages() {
        return this.callOnFx(() -> {
            this.drainPendingAppends();
            this.drainPendingAgentTraces();
            return List.copyOf(this.getItems());
        });
    }

    /**
     * 执行flush消息Updates处理
     */
    public void flushMessageUpdates() {
        this.runOnFx(() -> {
            boolean shouldScroll = this.autoScroll && !this.userScrolling;
            boolean updated = this.drainPendingAppends();
            updated |= this.drainPendingAgentTraces();
            if (updated) {
                this.notifyMessageUpdated();
                if (shouldScroll) {
                    this.scheduleScrollToBottom();
                }
            }
        });
    }

    /**
     * 设置消息变更处理器
     *
     * @param messageUpdateHandler 消息变更处理器
     */
    public void setMessageUpdateHandler(Runnable messageUpdateHandler) {
        this.messageUpdateHandler = messageUpdateHandler;
    }

    /**
     * Updates whether thinking sections are rendered in message cells.
     *
     * @param visible whether to show thinking
     */
    public void setThinkingVisible(boolean visible) {
        if (this.thinkingVisible.get() != visible) {
            this.thinkingVisible.set(visible);
            this.refresh();
            this.resetMessageCellSizes();
        }
    }

    /**
     * 通知消息Updated
     */
    private void notifyMessageUpdated() {
        if (this.messageUpdateHandler != null) {
            this.messageUpdateHandler.run();
        }
    }

    /**
     * 重置Scroll状态
     */
    private void resetScrollState() {
        this.userScrollActivity++;
        this.userScrolling = false;
        this.manualScrollLatched = false;
        this.autoScroll = true;
    }

    private final ConcurrentLinkedQueue<MessageAppend> pendingAppends = new ConcurrentLinkedQueue<>();

    private final ConcurrentLinkedQueue<AgentTraceUpdate> pendingAgentTraces = new ConcurrentLinkedQueue<>();

    private final AtomicBoolean appendFlushScheduled = new AtomicBoolean();

    private final AtomicBoolean agentTraceFlushScheduled = new AtomicBoolean();

    /**
     * 确保任务在 JavaFX 线程执行；调用线程不是 FX 线程时阻塞等待结果。
     */
    private void runOnFx(Runnable task) {
        FXUtil.runWait(task);
    }

    /**
     * 在 JavaFX 线程取值；调用线程不是 FX 线程时阻塞等待结果。
     */
    private <T> T callOnFx(Supplier<T> task) {
        if (Platform.isFxApplicationThread()) {
            return task.get();
        }
        AtomicReference<T> result = new AtomicReference<>();
        FXUtil.runWait(() -> result.set(task.get()));
        return result.get();
    }

    private boolean scrollToBottomScheduled;

    private boolean messageLayoutRefreshScheduled;

    private ScrollBar verticalScrollBar;

    private boolean autoScroll = true;

    private boolean userScrolling;

    private boolean manualScrollLatched;

    private boolean scrollingTowardBottom;

    private boolean scrollBarReleased;

    private int userScrollActivity;

    private final ChangeListener<Number> scrollBarValueListener = (observable, oldValue, newValue) -> {
        if (this.userScrolling && this.verticalScrollBar != null) {
            // 内容增长也会改变滚动条数值，只有用户离开底部时才锁定手动模式。
            // 手动模式只能在用户明确向下回到底部或拖动滚动条回到底部后解除。
            if (!this.isAtBottom(this.verticalScrollBar)) {
                this.manualScrollLatched = true;
                this.autoScroll = false;
            }
        }
    };

    /**
     * VirtualFlow 测量 cell 高度时会剧烈重写 scrollBar.max。若此刻处于自动贴底状态，
     * value 必须跟着新 max 走，否则会停在旧位置，视觉上就是「先到底、再往上跳一下」。
     * 鼠标移入触发再次布局才重新贴底，与此吻合。
     */
    private final ChangeListener<Number> scrollBarMaxListener = (observable, oldValue, newValue) -> {
        if (!this.autoScroll || this.userScrolling || this.verticalScrollBar == null) {
            return;
        }
        ScrollBar bar = this.verticalScrollBar;
        // 无条件贴底：VirtualFlow 测量期会在「cell 计数」和「归一化坐标」之间反复切换。
        // 切到小坐标时 value 会短暂大于 max，若用 value < max 判断就会漏掉这次
        // 跟随，视口停在旧位置、闪一下后才被 layoutChildren 拉回。所以只要能滚动就顶到 max，
        // 不比较 value 大小。注意这里不调用 requestLayout——实测它会放大 max 的抖动次数。
        if (this.canScroll(bar)) {
            bar.setValue(bar.getMax());
        }
    };

    private final EventHandler<MouseEvent> scrollBarPressedHandler = event -> this.beginUserScroll();

    private final EventHandler<MouseEvent> scrollBarReleasedHandler = event -> {
        this.scrollBarReleased = true;
        this.endUserScrollLater();
    };

    /**
     * 滚动到底部，并恢复自动跟随
     */
    public void scrollToBottom() {
        this.autoScroll = true;
        this.userScrolling = false;
        this.manualScrollLatched = false;
        this.scrollingTowardBottom = false;
        this.scrollBarReleased = false;
        this.userScrollActivity++;
        this.scheduleScrollToBottom();
    }

    /**
     * 调度ScrollToBottom
     */
    private void scheduleScrollToBottom() {
        if (this.scrollToBottomScheduled) {
            return;
        }
        this.scrollToBottomScheduled = true;
        FXUtil.runLater(() -> {
            this.scrollToBottomScheduled = false;
            if (!this.autoScroll || this.userScrolling) {
                return;
            }
            ScrollBar scrollBar = this.verticalScrollBar;
            if (scrollBar == null) {
                scrollBar = this.getVerticalScrollBar();
            }
            if (scrollBar != null) {
                if (this.canScroll(scrollBar) && scrollBar.getValue() < scrollBar.getMax()) {
                    scrollBar.setValue(scrollBar.getMax());
                }
            } else {
                int lastIndex = this.getItems().size() - 1;
                if (lastIndex >= 0) {
                    super.scrollTo(lastIndex);
                }
            }
        });
    }

    /**
     * 调度AppendFlush：投递到下一界面脉冲合并执行，避免每个 token 都同步往返 FX 线程。
     * 队列刷新始终在 FX 线程执行，流式回调线程只负责入队。
     */
    private void scheduleAppendFlush() {
        if (this.appendFlushScheduled.compareAndSet(false, true)) {
            Platform.runLater(this::flushScheduledAppends);
        }
    }

    /**
     * 调度 Agent 轨迹刷新到下一界面脉冲合并执行。
     */
    private void scheduleAgentTraceFlush() {
        if (this.agentTraceFlushScheduled.compareAndSet(false, true)) {
            Platform.runLater(this::flushScheduledAgentTraces);
        }
    }

    /**
     * 调度消息LayoutRefresh
     */
    private void scheduleMessageLayoutRefresh() {
        if (this.messageLayoutRefreshScheduled) {
            return;
        }
        this.messageLayoutRefreshScheduled = true;
        Platform.runLater(() -> {
            this.messageLayoutRefreshScheduled = false;
            if (this.getScene() == null) {
                return;
            }
            this.refresh();
            if (this.autoScroll && !this.userScrolling) {
                this.scheduleScrollToBottom();
            }
        });
    }

    /**
     * 重置消息单元格Sizes
     */
    private void resetMessageCellSizes() {
        if (this.getSkin() instanceof LLMListViewSkin skin) {
            skin.resetCellSizeEstimates();
        }
        this.scheduleMessageLayoutRefresh();
    }

    /**
     * 折叠状态改变后重新测量消息单元格。
     *
     * @param cell 单元格
     */
    void refreshMessageLayoutForFold(LLMMessageCell cell) {
        if (LLMDiagnostics.ENABLED) {
            LLMDiagnostics.event("REFRESH_CELL_LAYOUT idx=" + (cell == null ? -1 : cell.getIndex())
                    + " h=" + (cell == null ? -1 : cell.getHeight())
                    + " autoFollow=" + this.isAutoFollowEnabled());
        }
        if (this.getSkin() instanceof LLMListViewSkin skin) {
            skin.refreshCellLayout(cell);
        } else if (cell != null) {
            cell.requestLayout();
        }
        this.requestLayout();
        if (this.autoScroll && !this.userScrolling) {
            this.scheduleScrollToBottom();
        }
    }

    /**
     * 执行下一次脉冲的流式片段刷新。
     */
    private void flushScheduledAppends() {
        this.appendFlushScheduled.set(false);
        boolean shouldScroll = this.autoScroll && !this.userScrolling;
        boolean updated = this.drainPendingAppends();
        if (!this.pendingAppends.isEmpty()) {
            this.scheduleAppendFlush();
        }
        if (updated) {
            this.notifyMessageUpdated();
            if (shouldScroll) {
                this.scheduleScrollToBottom();
            }
        }
    }

    /**
     * 合并应用当前队列中的所有流式片段，必须在 FX 线程调用。
     *
     * @return 是否有内容被应用
     */
    private boolean drainPendingAppends() {
        LLMMessage message = null;
        boolean thinking = false;
        StringBuilder text = new StringBuilder();
        boolean updated = false;
        MessageAppend append;
        while ((append = this.pendingAppends.poll()) != null) {
            if (message != null && (message != append.message() || thinking != append.thinking())) {
                this.applyAppend(message, thinking, text.toString());
                text.setLength(0);
                updated = true;
            }
            message = append.message();
            thinking = append.thinking();
            text.append(append.text());
        }
        if (message != null && !text.isEmpty()) {
            this.applyAppend(message, thinking, text.toString());
            updated = true;
        }
        return updated;
    }

    /**
     * 应用合并后的流式片段。
     *
     * @param message  目标消息
     * @param thinking 是否为思考链
     * @param text     合并文本
     */
    private void applyAppend(LLMMessage message, boolean thinking, String text) {
        if (thinking) {
            message.appendThinking(text);
        } else {
            message.appendMessage(text);
        }
    }

    /**
     * 执行discardPendingAppends处理
     */
    private void discardPendingAppends() {
        this.pendingAppends.clear();
    }

    /**
     * 执行下一次脉冲的 Agent 轨迹刷新。
     */
    private void flushScheduledAgentTraces() {
        this.agentTraceFlushScheduled.set(false);
        boolean shouldScroll = this.autoScroll && !this.userScrolling;
        boolean updated = this.drainPendingAgentTraces();
        if (!this.pendingAgentTraces.isEmpty()) {
            this.scheduleAgentTraceFlush();
        }
        if (updated) {
            this.notifyMessageUpdated();
            if (shouldScroll) {
                this.scheduleScrollToBottom();
            }
        }
    }

    /**
     * 合并应用当前队列中的所有 Agent 轨迹更新，必须在 FX 线程调用。
     *
     * @return 是否有内容被应用
     */
    private boolean drainPendingAgentTraces() {
        LinkedHashMap<LLMMessage, String> updates = new LinkedHashMap<>();
        AgentTraceUpdate update;
        while ((update = this.pendingAgentTraces.poll()) != null) {
            updates.put(update.message(), update.text());
        }
        if (updates.isEmpty()) {
            return false;
        }
        updates.forEach((message, text) -> message.replaceAgentTrace(text));
        return true;
    }

    private record MessageAppend(LLMMessage message, String text, boolean thinking) {
    }

    private record AgentTraceUpdate(LLMMessage message, String text) {
    }

    /**
     * 执行installScrollBar监听器处理
     */
    private void installScrollBarListener() {
        ScrollBar current = this.getVerticalScrollBar();
        if (current == this.verticalScrollBar) {
            return;
        }
        if (this.verticalScrollBar != null) {
            this.verticalScrollBar.valueProperty().removeListener(this.scrollBarValueListener);
            this.verticalScrollBar.maxProperty().removeListener(this.scrollBarMaxListener);
            this.verticalScrollBar.removeEventFilter(MouseEvent.MOUSE_PRESSED, this.scrollBarPressedHandler);
            this.verticalScrollBar.removeEventFilter(MouseEvent.MOUSE_RELEASED, this.scrollBarReleasedHandler);
        }
        this.verticalScrollBar = current;
        if (current != null) {
            current.valueProperty().addListener(this.scrollBarValueListener);
            current.maxProperty().addListener(this.scrollBarMaxListener);
            current.addEventFilter(MouseEvent.MOUSE_PRESSED, this.scrollBarPressedHandler);
            current.addEventFilter(MouseEvent.MOUSE_RELEASED, this.scrollBarReleasedHandler);
        }
    }

    /**
     * 获取VerticalScrollBar
     *
     * @return 获取到的VerticalScrollBar
     */
    private ScrollBar getVerticalScrollBar() {
        if (this.getSkin() instanceof LLMListViewSkin skin) {
            return skin.getVerticalScrollBar();
        }
        return FXUtil.getVScrollBar(this);
    }

    /**
     * 执行on用户Scroll处理
     *
     * @param event 事件
     */
    private void onUserScroll(ScrollEvent event) {
        this.beginUserScroll();
        if (event.getDeltaY() > 0) {
            this.autoScroll = false;
            this.manualScrollLatched = true;
        } else if (event.getDeltaY() < 0) {
            this.scrollingTowardBottom = true;
        }
        this.endUserScrollLater();
    }

    /**
     * 执行begin用户Scroll处理
     */
    private void beginUserScroll() {
        this.userScrolling = true;
        this.scrollingTowardBottom = false;
        this.scrollBarReleased = false;
        this.userScrollActivity++;
    }

    /**
     * 执行end用户ScrollLater处理
     */
    private void endUserScrollLater() {
        int activity = this.userScrollActivity;
        Platform.runLater(() -> {
            if (activity != this.userScrollActivity) {
                return;
            }
            this.userScrolling = false;
            if (this.verticalScrollBar != null) {
                boolean atBottom = this.isAtBottom(this.verticalScrollBar);
                boolean returnedToBottom = atBottom
                        && (this.scrollingTowardBottom || this.scrollBarReleased);
                if (returnedToBottom) {
                    this.manualScrollLatched = false;
                    this.autoScroll = true;
                } else if (!this.manualScrollLatched) {
                    this.autoScroll = atBottom;
                }
            }
            this.scrollingTowardBottom = false;
            this.scrollBarReleased = false;
        });
    }

    /**
     * 判断内容是否超过一屏（可滚动）
     *
     * @param scrollBar 垂直滚动条
     * @return 结果
     */
    private boolean canScroll(ScrollBar scrollBar) {
        // 滚动条隐藏（内容不足一屏）时 VirtualFlow 不会把 max 归一为 1，max 仍是单元格数量，
        // 若据此判定可滚动会把 value 写成 cellCount、驱动出越界 position，造成消息偶尔被拉下再弹回。
        return scrollBar != null && scrollBar.isVisible()
                && scrollBar.getMax() > scrollBar.getVisibleAmount();
    }

    /**
     * 判断是否为位置Bottom
     *
     * @param scrollBar scrollBar
     * @return 是否满足条件
     */
    private boolean isAtBottom(ScrollBar scrollBar) {
        double range = scrollBar.getMax() - scrollBar.getMin();
        if (range <= 0 || scrollBar.getVisibleAmount() >= range - range * BOTTOM_TOLERANCE) {
            return true;
        }
        return scrollBar.getValue() >= scrollBar.getMax() - range * BOTTOM_TOLERANCE;
    }

    /**
     * 判断是否为AutoScrollEnabled
     *
     * @return 是否满足条件
     */
    boolean isAutoScrollEnabled() {
        return this.autoScroll;
    }

    /**
     * 是否处于自动贴底且未被用户手动滚动打断的状态
     *
     * @return 是否自动跟随底部
     */
    boolean isAutoFollowEnabled() {
        return this.autoScroll && !this.userScrolling;
    }

}
