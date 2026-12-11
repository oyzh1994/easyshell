package cn.oyzh.easyshell.qa.record;

import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTargets;
import cn.oyzh.fx.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.gui.tree.view.RichTreeView;
import javafx.application.Platform;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 记录页 FX 线程工具：在 FX 线程构造真实树节点并转成 target。
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class RecordFx {

    private RecordFx() {
    }

    /**
     * 在 FX 线程执行并等待结果。
     *
     * @param action 动作
     * @param <T>    结果类型
     * @return 结果
     */
    public static <T> T onFx(java.util.concurrent.Callable<T> action) {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(action.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        try {
            if (!done.await(20, TimeUnit.SECONDS)) {
                throw new IllegalStateException("FX action timed out");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("FX action interrupted", ex);
        }
        if (error.get() != null) {
            if (error.get() instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new IllegalStateException("FX action failed", error.get());
        }
        return result.get();
    }

    /**
     * 将树节点转成记录 target（UI 的同一入口）。
     *
     * @param item 树节点
     * @return target
     */
    public static ShellRecordTarget toTarget(RichTreeItem<?> item) {
        ShellRecordTarget target = ShellRecordTargets.of(item);
        if (target == null) {
            throw new IllegalStateException("无法从树节点构造记录 target: " + item);
        }
        return target;
    }
}
