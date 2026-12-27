package cn.oyzh.easyshell.query.tidb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellTidbQueryPromptPopup extends ShellDBQueryPromptPopup<ShellTidbQueryPromptItem, ShellTidbQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellTidbQueryPromptItem> initListView() {
        return new ShellTidbQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellTidbQueryPromptItem, ShellTidbQueryToken> createTokenAnalyzer() {
        return new ShellTidbQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellTidbQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
