package cn.oyzh.easyshell.query.memcached;

import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import javafx.scene.input.KeyEvent;

import java.util.List;

/**
 * memcached查询提示弹框
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryPromptPopup extends DBQueryPromptPopup<ShellMemcachedQueryPromptItem, ShellMemcachedQueryToken> {

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    @Override
    protected DBQueryPromptListView<ShellMemcachedQueryPromptItem> initListView() {
        return new ShellMemcachedQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellMemcachedQueryToken token) {
        List<ShellMemcachedQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        this.listView().init(items);
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellMemcachedQueryPromptItem, ShellMemcachedQueryToken> tokenAnalyzer() {
        return ShellMemcachedQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellMemcachedQueryEditor queryEditor) {
            this.client = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }

    /**
     * 获取memcached客户端
     *
     * @return memcached客户端
     */
    public ShellMemcachedClient getClient() {
        return client;
    }
}