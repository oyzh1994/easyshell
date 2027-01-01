package cn.oyzh.easyshell.query.hive;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * Hive 查询提示弹窗。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveQueryPromptPopup extends ShellDBQueryPromptPopup<ShellHiveQueryPromptItem, ShellHiveQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellHiveQueryPromptItem> initListView() {
        return new ShellHiveQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellHiveQueryPromptItem, ShellHiveQueryToken> createTokenAnalyzer() {
        return new ShellHiveQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellHiveQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
