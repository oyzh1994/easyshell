//package cn.oyzh.easyshell.tabs.tidb.query;
//
//import cn.oyzh.easyshell.query.tidb.ShellTidbExecuteResult;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * TiDB 查询结果标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbQuerySelectTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tidb/query/shellTidbQuerySelectTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     * @param dbItem 数据库树节点
//     */
//    public void init(String title, ShellTidbExecuteResult result, ShellTidbDatabaseTreeItem dbItem) {
//        this.setTitle(title);
//        this.controller().init(result, dbItem);
//    }
//
//    @Override
//    public ShellTidbQuerySelectTabController controller() {
//        return (ShellTidbQuerySelectTabController) super.controller();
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
//    public static ShellTidbQuerySelectTab of(String title, ShellTidbExecuteResult result, ShellTidbDatabaseTreeItem dbItem) {
//        ShellTidbQuerySelectTab tab = new ShellTidbQuerySelectTab();
//        tab.init(title, result, dbItem);
//        return tab;
//    }
//}
//
