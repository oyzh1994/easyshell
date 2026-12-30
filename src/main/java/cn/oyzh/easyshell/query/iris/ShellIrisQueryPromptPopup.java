package cn.oyzh.easyshell.query.iris;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisQueryPromptPopup extends ShellDBQueryPromptPopup<ShellIrisQueryPromptItem, ShellIrisQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellIrisQueryPromptItem> initListView() {
        return new ShellIrisQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellIrisQueryPromptItem, ShellIrisQueryToken> createTokenAnalyzer() {
        return new ShellIrisQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellIrisQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
