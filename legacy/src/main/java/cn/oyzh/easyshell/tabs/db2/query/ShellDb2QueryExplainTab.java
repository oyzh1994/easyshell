//package cn.oyzh.easyshell.tabs.db2.query;
//
//import cn.oyzh.easyshell.query.db2.ShellDb2ExplainResult;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * Db2SQL解释结果标签页，用于展示执行计划与耗时等信息
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2QueryExplainTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "db2/query/shellDb2QueryExplainTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     */
//    public void init(String title, ShellDb2ExplainResult result) {
//        this.setTitle(title);
//        this.controller().init(result);
//    }
//
//    @Override
//    public ShellDb2QueryExplainTabController controller() {
//        return (ShellDb2QueryExplainTabController) super.controller();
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
//    public static ShellDb2QueryExplainTab of(String title, ShellDb2ExplainResult result) {
//        ShellDb2QueryExplainTab tab = new ShellDb2QueryExplainTab();
//        tab.init(title, result);
//        return tab;
//    }
//}
//
