package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * 通用 JDBC 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcQueryPromptPopup extends ShellDBQueryPromptPopup<ShellJdbcQueryPromptItem, ShellJdbcQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellJdbcQueryPromptItem> initListView() {
        return new ShellJdbcQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellJdbcQueryPromptItem, ShellJdbcQueryToken> createTokenAnalyzer() {
        return new ShellJdbcQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellJdbcQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
