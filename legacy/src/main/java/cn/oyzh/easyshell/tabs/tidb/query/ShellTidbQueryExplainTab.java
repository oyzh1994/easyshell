//package cn.oyzh.easyshell.tabs.tidb.query;
//
//import cn.oyzh.easyshell.query.tidb.ShellTidbExplainResult;
//import cn.oyzh.fx.plus.tabs.gui.RichTab;
//import cn.oyzh.fx.plus.FXConst;
//
///**
// * TiDB 查询执行计划标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbQueryExplainTab extends RichTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tidb/query/shellTidbQueryExplainTab.fxml";
//    }
//
//    /**
//     * 初始化
//     *
//     * @param title 标题
//     * @param result 结果
//     */
//    public void init(String title, ShellTidbExplainResult result) {
//        this.setTitle(title);
//        this.controller().init(result);
//    }
//
//    @Override
//    public ShellTidbQueryExplainTabController controller() {
//        return (ShellTidbQueryExplainTabController) super.controller();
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
//    public static ShellTidbQueryExplainTab of(String title, ShellTidbExplainResult result) {
//        ShellTidbQueryExplainTab tab = new ShellTidbQueryExplainTab();
//        tab.init(title, result);
//        return tab;
//    }
//}
//
