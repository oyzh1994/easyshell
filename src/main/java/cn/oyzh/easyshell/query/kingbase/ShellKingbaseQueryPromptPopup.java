package cn.oyzh.easyshell.query.kingbase;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellKingbaseQueryPromptPopup extends ShellDBQueryPromptPopup<ShellKingbaseQueryPromptItem, ShellKingbaseQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellKingbaseQueryPromptItem> initListView() {
        return new ShellKingbaseQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellKingbaseQueryPromptItem, ShellKingbaseQueryToken> createTokenAnalyzer() {
        return new ShellKingbaseQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellKingbaseQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
