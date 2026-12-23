//package cn.oyzh.easyshell.tabs.db2.query;
//
//import cn.oyzh.easyshell.tabs.db2.ShellDb2BaseTab;
//import cn.oyzh.fx.db.query.DBQueryResults;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * Db2查询信息标签页，用于展示SQL执行结果信息
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2QueryInfoTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "db2/query/shellDb2QueryInfoTab.fxml";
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
//    public ShellDb2QueryInfoTabController controller() {
//        return (ShellDb2QueryInfoTabController) super.controller();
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
//    public static ShellDb2QueryInfoTab of(DBQueryResults<?> results) {
//        ShellDb2QueryInfoTab tab = new ShellDb2QueryInfoTab();
//        tab.init(results);
//        return tab;
//    }
//}
//
