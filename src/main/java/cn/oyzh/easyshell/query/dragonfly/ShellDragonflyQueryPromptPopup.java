package cn.oyzh.easyshell.query.dragonfly;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyKeyUtil;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import javafx.scene.input.KeyEvent;

import java.util.List;

/**
 * dragonfly查询弹框
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryPromptPopup extends DBQueryPromptPopup<ShellDragonflyQueryPromptItem, ShellDragonflyQueryToken> {

    /**
     * db索引
     */
    private Integer dbIndex;

    /**
     * dragonfly客户端
     */
    private ShellDragonflyClient dragonflyClient;

    @Override
    protected DBQueryPromptListView<ShellDragonflyQueryPromptItem> initListView() {
        return new ShellDragonflyQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellDragonflyQueryToken token) {
        // 初始化提示的键列表
        if (token.isPossibilityKey()) {
            try {
                List<String> keys = ShellDragonflyKeyUtil.scanKeys(this.dbIndex, this.dragonflyClient, "*", 30);
                ShellDragonflyQueryUtil.setKeys(keys);
            } catch (Exception ex) {
                JulLog.warn("Unexpected error in ShellDragonflyQueryPromptPopup.", ex);
            }
        } else {
            ShellDragonflyQueryUtil.setKeys(null);
        }
        // 提示词列表
        List<ShellDragonflyQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        // 初始化数据
        this.listView().init(items);
        // 判断是否为空
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellDragonflyQueryPromptItem, ShellDragonflyQueryToken> tokenAnalyzer() {
        return ShellDragonflyQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellDragonflyQueryEditor queryEditor) {
            this.dbIndex = queryEditor.getDbIndex();
            this.dragonflyClient = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }
}
