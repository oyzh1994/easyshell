package cn.oyzh.easyshell.query.tdsql;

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
public class ShellTdsqlQueryPromptPopup extends ShellDBQueryPromptPopup<ShellTdsqlQueryPromptItem, ShellTdsqlQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellTdsqlQueryPromptItem> initListView() {
        return new ShellTdsqlQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellTdsqlQueryPromptItem, ShellTdsqlQueryToken> createTokenAnalyzer() {
        return new ShellTdsqlQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellTdsqlQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
