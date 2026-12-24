//package cn.oyzh.easyshell.tabs.polardb.query;
//
//import cn.oyzh.easyshell.query.polardb.ShellPolardbExplainResult;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * PolarDB 查询执行计划标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbQueryExplainTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "polardb/query/shellPolardbQueryExplainTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     */
//    public void init(String title, ShellPolardbExplainResult result) {
//        this.setTitle(title);
//        this.controller().init(result);
//    }
//
//    @Override
//    public ShellPolardbQueryExplainTabController controller() {
//        return (ShellPolardbQueryExplainTabController) super.controller();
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
//    public static ShellPolardbQueryExplainTab of(String title, ShellPolardbExplainResult result) {
//        ShellPolardbQueryExplainTab tab = new ShellPolardbQueryExplainTab();
//        tab.init(title, result);
//        return tab;
//    }
//}
//
