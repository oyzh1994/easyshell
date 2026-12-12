package cn.oyzh.easyshell.llm.context;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.llm.session.LLMSession;
import dev.langchain4j.data.message.ChatMessage;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

/**
 * Coordinates rolling compaction state and background summary generation.
 *
 * <p>Summary generation is a model call and never runs on the JavaFX thread.
 * The original chat history is left untouched; only the per-session state is
 * replaced when a shorter summary is produced.</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public final class LLMCompactionService {

    private static final LLMCompactionService INSTANCE = new LLMCompactionService();

    private final Map<String, LLMCompactionState> states = new ConcurrentHashMap<>();

    private final Map<String, Boolean> inFlight = new ConcurrentHashMap<>();

    private final ExecutorService executor = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "llm-context-compaction");
        thread.setDaemon(true);
        return thread;
    });

    /**
     * 构造LLMCompactionService实例
     */
    private LLMCompactionService() {
    }

    /**
     * 获取单例
     *
     * @return 服务
     */
    public static LLMCompactionService get() {
        return INSTANCE;
    }

    /**
     * 获取会话状态
     *
     * @param sessionId 会话标识
     * @return 状态
     */
    public LLMCompactionState state(String sessionId) {
        if (sessionId == null) {
            return new LLMCompactionState();
        }
        return this.states.getOrDefault(sessionId, new LLMCompactionState());
    }

    /**
     * 从会话加载状态
     *
     * @param session 会话
     */
    public void load(LLMSession session) {
        if (session == null || session.getUid() == null) {
            return;
        }
        this.states.put(session.getUid(), LLMCompactionState.fromJson(session.getCompactionState()));
    }

    /**
     * 设置会话状态
     *
     * @param sessionId 会话标识
     * @param state     状态
     */
    public void setState(String sessionId, LLMCompactionState state) {
        if (sessionId == null) {
            return;
        }
        if (state == null || state.isEmpty()) {
            this.states.remove(sessionId);
        } else {
            this.states.put(sessionId, state.copy());
        }
    }

    /**
     * 清除会话状态
     *
     * @param sessionId 会话标识
     */
    public void clear(String sessionId) {
        if (sessionId != null) {
            this.states.remove(sessionId);
        }
    }

    /**
     * 后台检查并更新压缩状态。
     *
     * @param sessionId  会话标识
     * @param messages   完整消息
     * @param ids        消息标识
     * @param budget     令牌预算
     * @param config     配置
     * @param summarizer 摘要器
     * @param onUpdated  状态更新回调，运行于后台线程
     * @return 异步结果
     */
    public CompletableFuture<Void> updateAsync(String sessionId,
                                               List<ChatMessage> messages,
                                               List<String> ids,
                                               int budget,
                                               LLMCompactionConfig config,
                                               LLMCompactionSummarizer summarizer,
                                               Consumer<LLMCompactionState> onUpdated) {
        return this.updateAsync(sessionId, messages, ids, budget, config,
                summarizer, onUpdated, null, null);
    }

    /**
     * 后台检查并更新压缩状态，附带生命周期回调。
     *
     * <p>{@code onStart} 在确认执行压缩后触发（调用方据此展示“压缩中”）；
     * {@code onSettled} 在本次压缩结束（成功或跳过）时触发，参数为是否真正采用压缩。
     * 回调均在后台线程执行，调用方需自行切回 UI 线程。</p>
     *
     * @param sessionId  会话标识
     * @param messages   完整消息
     * @param ids        消息标识
     * @param budget     令牌预算
     * @param config     配置
     * @param summarizer 摘要器
     * @param onUpdated  状态更新回调
     * @param onStart    开始回调
     * @param onSettled  结束回调，参数为是否采用压缩
     * @return 异步结果
     */
    public CompletableFuture<Void> updateAsync(String sessionId,
                                               List<ChatMessage> messages,
                                               List<String> ids,
                                               int budget,
                                               LLMCompactionConfig config,
                                               LLMCompactionSummarizer summarizer,
                                               Consumer<LLMCompactionState> onUpdated,
                                               Runnable onStart,
                                               Consumer<Boolean> onSettled) {
        Objects.requireNonNull(config, "config");
        if (sessionId == null || messages == null || messages.isEmpty()) {
            return CompletableFuture.completedFuture(null);
        }
        if (!config.isEnabled()) {
            return CompletableFuture.completedFuture(null);
        }
        if (this.inFlight.putIfAbsent(sessionId, Boolean.TRUE) != null) {
            return CompletableFuture.completedFuture(null);
        }
        List<ChatMessage> snapshot = List.copyOf(messages);
        List<String> idSnapshot = ids == null ? List.of() : List.copyOf(ids);
        LLMCompactionState current = this.state(sessionId).copy();
        return CompletableFuture.runAsync(() -> {
            boolean started = false;
            boolean adopted = false;
            try {
                long estimated = LLMContextCompactor.estimate(snapshot);
                if (!config.shouldCompact(estimated, budget)) {
                    return;
                }
                List<LLMContextCompactor.Unit> units =
                        LLMContextCompactor.unitize(snapshot, idSnapshot);
                LLMContextCompactor.Plan plan = LLMContextCompactor.plan(units, config);
                if (!plan.compactable()) {
                    return;
                }
                started = true;
                this.safeRun(onStart);
                String material = LLMContextCompactor.buildSummaryMaterial(
                        plan.coveredMessages(), current.getSummary(), config);
                String generated = null;
                if (summarizer != null) {
                    try {
                        generated = summarizer.summarize(material, config.summaryMaxTokens());
                    } catch (Exception ex) {
                        JulLog.warn("llm context compaction summary failed, use fallback", ex);
                    }
                }
                LLMCompactionSummary.Update update =
                        LLMCompactionSummary.update(current, plan, generated, config);
                if (update.adopted()) {
                    adopted = true;
                    this.setState(sessionId, update.state());
                    JulLog.info("llm context compacted: session={}, covered={}, "
                                    + "originalTokens={}, summaryTokens={}",
                            sessionId, update.state().getCoveredMessageIds().size(),
                            update.originalTokens(), update.summaryTokens());
                    if (onUpdated != null) {
                        try {
                            onUpdated.accept(update.state());
                        } catch (Exception ex) {
                            JulLog.warn("llm context compaction callback failed", ex);
                        }
                    }
                }
            } catch (Exception ex) {
                JulLog.warn("llm context compaction failed: " + sessionId, ex);
            } finally {
                if (started && onSettled != null) {
                    this.safeAccept(onSettled, adopted);
                }
                this.inFlight.remove(sessionId);
            }
        }, this.executor);
    }

    /**
     * 安全执行无参回调，避免回调异常影响压缩流程。
     */
    private void safeRun(Runnable callback) {
        if (callback == null) {
            return;
        }
        try {
            callback.run();
        } catch (Exception ex) {
            JulLog.warn("llm context compaction onStart failed", ex);
        }
    }

    /**
     * 安全执行带参回调，避免回调异常影响压缩流程。
     */
    private <T> void safeAccept(Consumer<T> callback, T value) {
        try {
            callback.accept(value);
        } catch (Exception ex) {
            JulLog.warn("llm context compaction onSettled failed", ex);
        }
    }
}
