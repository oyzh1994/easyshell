package cn.oyzh.easyshell.query.zk;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.zk.ShellZKNodeUtil;
import cn.oyzh.easyshell.zk.ShellZKClient;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import javafx.scene.input.KeyEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * zk查询弹框
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellZKQueryPromptPopup extends DBQueryPromptPopup<ShellZKQueryPromptItem,ShellZKQueryToken> {

    private ShellZKClient zkClient;

    @Override
    protected DBQueryPromptListView<ShellZKQueryPromptItem> initListView() {
        return new ShellZKQueryPromptListView();
    }

    @Override
    protected synchronized boolean initPrompts(ShellZKQueryToken token) {
        // 初始化提示的子节点列表
        if (token.isPossibilityNode()) {
            try {
                String path = token.getPath();
                if (path == null) {
                    ShellZKQueryUtil.setNodes(null);
                } else {
                    List<String> children = this.zkClient.getChildren(path);
                    if (CollectionUtil.isNotEmpty(children)) {
                        List<String> list = new ArrayList<>();
                        for (String s : children) {
                            list.add(ShellZKNodeUtil.concatPath(path, s));
                        }
                        ShellZKQueryUtil.setNodes(list);
                    }
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        } else {
            ShellZKQueryUtil.setNodes(null);
        }
        // 提示词列表
        List<ShellZKQueryPromptItem> items = this.tokenAnalyzer().initPrompts(token, 0.5f);
        // 初始化数据
        this.listView().init(items);
        // 判断是否为空
        return !this.listView().isItemEmpty();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellZKQueryPromptItem,ShellZKQueryToken> tokenAnalyzer() {
        return ShellZKQueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void prompt(DBQueryEditor editor, KeyEvent event) {
        if (editor instanceof ShellZKQueryEditor queryEditor) {
            this.zkClient = queryEditor.getClient();
        }
        super.prompt(editor, event);
    }

    @Override
    protected boolean tokenAvailable() {
        return this.token != null && (this.token.isPossibilityParam() || this.token.isNotEmpty());
    }
}
