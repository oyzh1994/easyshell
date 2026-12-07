package cn.oyzh.easyshell.query;

import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptItem;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryToken;
import cn.oyzh.fx.db.query.ui.DBQueryPromptListView;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * SQL 补全过程的光标位置测试。
 *
 * @author oyzh
 * @since 2026-12-08
 */
public class QueryCompletionCaretTest {

    /**
     * 启动 JavaFX 工具包
     */
    @BeforeClass
    public static void setUp() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 在已有表名前补全时，光标应停在插入内容末尾
     */
    @Test
    public void caretStaysAfterInsertedContent() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<String> text = new AtomicReference<>();
        AtomicReference<Integer> caret = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        Platform.runLater(() -> {
            try {
                DBQueryEditor editor = new DBQueryEditor() {
                    @Override
                    protected DBQueryPromptPopup<?, ?> promptPopup() {
                        return null;
                    }
                };
                editor.text("SELECT * FROM ECOMPLEX_TYPES");
                // 模拟在 COMPLEX_TYPES 前输入首字母 E 后的补全：[14,15) -> EASYSHELL_DST
                TestPopup popup = new TestPopup(14, 15, "EASYSHELL_DST");
                popup.replace(editor);
                text.set(editor.getText());
                caret.set(editor.caretPosition());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("JavaFX task timed out", latch.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
        assertEquals("SELECT * FROM EASYSHELL_DSTCOMPLEX_TYPES", text.get());
        assertEquals(Integer.valueOf(27), caret.get());
    }

    /**
     * 测试用补全弹窗
     */
    private static class TestPopup extends DBQueryPromptPopup<DBQueryPromptItem, DBSqlQueryToken> {

        /**
         * 替换区间
         */
        private final int start;

        /**
         * 替换结束位置
         */
        private final int end;

        /**
         * 插入内容
         */
        private final String content;

        /**
         * 构造测试弹窗
         *
         * @param start   起始位置
         * @param end     结束位置
         * @param content 插入内容
         */
        TestPopup(int start, int end, String content) {
            this.start = start;
            this.end = end;
            this.content = content;
            DBSqlQueryToken token = new DBSqlQueryToken();
            token.setStartIndex(start);
            token.setEndIndex(end);
            this.token = token;
        }

        /**
         * 执行替换
         *
         * @param editor 编辑器
         */
        void replace(DBQueryEditor editor) {
            this.replaceText(editor, this.content);
        }

        @Override
        protected DBQueryPromptListView<DBQueryPromptItem> initListView() {
            return new DBQueryPromptListView<>() {
                @Override
                protected SVGLabel initPromptLabel(DBQueryPromptItem item) {
                    return new SVGLabel();
                }

                @Override
                protected FXLabel initExtLabel(DBQueryPromptItem item) {
                    return new FXLabel();
                }
            };
        }

        @Override
        protected DBQueryTokenAnalyzer<DBQueryPromptItem, DBSqlQueryToken> tokenAnalyzer() {
            return null;
        }
    }
}
