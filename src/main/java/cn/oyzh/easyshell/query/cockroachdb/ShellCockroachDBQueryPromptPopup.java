package cn.oyzh.easyshell.query.cockroachdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBQueryPromptPopup extends ShellDBQueryPromptPopup<ShellCockroachDBQueryPromptItem, ShellCockroachDBQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellCockroachDBQueryPromptItem> initListView() {
        return new ShellCockroachDBQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellCockroachDBQueryPromptItem, ShellCockroachDBQueryToken> createTokenAnalyzer() {
        return new ShellCockroachDBQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellCockroachDBQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.warn("CockroachDB operation failed", ex);
            }
        }
    }
}
