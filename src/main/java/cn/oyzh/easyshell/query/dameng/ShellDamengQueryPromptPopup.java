package cn.oyzh.easyshell.query.dameng;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDamengQueryPromptPopup extends ShellDBQueryPromptPopup<ShellDamengQueryPromptItem, ShellDamengQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellDamengQueryPromptItem> initListView() {
        return new ShellDamengQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellDamengQueryPromptItem, ShellDamengQueryToken> createTokenAnalyzer() {
        return new ShellDamengQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellDamengQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
