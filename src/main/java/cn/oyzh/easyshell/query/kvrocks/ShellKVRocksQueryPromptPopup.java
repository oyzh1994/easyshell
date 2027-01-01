package cn.oyzh.easyshell.query.kvrocks;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksKeyUtil;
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
public class ShellKVRocksQueryPromptPopup extends DBQueryPromptPopup<ShellKVRocksQueryPromptItem, ShellKVRocksQueryToken> {

    /**
     * db索引
     */
    private Integer dbIndex;

    /**
     * redis客户端
     */
    private ShellKVRocksClient kvrocksClient;

    @Override
    protected DBQueryPromptListView<ShellKVRocksQueryPromptItem> initListView() {
        return new ShellKVRocksQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellKVRocksQueryToken token) {
        // 初始化提示的键列表
        if (token.isPossibilityKey()) {
            try {
                List<String> keys = ShellKVRocksKeyUtil.scanKeys(this.dbIndex, this.kvrocksClient, "*", 30);
                ShellKVRocksQueryUtil.setKeys(keys);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        } else {
            ShellKVRocksQueryUtil.setKeys(null);
        }
        // 提示词列表
        List<ShellKVRocksQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        // 初始化数据
        this.listView().init(items);
        // 判断是否为空
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellKVRocksQueryPromptItem, ShellKVRocksQueryToken> tokenAnalyzer() {
        return ShellKVRocksQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellKVRocksQueryEditor queryEditor) {
            this.dbIndex = queryEditor.getDbIndex();
            this.kvrocksClient = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }
}
