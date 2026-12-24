//package cn.oyzh.easyshell.tabs.tdsql.query;
//
//import cn.oyzh.easyshell.query.tdsql.ShellTdsqlExecuteResult;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * TDSQL 查询结果标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlQuerySelectTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tdsql/query/shellTdsqlQuerySelectTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     * @param dbItem 数据库树节点
//     */
//    public void init(String title, ShellTdsqlExecuteResult result, ShellTdsqlDatabaseTreeItem dbItem) {
//        this.setTitle(title);
//        this.controller().init(result, dbItem);
//    }
//
//    @Override
//    public ShellTdsqlQuerySelectTabController controller() {
//        return (ShellTdsqlQuerySelectTabController) super.controller();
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
//    public static ShellTdsqlQuerySelectTab of(String title, ShellTdsqlExecuteResult result, ShellTdsqlDatabaseTreeItem dbItem) {
//        ShellTdsqlQuerySelectTab tab = new ShellTdsqlQuerySelectTab();
//        tab.init(title, result, dbItem);
//        return tab;
//    }
//}
//
