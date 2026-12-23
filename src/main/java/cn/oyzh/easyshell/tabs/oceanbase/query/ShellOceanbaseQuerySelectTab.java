//package cn.oyzh.easyshell.tabs.oceanbase.query;
//
//import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseExecuteResult;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * OceanBase 查询结果标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseQuerySelectTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "oceanbase/query/shellOceanbaseQuerySelectTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     * @param dbItem 数据库树节点
//     */
//    public void init(String title, ShellOceanbaseExecuteResult result, ShellOceanbaseDatabaseTreeItem dbItem) {
//        this.setTitle(title);
//        this.controller().init(result, dbItem);
//    }
//
//    @Override
//    public ShellOceanbaseQuerySelectTabController controller() {
//        return (ShellOceanbaseQuerySelectTabController) super.controller();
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
//    public static ShellOceanbaseQuerySelectTab of(String title, ShellOceanbaseExecuteResult result, ShellOceanbaseDatabaseTreeItem dbItem) {
//        ShellOceanbaseQuerySelectTab tab = new ShellOceanbaseQuerySelectTab();
//        tab.init(title, result, dbItem);
//        return tab;
//    }
//}
//
