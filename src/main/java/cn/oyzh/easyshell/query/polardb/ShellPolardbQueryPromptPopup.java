package cn.oyzh.easyshell.query.polardb;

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
public class ShellPolardbQueryPromptPopup extends ShellDBQueryPromptPopup<ShellPolardbQueryPromptItem, ShellPolardbQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellPolardbQueryPromptItem> initListView() {
        return new ShellPolardbQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellPolardbQueryPromptItem, ShellPolardbQueryToken> createTokenAnalyzer() {
        return new ShellPolardbQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellPolardbQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
