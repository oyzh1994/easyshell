package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;

/**
 * 数据库查询信息标签页，用于展示SQL执行结果信息
 *
 * @author oyzh
 * @since 2026-12-05
 */
public class ShellDBQueryInfoTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/query/shellDBQueryInfoTab.fxml";
    }

    /**
     * 初始化
     *
     * @param results 结果集
     * @param dialect 数据库方言
     */
    public void init(DBQueryResults<?> results, DBDialect dialect) {
        this.controller().init(results, dialect);
    }

    @Override
    public ShellDBQueryInfoTabController controller() {
        return (ShellDBQueryInfoTabController) super.controller();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建实例
     *
     * @param results 结果集
     * @param dialect 数据库方言
     * @return 实例对象
     */
    public static ShellDBQueryInfoTab of(DBQueryResults<?> results, DBDialect dialect) {
        ShellDBQueryInfoTab tab = new ShellDBQueryInfoTab();
        tab.init(results, dialect);
        return tab;
    }
}
