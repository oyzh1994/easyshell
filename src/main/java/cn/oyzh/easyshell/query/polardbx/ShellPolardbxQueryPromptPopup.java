package cn.oyzh.easyshell.query.polardbx;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-10-09
 */
public class ShellPolardbxQueryPromptPopup extends ShellDBQueryPromptPopup<ShellPolardbxQueryPromptItem, ShellPolardbxQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellPolardbxQueryPromptItem> initListView() {
        return new ShellPolardbxQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellPolardbxQueryPromptItem, ShellPolardbxQueryToken> createTokenAnalyzer() {
        return new ShellPolardbxQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellPolardbxQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
