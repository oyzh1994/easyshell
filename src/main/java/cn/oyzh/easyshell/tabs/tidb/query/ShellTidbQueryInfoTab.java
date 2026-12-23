//package cn.oyzh.easyshell.tabs.tidb.query;
//
//import cn.oyzh.fx.db.query.DBQueryResults;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * TiDB 查询信息标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbQueryInfoTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tidb/query/shellTidbQueryInfoTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param results 结果集
//     */
//    public void init(DBQueryResults<?> results) {
//        this.controller().init(results);
//    }
//
//    @Override
//    public ShellTidbQueryInfoTabController controller() {
//        return (ShellTidbQueryInfoTabController) super.controller();
//    }
//
//    @Override
//    public void initNode() {
//        this.setClosable(false);
//        super.initNode();
//    }
//
//    /**
//     * 创建实例
//     *
//     * @param results 结果集
//     * @return 实例对象
//     */
//    public static ShellTidbQueryInfoTab of(DBQueryResults<?> results) {
//        ShellTidbQueryInfoTab tab = new ShellTidbQueryInfoTab();
//        tab.init(results);
//        return tab;
//    }
//}
//
