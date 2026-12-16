package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.theme.ThemeManager;
import cn.oyzh.fx.plus.theme.ThemeStyle;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.scene.text.TextBoundsType;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 轻量流式消息视图，使用单个 {@link Canvas} 绘制正在流式输出的助手回复。
 * <p>
 * 富文本编辑器在每次内容更新时都会重建整篇布局，流式逐 token 追加时开销大且容易抖动。
 * 这里只保留流式阶段：文本按行缓存、直接绘制到 Canvas，高度在测量阶段同步算出，
 * 从而避免虚拟列表反复重建富文本单元格。流式结束后由消息单元格切回
 * {@link LLMMessageView}，继续支持选择、复制、折叠与语法高亮。
 *
 * @author oyzh
 * @since 2026-12-16
 */
final class LLMStreamingMessageView extends Region {

    /**
     * 流式刷新最小间隔（毫秒），合并高频 token 更新，降低重绘压力
     */
    private static final long FRAME_INTERVAL_NANOS = 50_000_000L;

    /**
     * 画布
     */
    private final Canvas canvas = new Canvas();

    /**
     * 文本测量器，用于计算换行后每段的宽度与高度
     */
    private final Text measurer = new Text();

    /**
     * 宽度测量缓存，key 包含字体与文本，避免每帧重复测量相同片段
     */
    private final Map<String, Double> widthCache = new HashMap<>();

    /**
     * 字体度量缓存
     */
    private final Map<Font, FontMetrics> metricsCache = new HashMap<>();

    /**
     * 各文本样式对应的字体缓存
     */
    private final Map<TextStyle, Font> fontCache = new EnumMap<>(TextStyle.class);

    /**
     * 延迟刷新，把高频更新合并到固定帧率
     */
    private final PauseTransition flushDelay = new PauseTransition(
            Duration.millis(FRAME_INTERVAL_NANOS / 1_000_000L));

    /**
     * 待渲染的正文
     */
    private String pendingAnswer = "";

    /**
     * 待渲染的状态行（思考/工具执行进度）
     */
    private List<String> pendingStatuses = List.of();

    /**
     * 当前已渲染的正文
     */
    private String renderedAnswer = "";

    /**
     * 当前已渲染的状态行
     */
    private List<String> renderedStatuses = List.of();

    /**
     * 布局是否失效
     */
    private boolean dirty = true;

    /**
     * 当前布局宽度
     */
    private double layoutWidth = -1;

    /**
     * 当前布局高度
     */
    private double layoutHeight;

    /**
     * 已换行好的绘制行
     */
    private List<DrawLine> drawLines = List.of();

    /**
     * 基础字体
     */
    private Font baseFont;

    /**
     * 测量宽度，由单元格绑定为控件最大宽度。列表测量单元格时传入的宽度可能是 -1，
     * 此时用该绑定宽度完成同步布局，保证首次测量即可得到正确高度。
     */
    private final DoubleProperty measurementWidth = new SimpleDoubleProperty(-1);

    /**
     * 上次实际渲染时间
     */
    private long lastRenderNanos = Long.MIN_VALUE;

    /**
     * 高度变化通知是否已排队
     */
    private boolean heightNotifyScheduled;

    /**
     * 高度变化处理器
     */
    private Runnable heightChangeHandler;

    /**
     * 构造LLMStreamingMessageView实例
     */
    LLMStreamingMessageView() {
        this.getStyleClass().add("llm-streaming-text");
        this.setMinWidth(0);
        this.setMaxWidth(Double.MAX_VALUE);
        this.setMinHeight(0);
        this.measurer.setBoundsType(TextBoundsType.LOGICAL);
        this.measurer.setTextOrigin(VPos.BASELINE);
        this.getChildren().add(this.canvas);
        this.flushDelay.setOnFinished(event -> this.applyPending());
        this.measurementWidth.addListener((observable, oldValue, newValue) -> {
            this.dirty = true;
            this.requestLayout();
        });
    }

    /**
     * 获取测量宽度属性
     *
     * @return 测量宽度属性
     */
    DoubleProperty measurementWidthProperty() {
        return this.measurementWidth;
    }

    /**
     * 设置基础字体
     *
     * @param font 字体
     */
    void setBaseFont(Font font) {
        if (font == null || font.equals(this.baseFont)) {
            return;
        }
        this.baseFont = font;
        this.fontCache.clear();
        this.metricsCache.clear();
        this.widthCache.clear();
        this.dirty = true;
        this.requestLayout();
    }

    /**
     * 设置高度变化处理器
     *
     * @param handler 处理器
     */
    void setHeightChangeHandler(Runnable handler) {
        this.heightChangeHandler = handler;
    }

    /**
     * 节流更新流式内容
     *
     * @param answer   正文
     * @param statuses 状态行
     */
    void setContent(String answer, List<String> statuses) {
        this.pendingAnswer = answer == null ? "" : answer;
        this.pendingStatuses = statuses == null ? List.of() : List.copyOf(statuses);
        if (this.lastRenderNanos == Long.MIN_VALUE) {
            this.applyPending();
            return;
        }
        long elapsed = System.nanoTime() - this.lastRenderNanos;
        if (elapsed >= FRAME_INTERVAL_NANOS) {
            this.applyPending();
        } else {
            long remainMillis = Math.max(1L,
                    (FRAME_INTERVAL_NANOS - elapsed) / 1_000_000L);
            this.flushDelay.setDuration(Duration.millis(remainMillis));
            this.flushDelay.playFromStart();
        }
    }

    /**
     * 立即更新流式内容，用于消息首次进入流式展示或离散状态变化
     *
     * @param answer   正文
     * @param statuses 状态行
     */
    void setContentNow(String answer, List<String> statuses) {
        this.flushDelay.stop();
        this.pendingAnswer = answer == null ? "" : answer;
        this.pendingStatuses = statuses == null ? List.of() : List.copyOf(statuses);
        this.applyPending();
    }

    /**
     * 清空内容并取消待刷新任务
     */
    void clear() {
        this.flushDelay.stop();
        this.pendingAnswer = "";
        this.pendingStatuses = List.of();
        this.renderedAnswer = "";
        this.renderedStatuses = List.of();
        this.drawLines = List.of();
        this.layoutHeight = 0;
        this.layoutWidth = -1;
        this.lastRenderNanos = Long.MIN_VALUE;
        this.dirty = true;
        if (this.canvas.getWidth() > 0 || this.canvas.getHeight() > 0) {
            this.canvas.setWidth(0);
            this.canvas.setHeight(0);
        }
        this.requestLayout();
    }

    /**
     * 主题变化时重绘
     *
     * @param style 主题
     */
    void changeTheme(ThemeStyle style) {
        this.fontCache.clear();
        this.metricsCache.clear();
        this.widthCache.clear();
        this.dirty = true;
        this.requestLayout();
    }

    /**
     * 获取当前已渲染的正文，供测试检查
     *
     * @return 正文
     */
    String getRenderedAnswer() {
        return this.renderedAnswer;
    }

    /**
     * 获取当前布局高度，供测试检查
     *
     * @return 布局高度
     */
    double getLayoutHeight() {
        return this.layoutHeight;
    }

    /**
     * 获取当前绘制行数，供测试检查
     *
     * @return 绘制行数
     */
    int getDrawLineCount() {
        return this.drawLines.size();
    }

    /**
     * 应用待渲染内容
     */
    private void applyPending() {
        this.renderedAnswer = this.pendingAnswer;
        this.renderedStatuses = this.pendingStatuses;
        this.lastRenderNanos = System.nanoTime();
        this.dirty = true;
        double width = this.resolveLayoutWidth(this.getWidth());
        if (width > 0) {
            double oldHeight = this.layoutHeight;
            this.reflow(width);
            if (LLMDiagnostics.ENABLED && Math.abs(oldHeight - this.layoutHeight) > 0.01) {
                LLMDiagnostics.event("SV_HEIGHT " + oldHeight + "->" + this.layoutHeight
                        + " w=" + width + " h=" + this.getHeight());
            }
            if (Math.abs(oldHeight - this.layoutHeight) <= 0.01) {
                // 高度未变化（同一行内追加 token）时直接重绘画布，
                // 避免每帧向上传播布局导致整个列表重排、闪烁
                this.dirty = false;
                this.syncCanvasSize(width, Math.max(0, this.layoutHeight));
                this.render(width, Math.max(0, this.layoutHeight));
                return;
            }
            this.scheduleHeightNotify();
        }
        this.requestLayout();
    }

    /**
     * 同步画布尺寸
     *
     * @param width  宽度
     * @param height 高度
     */
    private void syncCanvasSize(double width, double height) {
        if (Math.abs(this.canvas.getWidth() - width) > 0.01) {
            this.canvas.setWidth(width);
        }
        if (Math.abs(this.canvas.getHeight() - height) > 0.01) {
            this.canvas.setHeight(height);
        }
        this.canvas.relocate(0, 0);
    }

    /**
     * 解析用于流式布局的宽度
     *
     * @param width 传入宽度
     * @return 可用宽度，无法确定时返回 -1
     */
    private double resolveLayoutWidth(double width) {
        if (width > 0) {
            return width;
        }
        double measured = this.measurementWidth.get();
        if (measured > 0 && measured != Double.MAX_VALUE) {
            return measured;
        }
        double max = this.getMaxWidth();
        if (max > 0 && max != Double.MAX_VALUE) {
            return max;
        }
        return this.layoutWidth;
    }

    /**
     * 排队通知列表重新测量单元格高度，避免在更新属性时重入布局
     */
    private void scheduleHeightNotify() {
        if (this.heightNotifyScheduled) {
            return;
        }
        this.heightNotifyScheduled = true;
        Platform.runLater(() -> {
            this.heightNotifyScheduled = false;
            if (this.heightChangeHandler != null) {
                this.heightChangeHandler.run();
            }
        });
    }

    @Override
    protected double computePrefWidth(double height) {
        // 宽度跟随父容器铺满，真实宽度由布局阶段传入
        return 0;
    }

    @Override
    protected double computePrefHeight(double width) {
        width = this.resolveLayoutWidth(width);
        if (width <= 0) {
            return Math.max(0, this.layoutHeight);
        }
        if (this.dirty || Math.abs(width - this.layoutWidth) > 0.01) {
            this.reflow(width);
        }
        return Math.max(0, this.layoutHeight);
    }

    @Override
    protected void layoutChildren() {
        double width = this.resolveLayoutWidth(this.getWidth());
        if (width <= 0) {
            return;
        }
        if (this.dirty || Math.abs(width - this.layoutWidth) > 0.01) {
            this.reflow(width);
        }
        double height = Math.max(0, this.layoutHeight);
        this.syncCanvasSize(width, height);
        this.render(width, height);
        // 首次布局时列表可能按 0 高度测量，真实高度算出后通知列表重新测量单元格
        if (Math.abs(this.getHeight() - height) > 0.5) {
            this.scheduleHeightNotify();
        }
    }

    /**
     * 重新解析并换行当前内容
     *
     * @param width 可用宽度
     */
    private void reflow(double width) {
        double maxWidth = Math.max(1, width);
        List<DrawLine> lines = new ArrayList<>();
        for (ParsedLine parsed : this.parseContent(
                this.renderedAnswer, this.renderedStatuses)) {
            this.wrapParsedLine(parsed, maxWidth, lines);
        }
        double total = 0;
        for (DrawLine line : lines) {
            total += line.height;
        }
        // 同一宽度下，流式输出期间的内容高度只增不减：
        // 状态行增减、Markdown 结构瞬时变化都可能让某一帧内容暂时变矮，
        // 底部贴底时整列上方文字会因此下移一帧再弹回（肉眼即一次闪屏）。
        // 这里保留历史最大高度，等流式结束切回富文本时再恢复真实高度。
        if (Math.abs(width - this.layoutWidth) <= 0.01) {
            total = Math.max(total, this.layoutHeight);
        }
        this.drawLines = lines;
        this.layoutWidth = width;
        this.layoutHeight = total;
        this.dirty = false;
    }

    /**
     * 绘制当前布局到 Canvas
     *
     * @param width  宽度
     * @param height 高度
     */
    private void render(double width, double height) {
        GraphicsContext gc = this.canvas.getGraphicsContext2D();
        gc.clearRect(0, 0, width, height);
        if (height <= 0 || this.drawLines.isEmpty()) {
            return;
        }
        boolean dark = ThemeManager.isDarkMode();
        Color codeBackground = dark ? Color.web("#FFFFFF", 0.055) : Color.web("#000000", 0.035);
        Color ruleColor = dark ? Color.web("#30363D") : Color.web("#D0D7DE");
        double y = 0;
        for (DrawLine line : this.drawLines) {
            if (line.rule) {
                gc.setStroke(ruleColor);
                gc.setLineWidth(1);
                double mid = Math.floor(y + line.height / 2) + 0.5;
                gc.strokeLine(0, mid, width, mid);
            } else {
                if (line.codeBlock && !line.fragments.isEmpty()) {
                    gc.setFill(codeBackground);
                    gc.fillRect(0, y, width, line.height);
                }
                double x = 0;
                double baseline = y + line.baseline;
                for (DrawFragment fragment : line.fragments) {
                    gc.setFont(this.fontOf(fragment.style));
                    gc.setFill(this.colorOf(fragment.style));
                    gc.setTextBaseline(VPos.BASELINE);
                    gc.fillText(fragment.text, x, baseline);
                    x += fragment.width;
                }
            }
            y += line.height;
        }
    }

    /**
     * 解析流式正文与状态行为带样式的逻辑行
     *
     * @param answer   正文
     * @param statuses 状态行
     * @return 逻辑行
     */
    private List<ParsedLine> parseContent(String answer, List<String> statuses) {
        List<ParsedLine> result = new ArrayList<>();
        for (String status : statuses) {
            if (StringUtil.isBlank(status)) {
                continue;
            }
            List<Run> runs = new ArrayList<>();
            runs.add(new Run(status, TextStyle.MUTED));
            result.add(new ParsedLine(runs, false, false, TextStyle.MUTED));
        }
        if (StringUtil.isEmpty(answer)) {
            return result;
        }
        String normalized = answer.replace("\r\n", "\n").replace('\r', '\n');
        String[] rawLines = normalized.split("\n", -1);
        boolean inCodeBlock = false;
        for (String rawLine : rawLines) {
            String stripped = rawLine.strip();
            if (isFence(stripped)) {
                inCodeBlock = !inCodeBlock;
                continue;
            }
            if (inCodeBlock) {
                List<Run> runs = new ArrayList<>();
                runs.add(new Run(rawLine, TextStyle.CODE_BLOCK));
                result.add(new ParsedLine(runs, true, false, TextStyle.CODE_BLOCK));
                continue;
            }
            if (stripped.isEmpty()) {
                result.add(new ParsedLine(List.of(), false, false, TextStyle.TEXT));
                continue;
            }
            if (isHorizontalRule(stripped)) {
                result.add(new ParsedLine(List.of(), false, true, TextStyle.TEXT));
                continue;
            }
            TextStyle baseStyle = TextStyle.TEXT;
            String line = rawLine;
            String heading = headingText(rawLine);
            if (heading != null) {
                baseStyle = TextStyle.HEADING;
                line = heading;
            }
            List<Run> runs = new ArrayList<>();
            this.parseInline(line, baseStyle, runs);
            result.add(new ParsedLine(this.mergeRuns(runs), false, false, baseStyle));
        }
        return result;
    }

    /**
     * 判断是否为代码围栏行
     *
     * @param stripped 去除首尾空白后的行
     * @return 是否为围栏
     */
    private static boolean isFence(String stripped) {
        if (stripped.length() < 3) {
            return false;
        }
        char first = stripped.charAt(0);
        return (first == '`' || first == '~')
                && stripped.charAt(1) == first
                && stripped.charAt(2) == first;
    }

    /**
     * 判断是否为水平分割线
     *
     * @param stripped 去除首尾空白后的行
     * @return 是否为分割线
     */
    private static boolean isHorizontalRule(String stripped) {
        if (stripped.length() < 3) {
            return false;
        }
        char first = stripped.charAt(0);
        if (first != '-' && first != '*' && first != '_') {
            return false;
        }
        for (int i = 0; i < stripped.length(); i++) {
            char ch = stripped.charAt(i);
            if (ch != first && ch != ' ') {
                return false;
            }
        }
        return true;
    }

    /**
     * 提取标题正文，去掉前导 # 标记
     *
     * @param rawLine 原始行
     * @return 标题正文；不是标题返回 null
     */
    private static String headingText(String rawLine) {
        String leading = rawLine.stripLeading();
        int count = 0;
        while (count < leading.length() && count < 6 && leading.charAt(count) == '#') {
            count++;
        }
        if (count == 0) {
            return null;
        }
        if (count < leading.length()) {
            char next = leading.charAt(count);
            if (next != ' ' && next != '\t') {
                return null;
            }
        }
        return leading.substring(count).stripLeading();
    }

    /**
     * 解析行内 Markdown 标记（粗体、行内代码、链接）
     *
     * @param line      行文本
     * @param baseStyle 基础样式
     * @param runs      输出片段
     */
    private void parseInline(String line, TextStyle baseStyle, List<Run> runs) {
        boolean bold = false;
        boolean code = false;
        StringBuilder buffer = new StringBuilder();
        int i = 0;
        int length = line.length();
        while (i < length) {
            char ch = line.charAt(i);
            if (!code && ch == '*' && i + 1 < length && line.charAt(i + 1) == '*') {
                this.flushRun(runs, buffer, this.inlineStyle(baseStyle, bold, false));
                bold = !bold;
                i += 2;
                continue;
            }
            if (ch == '`') {
                this.flushRun(runs, buffer, this.inlineStyle(baseStyle, bold, code));
                code = !code;
                i++;
                continue;
            }
            if (!code && ch == '[') {
                int closeBracket = line.indexOf(']', i + 1);
                if (closeBracket > i && closeBracket + 1 < length
                        && line.charAt(closeBracket + 1) == '(') {
                    int closeParen = line.indexOf(')', closeBracket + 2);
                    if (closeParen > closeBracket + 1) {
                        this.flushRun(runs, buffer, this.inlineStyle(baseStyle, bold, false));
                        String label = line.substring(i + 1, closeBracket);
                        if (!label.isEmpty()) {
                            this.appendRun(runs, label, TextStyle.LINK);
                        }
                        i = closeParen + 1;
                        continue;
                    }
                }
            }
            if (!code && ch == '\\' && i + 1 < length
                    && "*_`[]()#\\".indexOf(line.charAt(i + 1)) >= 0) {
                buffer.append(line.charAt(i + 1));
                i += 2;
                continue;
            }
            buffer.append(ch);
            i++;
        }
        this.flushRun(runs, buffer, this.inlineStyle(baseStyle, bold, code));
    }

    /**
     * 计算行内当前样式
     *
     * @param baseStyle 基础样式
     * @param bold      是否粗体
     * @param code      是否行内代码
     * @return 样式
     */
    private TextStyle inlineStyle(TextStyle baseStyle, boolean bold, boolean code) {
        if (code) {
            return TextStyle.CODE;
        }
        if (baseStyle == TextStyle.HEADING) {
            return TextStyle.HEADING;
        }
        return bold ? TextStyle.BOLD : TextStyle.TEXT;
    }

    /**
     * 输出缓冲内容为片段
     *
     * @param runs   输出片段
     * @param buffer 缓冲
     * @param style  样式
     */
    private void flushRun(List<Run> runs, StringBuilder buffer, TextStyle style) {
        if (buffer.isEmpty()) {
            return;
        }
        this.appendRun(runs, buffer.toString(), style);
        buffer.setLength(0);
    }

    /**
     * 追加片段并在样式相同时合并
     *
     * @param runs  输出片段
     * @param text  文本
     * @param style 样式
     */
    private void appendRun(List<Run> runs, String text, TextStyle style) {
        if (text.isEmpty()) {
            return;
        }
        if (!runs.isEmpty() && runs.getLast().style == style) {
            Run last = runs.removeLast();
            runs.add(new Run(last.text + text, style));
        } else {
            runs.add(new Run(text, style));
        }
    }

    /**
     * 合并相邻同样式片段
     *
     * @param runs 片段
     * @return 合并后的片段
     */
    private List<Run> mergeRuns(List<Run> runs) {
        List<Run> merged = new ArrayList<>(runs.size());
        for (Run run : runs) {
            if (run.text.isEmpty()) {
                continue;
            }
            if (!merged.isEmpty() && merged.getLast().style == run.style) {
                Run last = merged.removeLast();
                merged.add(new Run(last.text + run.text, run.style));
            } else {
                merged.add(run);
            }
        }
        return merged;
    }

    /**
     * 将一条逻辑行换行并追加到绘制行列表
     *
     * @param parsed   逻辑行
     * @param maxWidth 最大宽度
     * @param out      输出绘制行
     */
    private void wrapParsedLine(ParsedLine parsed, double maxWidth, List<DrawLine> out) {
        if (parsed.rule) {
            out.add(DrawLine.separator());
            return;
        }
        Font baseLineFont = this.fontOf(parsed.baseStyle);
        FontMetrics emptyMetrics = this.metrics(baseLineFont);
        if (parsed.runs.isEmpty()) {
            out.add(new DrawLine(List.of(), emptyMetrics.height,
                    emptyMetrics.baseline, parsed.codeBlock, false));
            return;
        }
        List<Atom> atoms = this.atomize(parsed.runs);
        List<DrawFragment> current = new ArrayList<>();
        double x = 0;
        boolean produced = false;
        for (Atom atom : atoms) {
            Font font = this.fontOf(atom.style);
            double atomWidth = this.measure(atom.text, font);
            if (x > 0 && x + atomWidth > maxWidth + 0.01) {
                this.flushLine(out, current, parsed.codeBlock);
                produced = true;
                current = new ArrayList<>();
                x = 0;
                if (atom.text.isBlank()) {
                    continue;
                }
            }
            if (atomWidth > maxWidth + 0.01 && current.isEmpty()) {
                int index = 0;
                StringBuilder piece = new StringBuilder();
                while (index < atom.text.length()) {
                    int codePoint = atom.text.codePointAt(index);
                    String candidate = piece.toString()
                            + new String(Character.toChars(codePoint));
                    if (piece.length() > 0
                            && this.measure(candidate, font) > maxWidth + 0.01) {
                        String pieceText = piece.toString();
                        double pieceWidth = this.measure(pieceText, font);
                        this.addFragment(current, pieceText, atom.style, pieceWidth);
                        this.flushLine(out, current, parsed.codeBlock);
                        produced = true;
                        current = new ArrayList<>();
                        piece.setLength(0);
                    }
                    piece.appendCodePoint(codePoint);
                    index += Character.charCount(codePoint);
                }
                if (piece.length() > 0) {
                    String pieceText = piece.toString();
                    double pieceWidth = this.measure(pieceText, font);
                    this.addFragment(current, pieceText, atom.style, pieceWidth);
                    x = pieceWidth;
                }
                continue;
            }
            this.addFragment(current, atom.text, atom.style, atomWidth);
            x += atomWidth;
        }
        if (!current.isEmpty() || !produced) {
            this.flushLine(out, current, parsed.codeBlock);
        }
    }

    /**
     * 输出一行绘制片段
     *
     * @param out       输出绘制行
     * @param fragments 片段
     * @param codeBlock 是否代码块
     */
    private void flushLine(List<DrawLine> out, List<DrawFragment> fragments,
                           boolean codeBlock) {
        if (fragments.isEmpty()) {
            FontMetrics metrics = this.metrics(this.fontOf(TextStyle.TEXT));
            out.add(new DrawLine(List.of(), metrics.height,
                    metrics.baseline, codeBlock, false));
            return;
        }
        double height = 0;
        double baseline = 0;
        for (DrawFragment fragment : fragments) {
            FontMetrics metrics = this.metrics(this.fontOf(fragment.style));
            if (metrics.height > height) {
                height = metrics.height;
                baseline = metrics.baseline;
            }
        }
        out.add(new DrawLine(List.copyOf(fragments), height, baseline,
                codeBlock, false));
    }

    /**
     * 向当前行追加片段并合并相邻同样式片段
     *
     * @param fragments 行片段
     * @param text      文本
     * @param style     样式
     * @param width     宽度
     */
    private void addFragment(List<DrawFragment> fragments, String text,
                             TextStyle style, double width) {
        if (text.isEmpty()) {
            return;
        }
        if (!fragments.isEmpty() && fragments.getLast().style == style) {
            DrawFragment last = fragments.removeLast();
            fragments.add(new DrawFragment(last.text + text, style,
                    last.width + width));
        } else {
            fragments.add(new DrawFragment(text, style, width));
        }
    }

    /**
     * 把带样式的片段拆成可换行原子（CJK 按字、拉丁按词、空白成段）
     *
     * @param runs 片段
     * @return 原子列表
     */
    private List<Atom> atomize(List<Run> runs) {
        List<Atom> atoms = new ArrayList<>();
        for (Run run : runs) {
            String text = run.text;
            int index = 0;
            while (index < text.length()) {
                int codePoint = text.codePointAt(index);
                int next = index + Character.charCount(codePoint);
                if (isWideBreakable(codePoint) || codePoint > 0xFFFF) {
                    atoms.add(new Atom(text.substring(index, next), run.style));
                    index = next;
                } else if (Character.isWhitespace(codePoint)) {
                    int start = index;
                    index = next;
                    while (index < text.length()) {
                        int cp = text.codePointAt(index);
                        if (!Character.isWhitespace(cp)) {
                            break;
                        }
                        index += Character.charCount(cp);
                    }
                    atoms.add(new Atom(text.substring(start, index), run.style));
                } else {
                    int start = index;
                    index = next;
                    while (index < text.length()) {
                        int cp = text.codePointAt(index);
                        if (Character.isWhitespace(cp) || isWideBreakable(cp)
                                || cp > 0xFFFF) {
                            break;
                        }
                        index += Character.charCount(cp);
                    }
                    atoms.add(new Atom(text.substring(start, index), run.style));
                }
            }
        }
        return atoms;
    }

    /**
     * 判断码点是否按单字换行（CJK、假名、韩文、全角符号等）
     *
     * @param codePoint 码点
     * @return 是否可单字换行
     */
    private static boolean isWideBreakable(int codePoint) {
        return (codePoint >= 0x2E80 && codePoint <= 0x9FFF)
                || (codePoint >= 0xAC00 && codePoint <= 0xD7AF)
                || (codePoint >= 0xF900 && codePoint <= 0xFAFF)
                || (codePoint >= 0xFF00 && codePoint <= 0xFFEF)
                || (codePoint >= 0x20000 && codePoint <= 0x3FFFF);
    }

    /**
     * 获取指定样式字体
     *
     * @param style 样式
     * @return 字体
     */
    private Font fontOf(TextStyle style) {
        Font font = this.fontCache.get(style);
        if (font != null) {
            return font;
        }
        Font base = this.resolveBaseFont();
        double size = base.getSize();
        String family = base.getFamily();
        boolean code = style == TextStyle.CODE || style == TextStyle.CODE_BLOCK;
        boolean bold = style == TextStyle.BOLD || style == TextStyle.HEADING
                || style == TextStyle.BOLD_ITALIC;
        boolean italic = style == TextStyle.ITALIC || style == TextStyle.BOLD_ITALIC;
        FontWeight weight = bold ? FontWeight.BOLD : FontWeight.NORMAL;
        FontPosture posture = italic ? FontPosture.ITALIC : FontPosture.REGULAR;
        if (code) {
            font = Font.font("Monospaced", weight, posture, size);
        } else {
            font = Font.font(family, weight, posture, size);
        }
        if (font == null) {
            font = base;
        }
        this.fontCache.put(style, font);
        return font;
    }

    /**
     * 解析基础字体
     *
     * @return 基础字体
     */
    private Font resolveBaseFont() {
        return this.baseFont == null ? Font.getDefault() : this.baseFont;
    }

    /**
     * 获取字体度量
     *
     * @param font 字体
     * @return 度量
     */
    private FontMetrics metrics(Font font) {
        FontMetrics metrics = this.metricsCache.get(font);
        if (metrics != null) {
            return metrics;
        }
        this.measurer.setFont(font);
        this.measurer.setText("Ag");
        double height = Math.max(1, this.measurer.getLayoutBounds().getHeight());
        double baseline = this.measurer.getBaselineOffset();
        metrics = new FontMetrics(height, baseline);
        this.metricsCache.put(font, metrics);
        return metrics;
    }

    /**
     * 测量文本宽度
     *
     * @param text 文本
     * @param font 字体
     * @return 宽度
     */
    private double measure(String text, Font font) {
        String key = font.getFamily() + '|' + font.getStyle() + '|'
                + font.getSize() + '|' + text;
        Double cached = this.widthCache.get(key);
        if (cached != null) {
            return cached;
        }
        this.measurer.setFont(font);
        this.measurer.setText(text);
        double width = this.measurer.getLayoutBounds().getWidth();
        if (this.widthCache.size() > 20000) {
            this.widthCache.clear();
        }
        this.widthCache.put(key, width);
        return width;
    }

    /**
     * 获取样式对应颜色
     *
     * @param style 样式
     * @return 颜色
     */
    private Paint colorOf(TextStyle style) {
        boolean dark = ThemeManager.isDarkMode();
        return switch (style) {
            case MUTED -> Color.web(dark ? "#8B949E" : "#6E7781");
            case CODE, CODE_BLOCK -> Color.web(dark ? "#7EE787" : "#116329");
            case LINK -> Color.web(dark ? "#58A6FF" : "#0969DA");
            default -> ThemeManager.currentForegroundColor();
        };
    }

    /**
     * 文本样式
     */
    private enum TextStyle {
        TEXT, BOLD, ITALIC, BOLD_ITALIC, CODE, CODE_BLOCK, LINK, HEADING, MUTED
    }

    /**
     * 文本片段
     *
     * @param text  文本
     * @param style 样式
     */
    private record Run(String text, TextStyle style) {
    }

    /**
     * 换行原子
     *
     * @param text  文本
     * @param style 样式
     */
    private record Atom(String text, TextStyle style) {
    }

    /**
     * 逻辑行
     *
     * @param runs      片段
     * @param codeBlock 是否代码块
     * @param rule      是否分割线
     * @param baseStyle 基础样式
     */
    private record ParsedLine(List<Run> runs, boolean codeBlock, boolean rule,
                              TextStyle baseStyle) {
    }

    /**
     * 字体度量
     *
     * @param height   行高
     * @param baseline 基线
     */
    private record FontMetrics(double height, double baseline) {
    }

    /**
     * 绘制片段
     *
     * @param text  文本
     * @param style 样式
     * @param width 宽度
     */
    private record DrawFragment(String text, TextStyle style, double width) {
    }

    /**
     * 绘制行
     *
     * @param fragments 片段
     * @param height    行高
     * @param baseline  基线
     * @param codeBlock 是否代码块
     * @param rule      是否分割线
     */
    private record DrawLine(List<DrawFragment> fragments, double height,
                            double baseline, boolean codeBlock, boolean rule) {

        /**
         * 创建分割线行
         *
         * @return 分割线行
         */
        private static DrawLine separator() {
            return new DrawLine(List.of(), 12, 0, false, true);
        }
    }
}
