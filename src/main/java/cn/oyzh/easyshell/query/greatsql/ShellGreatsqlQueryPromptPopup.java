package cn.oyzh.easyshell.query.greatsql;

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
public class ShellGreatsqlQueryPromptPopup extends ShellDBQueryPromptPopup<ShellGreatsqlQueryPromptItem, ShellGreatsqlQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellGreatsqlQueryPromptItem> initListView() {
        return new ShellGreatsqlQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellGreatsqlQueryPromptItem, ShellGreatsqlQueryToken> createTokenAnalyzer() {
        return new ShellGreatsqlQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellGreatsqlQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
