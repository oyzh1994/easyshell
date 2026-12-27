package cn.oyzh.easyshell.query.oceanbase;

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
public class ShellOceanbaseQueryPromptPopup extends ShellDBQueryPromptPopup<ShellOceanbaseQueryPromptItem, ShellOceanbaseQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellOceanbaseQueryPromptItem> initListView() {
        return new ShellOceanbaseQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellOceanbaseQueryPromptItem, ShellOceanbaseQueryToken> createTokenAnalyzer() {
        return new ShellOceanbaseQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellOceanbaseQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
