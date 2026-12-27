package cn.oyzh.easyshell.query;

import cn.oyzh.fx.db.query.DBQueryPromptItem;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryToken;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;

import static org.junit.Assert.assertTrue;

/**
 * 补全弹窗在索引未就绪时必须持续重试，而不是只等一次 100ms。
 * <p>
 * SQLite 首次补全才懒加载索引（逐表 PRAGMA），加载窗口常超过 100ms。
 * 旧实现在延迟回调里再判一次「已就绪」才递归，未就绪直接断链，
 * 导致用户敲完 SQL 后提示永久不出现——连关键字候选都没有。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class ShellDBQueryPromptPopupRetryTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue(startup.await(20, TimeUnit.SECONDS));
    }

    @Test
    public void retriesUntilIndexReadyThenGeneratesPrompts() throws Exception {
        AtomicInteger readinessChecks = new AtomicInteger();
        AtomicInteger promptCalls = new AtomicInteger();
        CountDownLatch setupDone = new CountDownLatch(1);
        Throwable[] setupError = new Throwable[1];

        Platform.runLater(() -> {
            try {
                TestPopup popup = new TestPopup(promptCalls);
                ShellQueryEditor editor = new ShellQueryEditor() {
                    @Override
                    protected DBQueryPromptPopup<?, ?> promptPopup() {
                        return popup;
                    }

                    @Override
                    public void activateIndex() {
                    }

                    @Override
                    public boolean isIndexReady() {
                        // 前两次未就绪，第三次才就绪（模拟 SQLite 首次加载 >100ms）
                        return readinessChecks.incrementAndGet() >= 3;
                    }
                };
                popup.setToken(new DBSqlQueryToken());
                popup.callHandlToken(editor);
            } catch (Throwable ex) {
                setupError[0] = ex;
            } finally {
                setupDone.countDown();
            }
        });

        assertTrue(setupDone.await(10, TimeUnit.SECONDS));
        if (setupError[0] != null) {
            throw new AssertionError(setupError[0]);
        }

        long deadline = System.currentTimeMillis() + 3000;
        while (promptCalls.get() == 0 && System.currentTimeMillis() < deadline) {
            Thread.sleep(20);
        }
        assertTrue("索引就绪后必须生成补全提示（实际调用次数=" + promptCalls.get() + "）",
                promptCalls.get() >= 1);
        assertTrue("应发生多次就绪检查（实际=" + readinessChecks.get() + "）",
                readinessChecks.get() >= 3);
    }

    /**
     * 测试用弹窗：只计数是否走到父类 handlToken，不真正生成提示。
     */
    private static class TestPopup extends ShellDBQueryPromptPopup<DBQueryPromptItem, DBSqlQueryToken> {

        private final AtomicInteger promptCalls;

        TestPopup(AtomicInteger promptCalls) {
            this.promptCalls = promptCalls;
        }

        void setToken(DBSqlQueryToken token) {
            this.token = token;
        }

        boolean callHandlToken(ShellQueryEditor editor) {
            return this.handlToken(editor);
        }

        @Override
        protected DBQueryTokenAnalyzer<DBQueryPromptItem, DBSqlQueryToken> createTokenAnalyzer() {
            return null;
        }

        @Override
        protected void initContent() {
            // 测试不展示 UI，避免空 listView 塞进弹窗内容触发 NPE
        }

        @Override
        protected DBQueryPromptListView<DBQueryPromptItem> initListView() {
            return null;
        }

        @Override
        protected boolean tokenAvailable() {
            // 进入父类处理即计数；返回 false 避免再调度 initPrompts
            this.promptCalls.incrementAndGet();
            return false;
        }
    }
}
