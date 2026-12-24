//package cn.oyzh.easyshell.tabs.greatsql.query;
//
//import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlExplainResult;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * GreatSQL 查询执行计划标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlQueryExplainTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "greatsql/query/shellGreatsqlQueryExplainTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     */
//    public void init(String title, ShellGreatsqlExplainResult result) {
//        this.setTitle(title);
//        this.controller().init(result);
//    }
//
//    @Override
//    public ShellGreatsqlQueryExplainTabController controller() {
//        return (ShellGreatsqlQueryExplainTabController) super.controller();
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
//     * @return 实例对象
//     */
//    public static ShellGreatsqlQueryExplainTab of(String title, ShellGreatsqlExplainResult result) {
//        ShellGreatsqlQueryExplainTab tab = new ShellGreatsqlQueryExplainTab();
//        tab.init(title, result);
//        return tab;
//    }
//}
//
