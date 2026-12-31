package cn.oyzh.easyshell.query.questdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * QuestDB 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellQuestdbQueryPromptPopup extends ShellDBQueryPromptPopup<ShellQuestdbQueryPromptItem, ShellQuestdbQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellQuestdbQueryPromptItem> initListView() {
        return new ShellQuestdbQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellQuestdbQueryPromptItem, ShellQuestdbQueryToken> createTokenAnalyzer() {
        return new ShellQuestdbQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellQuestdbQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
