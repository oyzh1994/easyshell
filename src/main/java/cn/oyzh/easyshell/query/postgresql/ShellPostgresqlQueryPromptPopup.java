package cn.oyzh.easyshell.query.postgresql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellPostgresqlQueryPromptPopup extends ShellDBQueryPromptPopup<ShellPostgresqlQueryPromptItem, ShellPostgresqlQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellPostgresqlQueryPromptItem> initListView() {
        return new ShellPostgresqlQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellPostgresqlQueryPromptItem, ShellPostgresqlQueryToken> createTokenAnalyzer() {
        return new ShellPostgresqlQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellPostgresqlQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
