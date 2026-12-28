package cn.oyzh.easyshell.query.etcd;

import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import javafx.scene.input.KeyEvent;

import java.util.List;

/**
 * etcd查询提示弹框
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryPromptPopup extends DBQueryPromptPopup<ShellEtcdQueryPromptItem, ShellEtcdQueryToken> {

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    @Override
    protected DBQueryPromptListView<ShellEtcdQueryPromptItem> initListView() {
        return new ShellEtcdQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellEtcdQueryToken token) {
        List<ShellEtcdQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        this.listView().init(items);
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellEtcdQueryPromptItem, ShellEtcdQueryToken> tokenAnalyzer() {
        return ShellEtcdQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellEtcdQueryEditor queryEditor) {
            this.client = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }

    /**
     * 获取etcd客户端
     *
     * @return etcd客户端
     */
    public ShellEtcdClient getClient() {
        return client;
    }
}