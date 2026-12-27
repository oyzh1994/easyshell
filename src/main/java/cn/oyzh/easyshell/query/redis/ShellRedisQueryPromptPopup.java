package cn.oyzh.easyshell.query.redis;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.redis.ShellRedisClientV2;
import cn.oyzh.easyshell.redis.ShellRedisKeyUtil;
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
 * @since 2025-09-01
 */
public class ShellRedisQueryPromptPopup extends DBQueryPromptPopup<ShellRedisQueryPromptItem, ShellRedisQueryToken> {

    /**
     * db索引
     */
    private Integer dbIndex;

    /**
     * redis客户端
     */
    private ShellRedisClientV2 redisClient;

    @Override
    protected DBQueryPromptListView<ShellRedisQueryPromptItem> initListView() {
        return new ShellRedisQueryPromptListView();
    }

    @Override
    protected boolean initPrompts(ShellRedisQueryToken token) {
        // 初始化提示的键列表
        if (token.isPossibilityKey()) {
            try {
                List<String> keys = ShellRedisKeyUtil.scanKeys(this.dbIndex, this.redisClient, "*", 30);
                ShellRedisQueryUtil.setKeys(keys);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        } else {
            ShellRedisQueryUtil.setKeys(null);
        }
        // 提示词列表
        List<ShellRedisQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        // 初始化数据
        this.listView().init(items);
        // 判断是否为空
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellRedisQueryPromptItem, ShellRedisQueryToken> tokenAnalyzer() {
        return ShellRedisQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellRedisQueryEditor queryEditor) {
            this.dbIndex = queryEditor.getDbIndex();
            this.redisClient = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }
}
