package cn.oyzh.easyshell.query.hsqldb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * Hsqldb 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbQueryPromptPopup extends ShellDBQueryPromptPopup<ShellHsqldbQueryPromptItem, ShellHsqldbQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellHsqldbQueryPromptItem> initListView() {
        return new ShellHsqldbQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellHsqldbQueryPromptItem, ShellHsqldbQueryToken> createTokenAnalyzer() {
        return new ShellHsqldbQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellHsqldbQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.warn("Hsqldb query prompt replace failed", ex);
            }
        }
    }
}
