package cn.oyzh.easyshell.query.trino;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * Trino 查询提示弹窗。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTrinoQueryPromptPopup extends ShellDBQueryPromptPopup<ShellTrinoQueryPromptItem, ShellTrinoQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellTrinoQueryPromptItem> initListView() {
        return new ShellTrinoQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellTrinoQueryPromptItem, ShellTrinoQueryToken> createTokenAnalyzer() {
        return new ShellTrinoQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellTrinoQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
