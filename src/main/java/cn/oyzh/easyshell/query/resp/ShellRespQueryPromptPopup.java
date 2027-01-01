package cn.oyzh.easyshell.query.resp;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.easyshell.resp.ShellRespKeyUtil;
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
public class ShellRespQueryPromptPopup extends DBQueryPromptPopup<ShellRespQueryPromptItem, ShellRespQueryToken> {

    /**
     * db索引
     */
    private Integer dbIndex;

    /**
     * redis客户端
     */
    private ShellRespClient respClient;

    @Override
    protected DBQueryPromptListView<ShellRespQueryPromptItem> initListView() {
        return new ShellRespQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellRespQueryToken token) {
        // 初始化提示的键列表
        if (token.isPossibilityKey()) {
            try {
                List<String> keys = ShellRespKeyUtil.scanKeys(this.dbIndex, this.respClient, "*", 30);
                ShellRespQueryUtil.setKeys(keys);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        } else {
            ShellRespQueryUtil.setKeys(null);
        }
        // 提示词列表
        List<ShellRespQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        // 初始化数据
        this.listView().init(items);
        // 判断是否为空
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellRespQueryPromptItem, ShellRespQueryToken> tokenAnalyzer() {
        return ShellRespQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellRespQueryEditor queryEditor) {
            this.dbIndex = queryEditor.getDbIndex();
            this.respClient = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }
}
