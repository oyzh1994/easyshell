//package cn.oyzh.easyshell.tabs.oceanbase.query;
//
//import cn.oyzh.fx.db.query.DBQueryResults;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * OceanBase 查询信息标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseQueryInfoTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "oceanbase/query/shellOceanbaseQueryInfoTab.fxml";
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
//    public ShellOceanbaseQueryInfoTabController controller() {
//        return (ShellOceanbaseQueryInfoTabController) super.controller();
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
//    public static ShellOceanbaseQueryInfoTab of(DBQueryResults<?> results) {
//        ShellOceanbaseQueryInfoTab tab = new ShellOceanbaseQueryInfoTab();
//        tab.init(results);
//        return tab;
//    }
//}
//
