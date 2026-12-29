package cn.oyzh.easyshell.query.dolt;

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
public class ShellDoltQueryPromptPopup extends ShellDBQueryPromptPopup<ShellDoltQueryPromptItem, ShellDoltQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellDoltQueryPromptItem> initListView() {
        return new ShellDoltQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellDoltQueryPromptItem, ShellDoltQueryToken> createTokenAnalyzer() {
        return new ShellDoltQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellDoltQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
