package cn.oyzh.easyshell.query.etcdv3;

import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import javafx.scene.input.KeyEvent;

import java.util.List;

/**
 * etcdv3查询提示弹框
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryPromptPopup extends DBQueryPromptPopup<ShellEtcdV3QueryPromptItem, ShellEtcdV3QueryToken> {

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    @Override
    protected DBQueryPromptListView<ShellEtcdV3QueryPromptItem> initListView() {
        return new ShellEtcdV3QueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellEtcdV3QueryToken token) {
        List<ShellEtcdV3QueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        this.listView().init(items);
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellEtcdV3QueryPromptItem, ShellEtcdV3QueryToken> tokenAnalyzer() {
        return ShellEtcdV3QueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellEtcdV3QueryEditor queryEditor) {
            this.client = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }

    /**
     * 获取etcdv3客户端
     *
     * @return etcdv3客户端
     */
    public ShellEtcdV3Client getClient() {
        return client;
    }
}