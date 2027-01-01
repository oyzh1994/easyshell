package cn.oyzh.easyshell.query.phoenix;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * Phoenix 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellPhoenixQueryPromptPopup extends ShellDBQueryPromptPopup<ShellPhoenixQueryPromptItem, ShellPhoenixQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellPhoenixQueryPromptItem> initListView() {
        return new ShellPhoenixQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellPhoenixQueryPromptItem, ShellPhoenixQueryToken> createTokenAnalyzer() {
        return new ShellPhoenixQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellPhoenixQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Phoenix operation failed", ex);
            }
        }
    }
}
