package cn.oyzh.easyshell.query.clickhouse;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * Clickhouse 查询提示弹窗。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseQueryPromptPopup extends ShellDBQueryPromptPopup<ShellClickhouseQueryPromptItem, ShellClickhouseQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellClickhouseQueryPromptItem> initListView() {
        return new ShellClickhouseQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellClickhouseQueryPromptItem, ShellClickhouseQueryToken> createTokenAnalyzer() {
        return new ShellClickhouseQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellClickhouseQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
