//package cn.oyzh.easyshell.tabs.greatsql.query;
//
//import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlExecuteResult;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * GreatSQL 查询结果标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlQuerySelectTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "greatsql/query/shellGreatsqlQuerySelectTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     * @param dbItem 数据库树节点
//     */
//    public void init(String title, ShellGreatsqlExecuteResult result, ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.setTitle(title);
//        this.controller().init(result, dbItem);
//    }
//
//    @Override
//    public ShellGreatsqlQuerySelectTabController controller() {
//        return (ShellGreatsqlQuerySelectTabController) super.controller();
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
//    public static ShellGreatsqlQuerySelectTab of(String title, ShellGreatsqlExecuteResult result, ShellGreatsqlDatabaseTreeItem dbItem) {
//        ShellGreatsqlQuerySelectTab tab = new ShellGreatsqlQuerySelectTab();
//        tab.init(title, result, dbItem);
//        return tab;
//    }
//}
//
