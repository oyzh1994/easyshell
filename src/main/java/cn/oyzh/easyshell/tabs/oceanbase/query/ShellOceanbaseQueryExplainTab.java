//package cn.oyzh.easyshell.tabs.oceanbase.query;
//
//import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseExplainResult;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * OceanBase 查询执行计划标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseQueryExplainTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "oceanbase/query/shellOceanbaseQueryExplainTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     */
//    public void init(String title, ShellOceanbaseExplainResult result) {
//        this.setTitle(title);
//        this.controller().init(result);
//    }
//
//    @Override
//    public ShellOceanbaseQueryExplainTabController controller() {
//        return (ShellOceanbaseQueryExplainTabController) super.controller();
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
//    public static ShellOceanbaseQueryExplainTab of(String title, ShellOceanbaseExplainResult result) {
//        ShellOceanbaseQueryExplainTab tab = new ShellOceanbaseQueryExplainTab();
//        tab.init(title, result);
//        return tab;
//    }
//}
//
