package cn.oyzh.easyshell.query.garnet;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.garnet.ShellGarnetClient;
import cn.oyzh.easyshell.garnet.ShellGarnetKeyUtil;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import javafx.scene.input.KeyEvent;

import java.util.List;

/**
 * redis查询弹框
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetQueryPromptPopup extends DBQueryPromptPopup<ShellGarnetQueryPromptItem, ShellGarnetQueryToken> {

    /**
     * db索引
     */
    private Integer dbIndex;

    /**
     * redis客户端
     */
    private ShellGarnetClient garnetClient;

    @Override
    protected DBQueryPromptListView<ShellGarnetQueryPromptItem> initListView() {
        return new ShellGarnetQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellGarnetQueryToken token) {
        // 初始化提示的键列表
        if (token.isPossibilityKey()) {
            try {
                List<String> keys = ShellGarnetKeyUtil.scanKeys(this.dbIndex, this.garnetClient, "*", 30);
                ShellGarnetQueryUtil.setKeys(keys);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        } else {
            ShellGarnetQueryUtil.setKeys(null);
        }
        // 提示词列表
        List<ShellGarnetQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        // 初始化数据
        this.listView().init(items);
        // 判断是否为空
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellGarnetQueryPromptItem, ShellGarnetQueryToken> tokenAnalyzer() {
        return ShellGarnetQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellGarnetQueryEditor queryEditor) {
            this.dbIndex = queryEditor.getDbIndex();
            this.garnetClient = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }
}
