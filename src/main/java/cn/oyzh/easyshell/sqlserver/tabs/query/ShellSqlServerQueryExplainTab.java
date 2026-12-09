//package cn.oyzh.easyshell.sqlserver.tabs.query;
//
//import cn.oyzh.easyshell.sqlserver.query.ShellSqlServerExplainResult;
//import cn.oyzh.fx.gui.tabs.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * SqlServerSQL解释结果标签页，用于展示执行计划与耗时等信息
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellSqlServerQueryExplainTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return "/sqlserver/tabs/query/shellSqlServerQueryExplainTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     */
//    public void init(String title, ShellSqlServerExplainResult result) {
//        this.setTitle(title);
//        this.controller().init(result);
//    }
//
//    @Override
//    public ShellSqlServerQueryExplainTabController controller() {
//        return (ShellSqlServerQueryExplainTabController) super.controller();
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
//    public static ShellSqlServerQueryExplainTab of(String title, ShellSqlServerExplainResult result) {
//        ShellSqlServerQueryExplainTab tab = new ShellSqlServerQueryExplainTab();
//        tab.init(title, result);
//        return tab;
//    }
//}
//