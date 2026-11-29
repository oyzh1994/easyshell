package cn.oyzh.easyshell.query.db2;

import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.ui.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2QueryPromptPopup extends DBQueryPromptPopup<ShellDb2QueryPromptItem, ShellDb2QueryToken> {

    @Override
    protected DBQueryPromptListView<ShellDb2QueryPromptItem> initListView() {
        return new ShellDb2QueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellDb2QueryPromptItem, ShellDb2QueryToken> tokenAnalyzer() {
        return ShellDb2QueryTokenAnalyzer.INSTANCE;
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellDb2QueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
