package cn.oyzh.easyshell.query.h2;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * H2 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellH2QueryPromptPopup extends ShellDBQueryPromptPopup<ShellH2QueryPromptItem, ShellH2QueryToken> {

    @Override
    protected DBQueryPromptListView<ShellH2QueryPromptItem> initListView() {
        return new ShellH2QueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellH2QueryPromptItem, ShellH2QueryToken> createTokenAnalyzer() {
        return new ShellH2QueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellH2QueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
