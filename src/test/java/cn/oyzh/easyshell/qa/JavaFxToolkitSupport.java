package cn.oyzh.easyshell.qa;

import javafx.application.Platform;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 测试用 JavaFX toolkit 启动辅助。
 *
 * <p>部分方言客户端 {@code start()} 内部使用 JavaFX 事件线程；矩阵运行器已统一启动，
 * 独立运行的真实库集成测试需要在自己的 {@code @BeforeClass} 中调用本方法。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public final class JavaFxToolkitSupport {

    private JavaFxToolkitSupport() {
    }

    /**
     * 确保 toolkit 已启动（重复调用安全）。
     */
    public static void ensureStarted() {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            // toolkit 已启动，允许多测试类共享同一 JVM。
            startup.countDown();
        }
        try {
            if (!startup.await(20, TimeUnit.SECONDS)) {
                throw new IllegalStateException("JavaFX toolkit startup timed out");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("JavaFX toolkit startup interrupted", ex);
        }
        // 同 JVM 多 UI 测试类共用 toolkit：禁用隐式退出，避免前一用例关闭最后一个窗口后
        // JavaFX 进入退出流程，后续用例的 Platform.runLater 永远不执行（表现为 FX task timeout）。
        Platform.setImplicitExit(false);
    }
}
