package cn.oyzh.easyshell.query.access;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * Access 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessQueryPromptPopup extends ShellDBQueryPromptPopup<ShellAccessQueryPromptItem, ShellAccessQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellAccessQueryPromptItem> initListView() {
        return new ShellAccessQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellAccessQueryPromptItem, ShellAccessQueryToken> createTokenAnalyzer() {
        return new ShellAccessQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellAccessQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
