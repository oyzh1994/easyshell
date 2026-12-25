//package cn.oyzh.easyshell.tabs.polardb.query;
//
//import cn.oyzh.easyshell.query.polardb.ShellPolardbExecuteResult;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * PolarDB 查询结果标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbQuerySelectTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "polardb/query/shellPolardbQuerySelectTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     * @param dbItem 数据库树节点
//     */
//    public void init(String title, ShellPolardbExecuteResult result, ShellPolardbDatabaseTreeItem dbItem) {
//        this.setTitle(title);
//        this.controller().init(result, dbItem);
//    }
//
//    @Override
//    public ShellPolardbQuerySelectTabController controller() {
//        return (ShellPolardbQuerySelectTabController) super.controller();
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
//     * @param title 标题
//     * @param result 结果
//     * @param dbItem 数据库树节点
//     * @return 实例对象
//     */
//    public static ShellPolardbQuerySelectTab of(String title, ShellPolardbExecuteResult result, ShellPolardbDatabaseTreeItem dbItem) {
//        ShellPolardbQuerySelectTab tab = new ShellPolardbQuerySelectTab();
//        tab.init(title, result, dbItem);
//        return tab;
//    }
//}
//
