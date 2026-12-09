package cn.oyzh.easyshell.oracle.query;

import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.ui.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellOracleQueryPromptPopup extends ShellDBQueryPromptPopup<ShellOracleQueryPromptItem, ShellOracleQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellOracleQueryPromptItem> initListView() {
        return new ShellOracleQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellOracleQueryPromptItem, ShellOracleQueryToken> createTokenAnalyzer() {
        return new ShellOracleQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellOracleQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
