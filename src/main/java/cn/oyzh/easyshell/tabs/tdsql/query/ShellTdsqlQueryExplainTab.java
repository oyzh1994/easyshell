//package cn.oyzh.easyshell.tabs.tdsql.query;
//
//import cn.oyzh.easyshell.query.tdsql.ShellTdsqlExplainResult;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * TDSQL 查询执行计划标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlQueryExplainTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tdsql/query/shellTdsqlQueryExplainTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     */
//    public void init(String title, ShellTdsqlExplainResult result) {
//        this.setTitle(title);
//        this.controller().init(result);
//    }
//
//    @Override
//    public ShellTdsqlQueryExplainTabController controller() {
//        return (ShellTdsqlQueryExplainTabController) super.controller();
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
//    public static ShellTdsqlQueryExplainTab of(String title, ShellTdsqlExplainResult result) {
//        ShellTdsqlQueryExplainTab tab = new ShellTdsqlQueryExplainTab();
//        tab.init(title, result);
//        return tab;
//    }
//}
//
