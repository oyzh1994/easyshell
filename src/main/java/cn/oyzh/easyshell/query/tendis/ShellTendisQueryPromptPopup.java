package cn.oyzh.easyshell.query.tendis;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.tendis.ShellTendisKeyUtil;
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
 * @since 2027-01-01
 */
public class ShellTendisQueryPromptPopup extends DBQueryPromptPopup<ShellTendisQueryPromptItem, ShellTendisQueryToken> {

    /**
     * db索引
     */
    private Integer dbIndex;

    /**
     * redis客户端
     */
    private ShellTendisClient tendisClient;

    @Override
    protected DBQueryPromptListView<ShellTendisQueryPromptItem> initListView() {
        return new ShellTendisQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellTendisQueryToken token) {
        // 初始化提示的键列表
        if (token.isPossibilityKey()) {
            try {
                List<String> keys = ShellTendisKeyUtil.scanKeys(this.dbIndex, this.tendisClient, "*", 30);
                ShellTendisQueryUtil.setKeys(keys);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        } else {
            ShellTendisQueryUtil.setKeys(null);
        }
        // 提示词列表
        List<ShellTendisQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        // 初始化数据
        this.listView().init(items);
        // 判断是否为空
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellTendisQueryPromptItem, ShellTendisQueryToken> tokenAnalyzer() {
        return ShellTendisQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellTendisQueryEditor queryEditor) {
            this.dbIndex = queryEditor.getDbIndex();
            this.tendisClient = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }
}
