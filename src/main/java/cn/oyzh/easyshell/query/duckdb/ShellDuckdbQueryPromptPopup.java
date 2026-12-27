package cn.oyzh.easyshell.query.duckdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * Duckdb 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellDuckdbQueryPromptPopup extends ShellDBQueryPromptPopup<ShellDuckdbQueryPromptItem, ShellDuckdbQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellDuckdbQueryPromptItem> initListView() {
        return new ShellDuckdbQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellDuckdbQueryPromptItem, ShellDuckdbQueryToken> createTokenAnalyzer() {
        return new ShellDuckdbQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellDuckdbQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
