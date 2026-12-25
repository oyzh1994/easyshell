//package cn.oyzh.easyshell.tabs.db2.query;
//
//import cn.oyzh.easyshell.query.db2.ShellDb2ExecuteResult;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * Db2查询结果标签页，用于展示查询执行结果
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2QuerySelectTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "db2/query/shellDb2QuerySelectTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     * @param dbItem 数据库树节点
//     */
//    public void init(String title, ShellDb2ExecuteResult result, ShellDb2SchemaTreeItem dbItem) {
//        this.setTitle(title);
//        this.controller().init(result, dbItem);
//    }
//
//    @Override
//    public ShellDb2QuerySelectTabController controller() {
//        return (ShellDb2QuerySelectTabController) super.controller();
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
//    public static ShellDb2QuerySelectTab of(String title, ShellDb2ExecuteResult result, ShellDb2SchemaTreeItem dbItem) {
//        ShellDb2QuerySelectTab tab = new ShellDb2QuerySelectTab();
//        tab.init(title, result, dbItem);
//        return tab;
//    }
//}
//
