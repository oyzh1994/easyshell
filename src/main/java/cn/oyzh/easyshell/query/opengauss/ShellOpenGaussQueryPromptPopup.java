package cn.oyzh.easyshell.query.opengauss;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBQueryPromptListView;

/**
 * 查询提示框
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussQueryPromptPopup extends ShellDBQueryPromptPopup<ShellOpenGaussQueryPromptItem, ShellOpenGaussQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellOpenGaussQueryPromptItem> initListView() {
        return new ShellOpenGaussQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellOpenGaussQueryPromptItem, ShellOpenGaussQueryToken> createTokenAnalyzer() {
        return new ShellOpenGaussQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellOpenGaussQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
