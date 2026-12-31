package cn.oyzh.easyshell.query.cratedb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * CrateDB 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBQueryPromptPopup extends ShellDBQueryPromptPopup<ShellCrateDBQueryPromptItem, ShellCrateDBQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellCrateDBQueryPromptItem> initListView() {
        return new ShellCrateDBQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellCrateDBQueryPromptItem, ShellCrateDBQueryToken> createTokenAnalyzer() {
        return new ShellCrateDBQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellCrateDBQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("CrateDB operation failed", ex);
            }
        }
    }
}
