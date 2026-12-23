package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.query.ShellQueryInfoUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

/**
 * 统一数据库查询信息标签页控制器，负责将SQL执行结果信息输出到信息区域。
 * <p>
 * 各数据库共用此控制器，信息输出由 {@link ShellQueryInfoUtil} 完成。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBQueryInfoTabController extends RichTabController {

    /**
     * 信息展示区域
     */
    @FXML
    private ShellDBEditor infoArea;

    /**
     * 初始化
     *
     * @param results 结果集
     * @param dialect 数据库方言
     */
    public void init(DBQueryResults<?> results, DBDialect dialect) {
        if (dialect != null) {
            this.infoArea.setDialect(dialect);
        }
        ShellQueryInfoUtil.initInfo(this.infoArea, results);
    }
}
