package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMMessage;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollBar;
import javafx.scene.layout.Region;
import javafx.stage.Window;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.lang.ref.WeakReference;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/**
 * 流式渲染闪烁的现场诊断输出。默认关闭，仅在设置环境变量
 * {@code EASYSHELL_LLM_DIAG=1} 或系统属性 {@code -Deasyshell.llm.diag=true} 时启用，
 * 日志写入 {@code ~/easyshell-llm-diag.log}（可用 {@code -Deasyshell.llm.diag.file} 指定）。
 * 仅记录渲染帧状态与关键事件，不参与业务逻辑。
 *
 * @author oyzh
 * @since 2026-12-16
 */
final class LLMDiagnostics {

    static final boolean ENABLED = resolveEnabled();

    private static final long START_NANOS = System.nanoTime();

    private static final int MAX_LINES = 30000;

    private static PrintWriter writer;

    private static int writtenLines;

    private static boolean timerStarted;

    private static final List<WeakReference<LLMListView>> LIST_VIEWS = new ArrayList<>();

    private static final List<State> STATES = new ArrayList<>();

    private static long frameCounter;

    private static final class State {

        final WeakReference<LLMListView> listRef;

        double prevTop = Double.NaN;

        double prevHeight = Double.NaN;

        int prevIndex = -1;

        boolean prevBarVisible;

        boolean prevStreamingVisible;

        int prevStreamingCount;

        int followFrames;

        final Deque<String> history = new ArrayDeque<>();

        State(LLMListView listView) {
            this.listRef = new WeakReference<>(listView);
        }
    }

    private LLMDiagnostics() {
    }

    private static boolean resolveEnabled() {
        String property = System.getProperty("easyshell.llm.diag");
        if ("true".equalsIgnoreCase(property) || "1".equals(property)) {
            return true;
        }
        String env = System.getenv("EASYSHELL_LLM_DIAG");
        return "1".equals(env) || "true".equalsIgnoreCase(env);
    }

    /**
     * 登记需要采集的列表。须在 FX 线程调用。
     *
     * @param listView 消息列表
     */
    static void hook(LLMListView listView) {
        if (!ENABLED || listView == null) {
            return;
        }
        if (!Platform.isFxApplicationThread()) {
            Platform.runLater(() -> hook(listView));
            return;
        }
        synchronized (LIST_VIEWS) {
            for (WeakReference<LLMListView> ref : LIST_VIEWS) {
                if (ref.get() == listView) {
                    return;
                }
            }
            LIST_VIEWS.add(new WeakReference<>(listView));
            STATES.add(new State(listView));
        }
        write("=== DIAG START java=" + System.getProperty("java.version")
                + " os=" + System.getProperty("os.name") + " file=" + logFile().getAbsolutePath());
        if (!timerStarted) {
            timerStarted = true;
            AnimationTimer timer = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    sample();
                }
            };
            timer.start();
        }
    }

    /**
     * 记录关键事件（仅在启用时调用，避免日志对象开销）。
     *
     * @param message 事件描述
     */
    static void event(String message) {
        if (!ENABLED) {
            return;
        }
        write("[+" + elapsedMillis() + "ms] EVENT " + message);
    }

    private static long elapsedMillis() {
        return (System.nanoTime() - START_NANOS) / 1_000_000L;
    }

    private static File logFile() {
        String path = System.getProperty("easyshell.llm.diag.file");
        if (path == null || path.isBlank()) {
            path = new File(System.getProperty("user.home"), "easyshell-llm-diag.log").getAbsolutePath();
        }
        return new File(path);
    }

    private static synchronized void write(String line) {
        try {
            if (writer == null) {
                File file = logFile();
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    parent.mkdirs();
                }
                writer = new PrintWriter(new FileWriter(file, false), true);
            }
            if (writtenLines >= MAX_LINES) {
                if (writtenLines == MAX_LINES) {
                    writtenLines++;
                    writer.println("[+" + elapsedMillis() + "ms] DIAG line cap reached");
                }
                return;
            }
            writer.println(line);
            writtenLines++;
        } catch (Throwable ignored) {
        }
    }

    private static void sample() {
        frameCounter++;
        // 清理已回收的列表
        List<LLMListView> alive = new ArrayList<>();
        synchronized (LIST_VIEWS) {
            for (WeakReference<LLMListView> ref : LIST_VIEWS) {
                LLMListView listView = ref.get();
                if (listView != null) {
                    alive.add(listView);
                }
            }
        }
        for (LLMListView listView : alive) {
            try {
                sampleList(listView);
            } catch (Throwable ignored) {
            }
        }
    }

    private static State stateOf(LLMListView listView) {
        for (State state : STATES) {
            if (state.listRef.get() == listView) {
                return state;
            }
        }
        State state = new State(listView);
        STATES.add(state);
        return state;
    }

    private static void sampleList(LLMListView listView) {
        Scene scene = listView.getScene();
        if (scene == null || listView.getSkin() == null) {
            return;
        }
        State state = stateOf(listView);
        Region flow = null;
        ListCell<?> lastCell = null;
        ListCell<?> streamingCell = null;
        int streamingCount = 0;
        int totalCells = 0;
        for (Node node : listView.lookupAll(".llm-message-cell")) {
            if (node instanceof ListCell<?> cell && cell.isVisible() && cell.getItem() != null) {
                totalCells++;
                if (cell.getItem() instanceof LLMMessage message && message.isStreaming()) {
                    streamingCount++;
                    streamingCell = cell;
                }
                if (lastCell == null || cell.getIndex() > lastCell.getIndex()) {
                    lastCell = cell;
                }
            }
        }
        if (flow == null) {
            Node node = listView.lookup(".virtual-flow");
            if (node instanceof Region region) {
                flow = region;
            }
        }
        if (lastCell == null || flow == null) {
            return;
        }
        LLMListViewSkin skin = listView.getSkin() instanceof LLMListViewSkin s ? s : null;
        ScrollBar bar = skin == null ? null : skin.getVerticalScrollBar();
        // 仅在流式期间、结束后几帧、或刚发生过异常时记录
        boolean streaming = streamingCount > 0;
        if (!streaming && state.prevStreamingCount > 0) {
            // 流式刚结束：继续记录切换回富文本后的若干帧
            state.followFrames = 12;
        }
        boolean logFrame = streaming || state.followFrames > 0;
        if (!logFrame) {
            state.prevTop = Double.NaN;
            state.prevHeight = Double.NaN;
            state.prevIndex = -1;
            state.prevStreamingVisible = false;
            state.prevStreamingCount = 0;
            return;
        }
        double flowTop = flow.localToScene(flow.getBoundsInLocal()).getMinY();
        double flowBottom = flow.localToScene(flow.getBoundsInLocal()).getMaxY();
        double cellTop = lastCell.localToScene(lastCell.getLayoutBounds()).getMinY();
        double cellBottom = lastCell.localToScene(lastCell.getLayoutBounds()).getMaxY();
        double gap = flowBottom - cellBottom;
        boolean barVisible = bar != null && bar.isVisible()
                && bar.getMax() > bar.getVisibleAmount() + 1.0e-6;
        boolean badGap = barVisible && Math.abs(gap) > 1.5;
        LLMStreamingMessageView streamingView = null;
        for (Node n : lastCell.lookupAll(".llm-streaming-text")) {
            if (n instanceof LLMStreamingMessageView view) {
                streamingView = view;
                break;
            }
        }
        boolean streamingVisible = streamingView != null && streamingView.isVisible();
        boolean jumpDown = state.prevIndex == lastCell.getIndex() && !Double.isNaN(state.prevTop)
                && cellTop - state.prevTop > 1.0;
        boolean shrink = state.prevIndex == lastCell.getIndex() && !Double.isNaN(state.prevHeight)
                && lastCell.getHeight() - state.prevHeight < -1.0;
        boolean barToggled = state.prevIndex >= 0 && barVisible != state.prevBarVisible;
        boolean svToggled = state.prevStreamingCount > 0 && streamingVisible != state.prevStreamingVisible;
        boolean indexChanged = state.prevIndex >= 0 && state.prevIndex != lastCell.getIndex();
        boolean anomaly = badGap || jumpDown || barToggled || svToggled || indexChanged;

        LLMMessage lastItem = lastCell.getItem() instanceof LLMMessage m ? m : null;
        StringBuilder line = new StringBuilder();
        line.append("[+").append(elapsedMillis()).append("ms] FRAME ").append(frameCounter)
                .append(" idx=").append(lastCell.getIndex()).append('/').append(listView.getItems().size())
                .append(" top=").append(fmt(cellTop))
                .append(" h=").append(fmt(lastCell.getHeight()))
                .append(" y=").append(fmt(lastCell.getLayoutY()))
                .append(" gap=").append(fmt(gap))
                .append(" flow=(").append(fmt(flowTop)).append(',').append(fmt(flowBottom)).append(',')
                .append(fmt(flow.getWidth())).append('x').append(fmt(flow.getHeight())).append(')')
                .append(" bar=").append(bar == null ? "null" : ("vis=" + bar.isVisible()
                        + ",val=" + fmt(bar.getValue()) + ",max=" + fmt(bar.getMax())
                        + ",amt=" + fmt(bar.getVisibleAmount())))
                .append(" cells=").append(totalCells)
                .append(" stream=").append(streamingCount)
                .append(" sv=").append(streamingVisible ? "on" : "off");
        if (streamingView != null) {
            line.append(" svH=").append(fmt(streamingView.getHeight()))
                    .append(" svLH=").append(fmt(streamingView.getLayoutHeight()))
                    .append(" svRendered=").append(streamingView.getRenderedAnswer().length());
        }
        if (lastItem != null) {
            line.append(" msgLen=").append(lastItem.getMessage() == null ? 0 : lastItem.getMessage().length())
                    .append(" thinkLen=").append(lastItem.getThinking() == null ? 0 : lastItem.getThinking().length())
                    .append(" traceLen=").append(lastItem.getAgentTrace() == null ? 0 : lastItem.getAgentTrace().length())
                    .append(" collapsed=").append(lastItem.isThinkingCollapsed())
                    .append(" msgStream=").append(lastItem.isStreaming())
                    .append(" autoFollow=").append(listView.isAutoFollowEnabled());
        }
        Window window = scene.getWindow();
        if (window != null) {
            line.append(" win=").append(fmt(window.getWidth())).append('x').append(fmt(window.getHeight()));
        }
        String desc = line.toString();

        if (anomaly) {
            write("=== ANOMALY " + anomalyTags(badGap, gap, jumpDown, shrink, barToggled, svToggled, indexChanged)
                    + " at FRAME " + frameCounter);
            for (String old : state.history) {
                write(old);
            }
            state.followFrames = 8;
        }
        if (anomaly || state.followFrames > 0 || streaming) {
            // 流式期间每帧完整输出（数量受 MAX_LINES 限制），便于还原前后帧
            write(desc);
        }
        state.history.addLast(desc);
        while (state.history.size() > 6) {
            state.history.removeFirst();
        }
        if (state.followFrames > 0 && !streaming) {
            state.followFrames--;
        }
        state.prevTop = cellTop;
        state.prevHeight = lastCell.getHeight();
        state.prevIndex = lastCell.getIndex();
        state.prevBarVisible = barVisible;
        state.prevStreamingVisible = streamingVisible;
        state.prevStreamingCount = streamingCount;
    }

    private static String anomalyTags(boolean badGap, double gap, boolean jumpDown, boolean shrink,
                                      boolean barToggled, boolean svToggled, boolean indexChanged) {
        StringBuilder tags = new StringBuilder();
        if (badGap) {
            tags.append(gap < 0 ? " OVERFLOW" : " UNDERFILL");
        }
        if (jumpDown) {
            tags.append(" JUMP_DOWN");
        }
        if (shrink) {
            tags.append(" SHRINK");
        }
        if (barToggled) {
            tags.append(" BAR_TOGGLE");
        }
        if (svToggled) {
            tags.append(" SV_TOGGLE");
        }
        if (indexChanged) {
            tags.append(" LAST_CELL_CHANGED");
        }
        return tags.toString().trim();
    }

    private static String fmt(double value) {
        if (Double.isNaN(value)) {
            return "NaN";
        }
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
