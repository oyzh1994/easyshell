package cn.oyzh.easyshell.query.influxdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.query.ShellDBQueryPromptPopup;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.db.query.DBQueryPromptListView;
import cn.oyzh.fx.db.query.DBQueryTokenAnalyzer;

/**
 * InfluxDB 查询提示弹窗。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellInfluxdbQueryPromptPopup extends ShellDBQueryPromptPopup<ShellInfluxdbQueryPromptItem, ShellInfluxdbQueryToken> {

    @Override
    protected DBQueryPromptListView<ShellInfluxdbQueryPromptItem> initListView() {
        return new ShellInfluxdbQueryPromptListView();
    }

    @Override
    protected DBQueryTokenAnalyzer<ShellInfluxdbQueryPromptItem, ShellInfluxdbQueryToken> createTokenAnalyzer() {
        return new ShellInfluxdbQueryTokenAnalyzer();
    }

    @Override
    public void autoComplete(DBQueryEditor editor, ShellInfluxdbQueryPromptItem item) {
        if (this.token != null) {
            try {
                super.replaceText(editor, item.wrapContent());
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
            }
        }
    }
}
