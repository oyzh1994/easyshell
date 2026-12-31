package cn.oyzh.easyshell.query.derby;

import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * Derby 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDerbyQueryPromptPopup extends ShellDBQueryPromptPopup<ShellDerbyQueryPromptItem, ShellDerbyQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellDerbyQueryPromptItem> initListView() {
        return new ShellDerbyQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellDerbyQueryPromptItem, ShellDerbyQueryToken> createTokenAnalyzer() {
        return new ShellDerbyQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellDerbyQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }
}
