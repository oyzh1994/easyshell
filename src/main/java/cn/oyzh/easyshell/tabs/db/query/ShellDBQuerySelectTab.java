package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;

/**
 * 数据库查询结果标签页，用于展示查询执行结果
 * <p>
 * 各数据库共用此标签页，记录的增删改由
 * {@link ShellQueryTarget} 提供。
 *
 * @author oyzh
 * @since 2026-12-03
 */
public class ShellDBQuerySelectTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/query/shellDBQuerySelectTab.fxml";
    }

    /**
     * 初始化
     *
     * @param title  标题
     * @param result 结果
     * @param target 查询页目标
     */
    public void init(String title, DBQueryResult result, ShellQueryTarget target) {
        this.setTitle(title);
        this.controller().init(result, target);
    }

    @Override
    public ShellDBQuerySelectTabController controller() {
        return (ShellDBQuerySelectTabController) super.controller();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建实例
     *
     * @param title  标题
     * @param result 结果
     * @param target 查询页目标
     * @return 实例对象
     */
    public static ShellDBQuerySelectTab of(String title, DBQueryResult result, ShellQueryTarget target) {
        ShellDBQuerySelectTab tab = new ShellDBQuerySelectTab();
        tab.init(title, result, target);
        return tab;
    }
}
