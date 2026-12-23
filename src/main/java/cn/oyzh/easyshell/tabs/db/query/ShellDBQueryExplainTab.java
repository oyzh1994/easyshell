package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;

/**
 * 数据库SQL解释结果标签页，用于展示执行计划与耗时等信息
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBQueryExplainTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/query/shellDBQueryExplainTab.fxml";
    }

    /**
     * 初始化
     *
     * @param title 标题
     * @param result 结果
     */
    public void init(String title, DBQueryResult result) {
        this.setTitle(title);
        this.controller().init(result);
    }

    @Override
    public ShellDBQueryExplainTabController controller() {
        return (ShellDBQueryExplainTabController) super.controller();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建实例
     *
     * @param title 标题
     * @param result 结果
     * @return 实例对象
     */
    public static ShellDBQueryExplainTab of(String title, DBQueryResult result) {
        ShellDBQueryExplainTab tab = new ShellDBQueryExplainTab();
        tab.init(title, result);
        return tab;
    }
}
