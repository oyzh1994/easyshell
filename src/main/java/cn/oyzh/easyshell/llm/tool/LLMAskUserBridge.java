package cn.oyzh.easyshell.llm.tool;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.plus.util.FXUtil;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * “询问用户”工具与 JavaFX 界面之间的桥接器（单例）。
 *
 * <p>工具方法运行在后台线程，不能直接操作界面；本桥接器持有由界面层注册的呈现器
 * （{@link #presenter}）。当模型调用 ask_user 时：先创建 {@link LLMAskUserRequest}，
 * 登记到活动表，再通过 {@link FXUtil#runLater(Runnable)} 把请求交给 JavaFX 线程渲染成
 * 内联卡片；随后工具线程在 {@link LLMAskUserRequest#await()} 上阻塞。用户在卡片上选择后，
 * 界面调用 {@link #answer(String, String)} 或 {@link #cancel(String)}，最终解除阻塞。</p>
 *
 * <p>所有未应答的请求可通过 {@link #cancelAll()} 一次性取消（停止生成/切换会话时），
 * 防止后台工具线程悬挂。</p>
 *
 * @author oyzh
 * @since 1.2.7
 */
public final class LLMAskUserBridge {

    private static final LLMAskUserBridge INSTANCE = new LLMAskUserBridge();

    /** 界面层注册的呈现器：负责在 FX 线程把请求渲染为可交互卡片 */
    private volatile Consumer<LLMAskUserRequest> presenter;

    /** 把呈现任务投递到 UI 线程的调度器；默认走 FX 线程，测试可替换为立即执行。 */
    private volatile java.util.function.Consumer<Runnable> dispatcher = FXUtil::runLater;

    /** 由“请求 id → 请求”构成的活动表，便于批量取消与幂等应答 */
    private final Map<String, LLMAskUserRequest> active = new ConcurrentHashMap<>();

    private LLMAskUserBridge() {
    }

    /**
     * 执行 get 操作。
     *
     * @return 处理结果。
     */
    public static LLMAskUserBridge get() {
        return INSTANCE;
    }

    /**
     * 注册界面呈现器。传 null 可注销。
     *
     * @param presenter 呈现器
     */
    public void setPresenter(Consumer<LLMAskUserRequest> presenter) {
        this.presenter = presenter;
    }

    /**
     * 判断是否存在Presenter。
     *
     * @return 判断结果。
     */
    public boolean hasPresenter() {
        return this.presenter != null;
    }

    /**
     * 设置调度器（主要用于测试；生产环境保持默认的 FX 线程调度）。
     *
     * @param dispatcher 调度器
     */
    public void setDispatcher(java.util.function.Consumer<Runnable> dispatcher) {
        this.dispatcher = dispatcher == null ? FXUtil::runLater : dispatcher;
    }

    /**
     * 供工具调用：发起一次询问并阻塞等待答案。
     *
     * @param question         题干
     * @param options          候选项
     * @param allowCustomInput 是否允许自由输入
     * @return 回传模型的工具结果文本
     */
    public String ask(String question, java.util.List<String> options, boolean allowCustomInput) {
        return this.present(new LLMAskUserRequest(question, options, allowCustomInput));
    }

    /**
     * 供工具调用：发起一次多阶段询问并阻塞等待全部答案。
     *
     * @param steps 步骤列表（1-4 个）
     * @return 回传模型的工具结果文本
     */
    public String ask(java.util.List<LLMAskUserStep> steps) {
        return this.present(new LLMAskUserRequest(steps));
    }

    private String present(LLMAskUserRequest request) {
        this.active.put(request.getId(), request);
        Consumer<LLMAskUserRequest> currentPresenter = this.presenter;
        if (currentPresenter == null) {
            // 没有界面呈现器（如无头测试/未初始化界面）：直接取消，避免悬挂。
            request.cancel();
        } else {
            try {
                java.util.function.Consumer<Runnable> currentDispatcher = this.dispatcher;
                currentDispatcher.accept(() -> {
                    try {
                        currentPresenter.accept(request);
                    } catch (Exception ex) {
                        JulLog.warn("present ask-user panel failed", ex);
                        request.cancel();
                    }
                });
            } catch (Exception ex) {
                JulLog.warn("dispatch ask-user panel failed", ex);
                request.cancel();
            }
        }
        try {
            return request.toToolResult();
        } finally {
            this.active.remove(request.getId());
        }
    }

    /**
     * 界面调用：用户选择了候选项。
     *
     * @param request 请求
     * @param selected 候选项文本
     */
    public void answer(LLMAskUserRequest request, String selected) {
        if (request == null) {
            return;
        }
        request.answer(selected);
        this.active.remove(request.getId());
    }

    /**
     * 界面调用：用户提交了自定义输入，或选择了候选项并附带补充文字。
     *
     * @param request     请求
     * @param selected    候选项文本（可为 null）
     * @param customInput 自定义文本（可为 null）
     */
    public void answer(LLMAskUserRequest request, String selected, String customInput) {
        if (request == null) {
            return;
        }
        boolean hasCustom = customInput != null && !customInput.isBlank();
        if (hasCustom && selected != null && !selected.isBlank()) {
            // 既有选择又有补充：合并为一条自定义答案，保证信息不丢。
            request.answerCustom(selected + " - " + customInput.trim());
        } else if (hasCustom) {
            request.answerCustom(customInput.trim());
        } else {
            request.answer(selected);
        }
        this.active.remove(request.getId());
    }

    /**
     * 界面调用：暂存某一步的答案，不结束询问。
     *
     * @param request     请求
     * @param stepIndex   步骤下标（从 0 开始）
     * @param selected    候选项文本（可为 null）
     * @param customInput 自定义文本（可为 null）
     * @return 是否记录成功
     */
    public boolean answerStep(LLMAskUserRequest request, int stepIndex,
                              String selected, String customInput) {
        if (request == null) {
            return false;
        }
        return request.answerStep(stepIndex, selected, customInput);
    }

    /**
     * 界面调用：全部步骤作答完毕，提交并解除工具线程阻塞。
     *
     * @param request 请求
     * @return 是否提交成功
     */
    public boolean complete(LLMAskUserRequest request) {
        if (request == null) {
            return false;
        }
        boolean completed = request.complete();
        if (completed) {
            this.active.remove(request.getId());
        }
        return completed;
    }

    /**
     * 界面调用：用户取消/跳过。
     *
     * @param request 请求
     */
    public void cancel(LLMAskUserRequest request) {
        if (request == null) {
            return;
        }
        request.cancel();
        this.active.remove(request.getId());
    }

    /**
     * 取消所有活动询问（停止生成、切换会话时调用）。
     */
    public void cancelAll() {
        for (LLMAskUserRequest request : this.active.values().toArray(new LLMAskUserRequest[0])) {
            request.cancel();
        }
        this.active.clear();
    }

    /** 活动询问数量，便于测试与调试。 */
    public int activeCount() {
        return this.active.size();
    }
}
