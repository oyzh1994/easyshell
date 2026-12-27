package cn.oyzh.easyshell.query.mysql;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellMysqlQueryPromptPopup extends ShellDBQueryPromptPopup<ShellMysqlQueryPromptItem, ShellMysqlQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellMysqlQueryPromptItem> initListView() {
        return new ShellMysqlQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellMysqlQueryPromptItem, ShellMysqlQueryToken> createTokenAnalyzer() {
        return new ShellMysqlQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellMysqlQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
