package cn.oyzh.easyshell.query.tdengine;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * Tdengine 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineQueryPromptPopup extends ShellDBQueryPromptPopup<ShellTdengineQueryPromptItem, ShellTdengineQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellTdengineQueryPromptItem> initListView() {
        return new ShellTdengineQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellTdengineQueryPromptItem, ShellTdengineQueryToken> createTokenAnalyzer() {
        return new ShellTdengineQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellTdengineQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
