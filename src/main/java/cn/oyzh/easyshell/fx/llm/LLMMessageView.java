package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.EditorFold;
import cn.oyzh.fx.editor.incubator.EditorHeading;
import cn.oyzh.fx.editor.incubator.EditorSkin;
import cn.oyzh.fx.editor.incubator.EditorSyntaxAsyncStrategy;
import cn.oyzh.fx.editor.incubator.EditorSyntaxDecorator;
import cn.oyzh.fx.editor.incubator.EditorSyntaxStrategy;
import cn.oyzh.fx.editor.incubator.control.LLMEditor;
import cn.oyzh.fx.plus.menu.MenuItemManager;
import cn.oyzh.fx.plus.theme.ThemeManager;
import cn.oyzh.fx.plus.theme.ThemeStyle;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import com.sun.jfx.incubator.scene.control.richtext.VFlow;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.MenuItem;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Border;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * 只读消息视图，基于 {@link LLMEditor}，支持选择、复制、语法高亮与表情符号。
 * <p>
 * 消息列表使用虚拟滚动，消息高度由其内容决定，因此这里需要自行计算首选高度：
 * 宽度未知时用纯文本测量估算；实际布局后再从内部 {@link VFlow} 读取精确高度并修正。
 * 由于消息会流式追加，内容更新会按界面脉冲合并，语法着色在后台执行，避免阻塞界面。
 *
 * @author oyzh
 * @since 2026-11-06
 */
public final class LLMMessageView extends LLMEditor {

    private static final Color THINKING_LIGHT_COLOR = Color.web("#6E7781");

    private static final Color THINKING_DARK_COLOR = Color.web("#8B949E");

    private static final Color COMMAND_SUCCESS_LIGHT_COLOR = Color.web("#0969DA");

    private static final Color COMMAND_SUCCESS_DARK_COLOR = Color.web("#58A6FF");

    private static final Color COMMAND_FAILURE_LIGHT_COLOR = Color.web("#CF222E");

    private static final Color COMMAND_FAILURE_DARK_COLOR = Color.web("#FF7B72");

    private static final Color COMMAND_PARTIAL_LIGHT_COLOR = Color.web("#9A6700");

    private static final Color COMMAND_PARTIAL_DARK_COLOR = Color.web("#D29922");

    private static final Color COMMAND_MUTED_LIGHT_COLOR = Color.web("#6E7781");

    private static final Color COMMAND_MUTED_DARK_COLOR = Color.web("#8B949E");

    /**
     * 默认高度
     */
    private static final double DEFAULT_HEIGHT = 20;

    /**
     * 文本测量器
     */
    private final Text measurer = new Text();

    /**
     * 测量宽度，由单元格绑定为控件最大宽度
     */
    private final DoubleProperty measurementWidth = new SimpleDoubleProperty(-1);

    /**
     * 已测量的宽度
     */
    private double measuredWidth = -1;

    /**
     * 已测量的高度
     */
    private double measuredHeight = DEFAULT_HEIGHT;

    /**
     * 已测量的首选宽度
     */
    private double measuredPrefWidth = -1;

    /**
     * 待更新文本
     */
    private String pendingText;

    /**
     * 待更新格式
     */
    private EditorFormatType pendingFormat;

    /**
     * 是否折叠已结束的思考链
     */
    private boolean pendingThinkingCollapsed;

    /**
     * 是否把思考链 / Agent 执行轨迹整段作为可折叠过程区
     */
    private boolean pendingFoldReasoning;

    /**
     * 内容更新是否已调度
     */
    private boolean updateScheduled;

    /**
     * 消息代次。单元格复用绑定新消息时递增，用于让上一条消息残留的异步渲染任务失效。
     * 延迟任务捕获自身代次，执行时若与当前代次不一致则直接丢弃，避免旧内容串台。
     */
    private long generation;

    /**
     * 流式渲染节流窗口（毫秒）
     */
    private static final long THROTTLE_MS = 120L;

    /**
     * Markdown 结构未闭合时最多连续延后的次数，之后强制渲染，保证最终内容一定显示
     */
    private static final int MAX_STRUCTURE_DEFERRALS = 8;

    /**
     * 因结构未闭合而连续延后的次数
     */
    private int structureDeferrals;

    /**
     * 上次实际执行 apply 的时间（System.nanoTime）
     */
    private long lastApplyNanos = Long.MIN_VALUE;

    /**
     * 高度修正是否已调度
     */
    private boolean refineScheduled;

    /**
     * 折叠状态变化处理器
     */
    private Consumer<List<EditorFold>> foldChangeHandler;

    /**
     * 实际渲染高度变化处理器。单元格注册它以便在富文本高度超过估算值时，
     * 让列表重新测量该单元格，避免正文和 meta 溢出气泡。
     */
    private Runnable heightChangeHandler;

    /**
     * 外部提供的折叠状态
     */
    private Map<String, Boolean> foldStates = Map.of();

    /**
     * 构造LLMMessageView实例
     */
    public LLMMessageView() {
        this.getStyleClass().add("llm-message-text");
        this.setEditable(false);
        this.setWrapText(true);
        this.hideLineNum();
        this.setHighlightCurrentParagraph(false);
        this.setContentPadding(Insets.EMPTY);
        this.setBorder(Border.EMPTY);
        this.setMinWidth(0);
        this.setMaxWidth(Double.MAX_VALUE);
        this.setFocusTraversable(true);
        this.setUseContentHeight(true);
        this.setFormatType(EditorFormatType.LLM_CHAT);
        // 消息内容会频繁流式更新，着色统一放到后台执行
        if (this.getSyntaxDecorator() instanceof EditorSyntaxDecorator decorator) {
            decorator.setSyntaxStrategy(EditorSyntaxStrategy.ASYNC);
            decorator.setSyntaxAsyncStrategy(EditorSyntaxAsyncStrategy.ALWAYS);
        }
        this.measurementWidth.addListener((observable, oldValue, newValue) -> this.invalidateSize());
        this.fontProperty().addListener((observable, oldValue, newValue) -> this.invalidateSize());
        this.addEventFilter(ScrollEvent.SCROLL, this::forwardScroll);
    }

    /**
     * 设置消息内容
     *
     * @param text       消息内容
     * @param formatType 内容格式
     */
    public void setMessage(String text, EditorFormatType formatType) {
        this.setMessage(text, formatType, false, false);
    }

    /**
     * 设置消息内容。
     *
     * @param text              消息内容
     * @param formatType        内容格式
     * @param thinkingCollapsed 是否折叠已结束的思考链
     */
    public void setMessage(String text, EditorFormatType formatType, boolean thinkingCollapsed) {
        this.setMessage(text, formatType, thinkingCollapsed, false);
    }

    /**
     * 设置消息内容。
     *
     * @param text              消息内容
     * @param formatType        内容格式
     * @param thinkingCollapsed 是否折叠已结束的思考链
     * @param foldReasoning     是否把过程区（思考链 / Agent 轨迹）整段折叠为单行摘要
     */
    public void setMessage(String text, EditorFormatType formatType, boolean thinkingCollapsed,
                           boolean foldReasoning) {
        this.pendingText = text == null ? "" : text;
        this.pendingFormat = formatType == null ? EditorFormatType.RAW : formatType;
        this.pendingThinkingCollapsed = thinkingCollapsed;
        this.pendingFoldReasoning = foldReasoning;
        if (this.updateScheduled) {
            return;
        }
        this.updateScheduled = true;
        // 捕获当前代次：单元格复用后本任务会被判定为过期并丢弃
        long capturedGeneration = this.generation;
        FXUtil.runLater(() -> this.flushScheduledMessage(capturedGeneration));
    }

    /**
     * 执行排队的渲染任务。仅当代次未变时才真正渲染，避免单元格复用后的旧内容串台。
     * 流式更新按节流窗口合并；Markdown 结构未闭合时延后到下一脉冲再判定，
     * 但连续延后不超过上限，保证最终内容一定渲染。
     *
     * @param capturedGeneration 任务排队时的代次
     */
    private void flushScheduledMessage(long capturedGeneration) {
        if (capturedGeneration != this.generation) {
            // 已切换到新消息，丢弃这次过期渲染。不碰 updateScheduled，
            // 因为新消息的 setMessageNow 已重置它，且可能有新任务正在排队。
            return;
        }
        long now = System.nanoTime();
        long elapsedMillis = this.lastApplyNanos == Long.MIN_VALUE
                ? Long.MAX_VALUE
                : (now - this.lastApplyNanos) / 1_000_000L;
        String text = this.pendingText == null ? "" : this.pendingText;
        boolean needMoreWait;
        if (elapsedMillis < THROTTLE_MS) {
            // 节流窗口未满，等下一脉冲重新判定
            needMoreWait = true;
        } else if (this.structureDeferrals < MAX_STRUCTURE_DEFERRALS
                && !LLMMarkdownStructureUtil.isComplete(text)) {
            // 窗口已满但 Markdown 结构未闭合（半截代码块/粗体），再多等几帧，
            // 让解析落在结构完整的时刻，避免布局抖动
            this.structureDeferrals++;
            needMoreWait = true;
        } else {
            needMoreWait = false;
        }
        if (needMoreWait) {
            // 复用同一代次继续排队，pendingText 每帧都会被最新的 setMessage 刷新
            FXUtil.runLater(() -> this.flushScheduledMessage(capturedGeneration));
            return;
        }
        // 落渲染：窗口已满且结构完整，或延后已达上限（保证最终内容一定显示）
        this.structureDeferrals = 0;
        this.lastApplyNanos = now;
        this.updateScheduled = false;
        this.applyMessage(true);
    }

    /**
     * 立即设置消息内容，用于单元格首次显示，保证测量时内容已就绪
     *
     * @param text       消息内容
     * @param formatType 内容格式
     */
    public void setMessageNow(String text, EditorFormatType formatType) {
        this.setMessageNow(text, formatType, false, false);
    }

    /**
     * 立即设置消息内容，用于单元格首次显示。
     *
     * @param text              消息内容
     * @param formatType        内容格式
     * @param thinkingCollapsed 是否折叠已结束的思考链
     */
    public void setMessageNow(String text, EditorFormatType formatType,
                              boolean thinkingCollapsed) {
        this.setMessageNow(text, formatType, thinkingCollapsed, false);
    }

    /**
     * 立即设置消息内容，用于单元格首次显示。
     *
     * @param text              消息内容
     * @param formatType        内容格式
     * @param thinkingCollapsed 是否折叠已结束的思考链
     * @param foldReasoning     是否把过程区（思考链 / Agent 轨迹）整段折叠为单行摘要
     */
    public void setMessageNow(String text, EditorFormatType formatType,
                              boolean thinkingCollapsed, boolean foldReasoning) {
        // 递增代次：让上一条消息残留的延迟渲染任务全部失效，杜绝串台
        this.generation++;
        this.updateScheduled = false;
        this.structureDeferrals = 0;
        this.lastApplyNanos = Long.MIN_VALUE;
        this.pendingText = text == null ? "" : text;
        this.pendingFormat = formatType == null ? EditorFormatType.RAW : formatType;
        this.pendingThinkingCollapsed = thinkingCollapsed;
        this.pendingFoldReasoning = foldReasoning;
        this.applyMessage(false);
    }

    /**
     * 应用待更新消息
     *
     * @param notifyFoldChanges notifyFoldChanges
     */
    private void applyMessage(boolean notifyFoldChanges) {
        String text = this.pendingText == null ? "" : this.pendingText;
        EditorFormatType formatType = this.pendingFormat == null ? EditorFormatType.RAW : this.pendingFormat;
        // 用 plainText() 比较，避免 CodeArea.getText() 导出富文本结构带来的额外开销
        boolean textChanged = !StringUtil.equals(text, this.plainText());
        boolean formatChanged = this.getFormatType() != formatType;
        if (textChanged) {
            this.showData(text, formatType);
        } else if (formatChanged) {
            this.setFormatType(formatType);
        }
        boolean foldsChanged = this.applyThinkingFolds(text,
                this.pendingThinkingCollapsed, notifyFoldChanges, this.pendingFoldReasoning);
        if (textChanged || formatChanged || foldsChanged) {
            this.invalidateSize();
        }
    }

    /**
     * 设置折叠状态变化处理器。
     *
     * @param handler 处理器
     */
    public void setFoldChangeHandler(Consumer<List<EditorFold>> handler) {
        this.foldChangeHandler = handler;
    }

    /**
     * 设置外部折叠状态。
     *
     * @param states 折叠状态
     */
    public void setFoldStates(Map<String, Boolean> states) {
        if (states == null || states.isEmpty()) {
            this.foldStates = Map.of();
            return;
        }
        // 单元格重复传入同一份不可变状态快照时直接复用，避免每次流式刷新都复制 map
        if (states == this.foldStates) {
            return;
        }
        this.foldStates = Map.copyOf(states);
    }

    /**
     * 根据思考链标题计算可折叠段落。
     *
     * @param text      消息内容
     * @param collapsed 是否折叠
     * @param notifyFoldChanges notifyFoldChanges
     * @param foldReasoning 是否把思考链 / Agent 轨迹整段折叠为过程摘要
     */
    private boolean applyThinkingFolds(String text, boolean collapsed,
                                       boolean notifyFoldChanges, boolean foldReasoning) {
        String commandHeader = "### " + I18nResourceBundle.i18nString(
                "shell.llm.agent.trace.command");
        String commandGroupHeader = "### " + I18nResourceBundle.i18nString(
                "shell.llm.agent.trace.command.group");
        // 流式思考期间不扫描全文；只有命令轨迹出现时才提前建立折叠块。
        if (StringUtil.isBlank(text)
                || (!collapsed && !text.contains(commandHeader)
                && !text.contains(commandGroupHeader))) {
            return this.updateBlocks(List.of(), List.of(), notifyFoldChanges);
        }
        String thinkingHeader = "**" + ShellI18nHelper.thinkingLabel() + "**";
        String resultHeader = "**" + I18nResourceBundle.i18nString(
                "shell.llm.agent.trace.result") + "**";
        String errorHeader = "**" + I18nResourceBundle.i18nString(
                "shell.llm.agent.trace.error") + "**";
        String answerHeader = "**" + ShellI18nHelper.answerLabel() + "**";
        String[] lines = text.split("\\R", -1);
        List<EditorHeading> headings = new ArrayList<>();
        List<EditorFold> folds = new ArrayList<>();
        int foldIndex = 0;
        for (int i = 0; i < lines.length; i++) {
            String line = lines[i].strip();
            if (line.startsWith("### ") && line.length() > 4) {
                headings.add(new EditorHeading(i, line.substring(4).strip(),
                        "editor-block-heading-major"));
            } else if (line.length() > 4 && line.startsWith("**") && line.endsWith("**")) {
                headings.add(new EditorHeading(i,
                        line.substring(2, line.length() - 2).strip(),
                        "editor-block-heading-section"));
            }
        }
        // 思考结束后把整段过程（思考链 / Agent 轨迹标题、目标、耗时、结果、错误等）
        // 折叠成一个摘要块，默认只展示最终回答，展开后再看完整过程结构，避免过程内容挤占正文。
        if (collapsed && foldReasoning) {
            int answerLine = -1;
            for (int i = 0; i < lines.length; i++) {
                if (answerHeader.equals(lines[i].strip())) {
                    answerLine = i;
                    break;
                }
            }
            int end = answerLine >= 0 ? answerLine - 1 : lines.length - 1;
            while (end >= 0) {
                String stripped = lines[end].strip();
                if (stripped.isEmpty() || "---".equals(stripped)) {
                    end--;
                } else {
                    break;
                }
            }
            if (end >= 0) {
                boolean hasHeading = false;
                boolean hasNonCommandHeading = false;
                String commandTitle = null;
                for (int i = 0; i <= end; i++) {
                    String line = lines[i].strip();
                    if (!line.startsWith("### ") || line.length() <= 4) {
                        continue;
                    }
                    hasHeading = true;
                    if (line.startsWith(commandHeader) || line.startsWith(commandGroupHeader)) {
                        if (commandTitle == null) {
                            commandTitle = line.substring(4).strip();
                        }
                    } else {
                        hasNonCommandHeading = true;
                    }
                }
                boolean commandOnly = hasHeading && !hasNonCommandHeading && commandTitle != null;
                String title;
                Color bodyColor = null;
                Color indicatorColor = null;
                if (commandOnly) {
                    title = commandTitle;
                    indicatorColor = commandIndicatorColor(lines, 0, end);
                } else if (hasHeading) {
                    title = I18nResourceBundle.i18nString("shell.llm.agent.trace");
                } else {
                    title = ShellI18nHelper.thinkingLabel();
                    bodyColor = thinkingColor();
                }
                String id = "thinking-collapsed-" + foldIndex++;
                boolean foldCollapsed = this.foldStates.getOrDefault(id, true);
                folds.add(new EditorFold(id, 0, end, title, foldCollapsed,
                        bodyColor, indicatorColor));
                return this.updateBlocks(headings, folds, notifyFoldChanges);
            }
        }
        // 本地命令区块始终可折叠，默认折叠，保留用户手工展开状态。
        for (int start = 0; start < lines.length; start++) {
            String line = lines[start].strip();
            if (!line.startsWith(commandHeader)
                    && !line.startsWith(commandGroupHeader)) {
                continue;
            }
            int end = lines.length - 1;
            for (int next = start + 1; next < lines.length; next++) {
                String nextLine = lines[next].strip();
                if (answerHeader.equals(nextLine) || "---".equals(nextLine)
                        || nextLine.startsWith("### ")) {
                    end = next - 1;
                    break;
                }
            }
            String id = "tool-collapsed-" + foldIndex++;
            boolean foldCollapsed = this.foldStates.getOrDefault(id, true);
            String title = line.length() > 4 ? line.substring(4).strip() : line;
            folds.add(new EditorFold(id, start, Math.max(start, end),
                    title, foldCollapsed, null,
                    commandIndicatorColor(lines, start, end)));
            start = end;
        }
        // 流式思考期间不扫描思考链，结束后再按标识恢复展开状态。
        if (collapsed) {
            for (int start = 0; start < lines.length; start++) {
                if (!thinkingHeader.equals(lines[start].strip())) {
                    continue;
                }
                int end = lines.length - 1;
                for (int next = start + 1; next < lines.length; next++) {
                    String line = lines[next].strip();
                    if (resultHeader.equals(line) || errorHeader.equals(line)
                            || answerHeader.equals(line) || "---".equals(line)
                            || line.startsWith("### ")) {
                        end = next - 1;
                        break;
                    }
                }
                String id = "thinking-collapsed-" + foldIndex++;
                boolean foldCollapsed = this.foldStates.getOrDefault(id, collapsed);
                folds.add(new EditorFold(id, start, Math.max(start, end),
                        ShellI18nHelper.thinkingLabel(), foldCollapsed, thinkingColor()));
                start = end;
            }
        }
        folds.sort(java.util.Comparator.comparingInt(EditorFold::startParagraph));
        return this.updateBlocks(headings, folds, notifyFoldChanges);
    }

    /**
     * 获取思考链正文颜色。
     *
     * @return 思考链正文颜色
     */
    private static Color thinkingColor() {
        return ThemeManager.isDarkMode() ? THINKING_DARK_COLOR : THINKING_LIGHT_COLOR;
    }

    /**
     * 命令组状态指示色：成功/运行中为蓝色，失败为红色，取消为灰色。
     *
     * @param lines 消息行
     * @param start 起始行
     * @param end   结束行
     * @return 颜色
     */
    private static Color commandIndicatorColor(String[] lines, int start, int end) {
        boolean success = false;
        boolean failed = false;
        boolean cancelled = true;
        for (int i = start + 1; i <= end; i++) {
            String line = lines[i].strip();
            if (line.startsWith("✗")) {
                failed = true;
            } else if (line.startsWith("✓")) {
                success = true;
            }
            if (!line.startsWith("−")) {
                cancelled = false;
            }
        }
        if (failed && success) {
            return ThemeManager.isDarkMode()
                    ? COMMAND_PARTIAL_DARK_COLOR
                    : COMMAND_PARTIAL_LIGHT_COLOR;
        }
        if (failed) {
            return ThemeManager.isDarkMode()
                    ? COMMAND_FAILURE_DARK_COLOR
                    : COMMAND_FAILURE_LIGHT_COLOR;
        }
        if (cancelled && end > start) {
            return ThemeManager.isDarkMode()
                    ? COMMAND_MUTED_DARK_COLOR
                    : COMMAND_MUTED_LIGHT_COLOR;
        }
        return ThemeManager.isDarkMode()
                ? COMMAND_SUCCESS_DARK_COLOR
                : COMMAND_SUCCESS_LIGHT_COLOR;
    }

    @Override
    public void changeTheme(ThemeStyle style) {
        super.changeTheme(style);
        if (this.pendingText != null
                && this.applyThinkingFolds(this.pendingText,
                this.pendingThinkingCollapsed, false, this.pendingFoldReasoning)) {
            this.invalidateSize();
        }
    }

    /**
     * 更新标题与折叠配置，并在可见范围变化时通知父列表重新测量单元格。
     *
     * @param headings 段落标题
     * @param folds 折叠配置
     * @param notifyFoldChanges notifyFoldChanges
     */
    private boolean updateBlocks(List<EditorHeading> headings,
                                 List<EditorFold> folds,
                                 boolean notifyFoldChanges) {
        List<EditorHeading> nextHeadings = headings == null ? List.of() : headings;
        List<EditorFold> nextFolds = folds == null ? List.of() : folds;
        // setBlocks 会触发全文重新着色与 VFlow 重新布局；流式刷新时标题/折叠未变化则跳过，
        // 否则每帧都做一次无意义的整篇解析与重排，造成卡顿和高度抖动。
        if (nextHeadings.equals(this.getHeadings())
                && nextFolds.equals(this.getFolds())) {
            return false;
        }
        List<EditorFold> previous = this.getFolds();
        this.setBlocks(nextHeadings, nextFolds);
        if (notifyFoldChanges && !previous.equals(this.getFolds())
                && this.foldChangeHandler != null) {
            this.foldChangeHandler.accept(this.getFolds());
        }
        return true;
    }

    /**
     * 重置测量结果
     */
    private void invalidateSize() {
        this.measuredWidth = -1;
        this.measuredPrefWidth = -1;
        this.requestLayout();
    }

    @Override
    public void toggleFold(String id) {
        super.toggleFold(id);
        // 同步外部折叠状态快照，保证下一次重建折叠配置时不会用旧状态覆盖用户刚切换的结果
        Map<String, Boolean> states = new HashMap<>();
        for (EditorFold fold : this.getFolds()) {
            states.put(fold.id(), fold.collapsed());
        }
        this.foldStates = Map.copyOf(states);
        this.invalidateSize();
        if (this.foldChangeHandler != null) {
            this.foldChangeHandler.accept(this.getFolds());
        }
    }

    /**
     * 获取测量宽度属性
     *
     * @return 测量宽度属性
     */
    public DoubleProperty measurementWidthProperty() {
        return this.measurementWidth;
    }

    @Override
    protected double computePrefWidth(double height) {
        if (this.measuredPrefWidth >= 0) {
            return this.measuredPrefWidth;
        }
        Text measurer = this.prepareMeasurer();
        double max = 0;
        int count = this.getParagraphCount();
        boolean[] hidden = this.computeHiddenParagraphs(count);
        for (int i = 0; i < count; i++) {
            if (hidden != null && hidden[i]) {
                continue;
            }
            String line = this.getModel().getPlainText(i);
            if (line.isEmpty()) {
                continue;
            }
            measurer.setWrappingWidth(0);
            measurer.setText(line);
            max = Math.max(max, measurer.getLayoutBounds().getWidth());
        }
        if (max <= 0) {
            this.measuredPrefWidth = 0;
            return 0;
        }
        this.measuredPrefWidth = Math.ceil(max) + this.snapSizeX(2);
        return this.measuredPrefWidth;
    }

    @Override
    protected double computePrefHeight(double width) {
        // ListCell 测量时传入的宽度为 -1，这里使用绑定到最大宽度的测量宽度
        if (width <= 0) {
            width = this.measurementWidth.get();
        }
        if (width <= 0) {
            return this.measuredHeight;
        }
        // 仅在 invalidateSize() 标记需要重测（measuredWidth < 0）时按测量宽度估算。
        // 不能再因为「测量宽度 != 实际布局宽度」就重算：refineHeight() 已用真实
        // VFlow 高度修正并记下实际宽度，若在此覆盖回来会让高度永远停在偏低的估算值。
        if (this.measuredWidth < 0) {
            this.measuredWidth = width;
            this.measuredHeight = this.estimateHeight(width);
        }
        return this.measuredHeight;
    }

    /**
     * 估算内容高度
     *
     * @param width 宽度
     * @return 高度
     */
    private double estimateHeight(double width) {
        Text measurer = this.prepareMeasurer();
        Insets padding = this.getContentPadding();
        double contentWidth = Math.max(1, width - padding.getLeft() - padding.getRight());
        double total = 0;
        int count = this.getParagraphCount();
        boolean[] hidden = this.computeHiddenParagraphs(count);
        for (int i = 0; i < count; i++) {
            if (hidden != null && hidden[i]) {
                continue;
            }
            String line = this.getModel().getPlainText(i);
            measurer.setText(line.isEmpty() ? " " : line);
            measurer.setWrappingWidth(contentWidth);
            total += this.snapSizeY(measurer.getLayoutBounds().getHeight());
        }
        return total + this.snapSizeY(2);
    }

    /**
     * 预计算被折叠隐藏的段落索引，避免逐段判断时重复遍历折叠区间。
     *
     * @param paragraphCount 段落总数
     * @return 隐藏标记数组；没有折叠段落时返回 null
     */
    private boolean[] computeHiddenParagraphs(int paragraphCount) {
        List<EditorFold> folds = this.getFolds();
        if (folds.isEmpty() || paragraphCount <= 0) {
            return null;
        }
        boolean[] hidden = null;
        for (EditorFold fold : folds) {
            if (!fold.collapsed()) {
                continue;
            }
            if (hidden == null) {
                hidden = new boolean[paragraphCount];
            }
            int from = Math.max(fold.startParagraph() + 1, 0);
            int to = Math.min(fold.endParagraph(), paragraphCount - 1);
            for (int i = from; i <= to; i++) {
                hidden[i] = true;
            }
        }
        return hidden;
    }

    /**
     * 准备文本测量器
     *
     * @return 测量器
     */
    private Text prepareMeasurer() {
        Font font = this.getEditorFont() == null ? this.getFont() : this.getEditorFont();
        this.measurer.setFont(font);
        this.measurer.setBoundsType(TextBoundsType.LOGICAL);
        return this.measurer;
    }

    @Override
    protected void layoutChildren() {
        super.layoutChildren();
        if (this.refineScheduled) {
            return;
        }
        this.refineScheduled = true;
        Platform.runLater(() -> {
            this.refineScheduled = false;
            this.refineHeight();
        });
    }

    /**
     * 设置实际渲染高度变化处理器。
     *
     * @param handler 处理器
     */
    public void setHeightChangeHandler(Runnable handler) {
        this.heightChangeHandler = handler;
    }

    /**
     * 使用实际渲染高度修正首选高度，保证长文本、粗体换行等情况下不截断。
     * 富文本（代码块、粗体、折叠标题）的实际高度通常高于纯文本估算高度，
     * 若不修正，单元格会按偏低的估算高度布局，导致正文与 meta 溢出气泡。
     */
    private void refineHeight() {
        if (!(this.getSkin() instanceof EditorSkin skin)) {
            return;
        }
        VFlow flow = skin.getVFlow();
        if (flow == null) {
            return;
        }
        double width = this.getWidth();
        double actual = flow.prefHeight(-1);
        // VFlow 尚未完成布局时会返回约 10 的最小高度，此时忽略，避免把消息高度锁死成一行
        if (actual <= 10.5 || width <= 0) {
            return;
        }
        if (Math.abs(actual - this.measuredHeight) > 0.5) {
            // VFlow 的 prefHeight 就是在当前实际布局宽度下算出的，直接使用即可，
            // 并记下实际宽度，使后续 computePrefHeight 不会再按偏宽的测量宽度覆盖回来。
            this.measuredWidth = width;
            this.measuredHeight = actual;
            this.requestLayout();
            // 通知列表重新测量该单元格，否则 VirtualFlow 仍缓存旧高度，正文会溢出气泡
            if (this.heightChangeHandler != null) {
                this.heightChangeHandler.run();
            }
        }
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        // 右键位置存在超链接时，增加打开超链接菜单项
        this.addHyperlinkMenuItems(items);
        items.add(MenuItemManager.getMenuItem(I18nHelper.copy(), this::copyMessage));
        items.add(MenuItemManager.getMenuItem(I18nHelper.selectAll(), this::selectAll));
        return items;
    }

    /**
     * 复制选中的内容，未选中时复制全部内容
     */
    private void copyMessage() {
        String text = this.getSelectedText();
        if (StringUtil.isBlank(text)) {
            text = this.plainText();
        }
        if (StringUtil.isNotBlank(text)) {
            ClipboardUtil.setString(text);
        }
    }

    /**
     * 滚动事件转发给父节点，避免消息内部滚动
     *
     * @param event 滚动事件
     */
    private void forwardScroll(ScrollEvent event) {
        Parent parent = this.getParent();
        if (parent != null) {
            parent.fireEvent(event.copyFor(parent, parent));
            event.consume();
        }
    }
}
