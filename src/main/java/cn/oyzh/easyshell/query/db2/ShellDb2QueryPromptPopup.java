package cn.oyzh.easyshell.query.db2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDb2QueryPromptPopup extends ShellDBQueryPromptPopup<ShellDb2QueryPromptItem, ShellDb2QueryToken> {

    @Override
    protected DBQueryPromptListView<ShellDb2QueryPromptItem> initListView() {
        return new ShellDb2QueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellDb2QueryPromptItem, ShellDb2QueryToken> createTokenAnalyzer() {
        return new ShellDb2QueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellDb2QueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
