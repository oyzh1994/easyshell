package cn.oyzh.easyshell.query.mariadb;

import cn.oyzh.common.log.JulLog;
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
public class ShellMariadbQueryPromptPopup extends ShellDBQueryPromptPopup<ShellMariadbQueryPromptItem, ShellMariadbQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellMariadbQueryPromptItem> initListView() {
        return new ShellMariadbQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellMariadbQueryPromptItem, ShellMariadbQueryToken> createTokenAnalyzer() {
        return new ShellMariadbQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellMariadbQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
