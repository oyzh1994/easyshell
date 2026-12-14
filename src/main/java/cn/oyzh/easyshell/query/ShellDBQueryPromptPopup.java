package cn.oyzh.easyshell.query;

import cn.oyzh.common.thread.TaskManager;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptItem;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryToken;
import javafx.scene.input.KeyEvent;

/**
 * 数据库SQL补全弹窗
 * <p>
 * 每个查询编辑器各自持有一个弹窗与一个解析器（不再共用单例），
 * 补全前把当前查询页的连接标识与作用域绑定给解析器，并触发索引的延迟初始化，
 * 从而保证补全只使用本连接、本作用域的对象。
 *
 * @param <E> 提示项类型
 * @param <T> 词元类型
 * @author oyzh
 * @since 2026-12-06
 */
public abstract class ShellDBQueryPromptPopup<E extends DBQueryPromptItem, T extends DBSqlQueryToken>
        extends DBQueryPromptPopup<E, T> {

    /**
     * 词元解析器，随弹窗（编辑器）独立存在
     */
    private DBQueryTokenAnalyzer<E, T> tokenAnalyzer;

    @Override
    protected DBQueryTokenAnalyzer<E, T> tokenAnalyzer() {
        if (this.tokenAnalyzer == null) {
            this.tokenAnalyzer = this.createTokenAnalyzer();
        }
        return this.tokenAnalyzer;
    }

    /**
     * 创建词元解析器
     *
     * @return 词元解析器
     */
    protected abstract DBQueryTokenAnalyzer<E, T> createTokenAnalyzer();

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellQueryEditor shellEditor) {
            // 补全只取当前查询页所属连接与作用域的对象
            if (this.tokenAnalyzer() instanceof ShellDBSqlQueryTokenAnalyzer<?, ?> analyzer) {
                analyzer.context(shellEditor.connectId(), shellEditor.scopeName());
            }
            // 索引延迟初始化：首次补全时才激活作用域并加载
            shellEditor.activateIndex();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean handlToken(DBQueryEditor editor) {
        return this.handleToken(editor, 0);
    }

    /**
     * 索引在后台加载，就绪前延迟提示，避免首次输入时列表为空
     *
     * @param editor  编辑器
     * @param attempt 已等待次数
     * @return 是否继续提示
     */
    private boolean handleToken(DBQueryEditor editor, int attempt) {
        if (editor instanceof ShellQueryEditor shellEditor && !shellEditor.isIndexReady()) {
            shellEditor.activateIndex();
            T current = this.token;
            if (attempt < 20) {
                // 需持续轮询：索引首次加载（尤其 SQLite 逐表 PRAGMA）常超过 100ms，
                // 旧实现只在「已就绪」时才递归，未就绪直接断链，导致补全永久无提示。
                TaskManager.startDelay(() -> {
                    if (this.token == current) {
                        this.handleToken(editor, attempt + 1);
                    }
                }, 100);
            }
            return true;
        }
        return super.handlToken(editor);
    }
}
