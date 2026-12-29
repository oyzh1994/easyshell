package cn.oyzh.easyshell.query.firebird;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class ShellFirebirdQueryPromptPopup extends ShellDBQueryPromptPopup<ShellFirebirdQueryPromptItem, ShellFirebirdQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellFirebirdQueryPromptItem> initListView() {
        return new ShellFirebirdQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellFirebirdQueryPromptItem, ShellFirebirdQueryToken> createTokenAnalyzer() {
        return new ShellFirebirdQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellFirebirdQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
