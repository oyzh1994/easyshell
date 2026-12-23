package cn.oyzh.easyshell.tabs.zk.query;

import cn.oyzh.easyshell.dto.zk.ShellZKEnvNode;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

import java.util.List;

/**
 * zk查询环境变量标签页
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKQueryEnvTab extends RichTab {

    /**
     * 初始化环境变量数据
     *
     * @param envNodes 环境变量节点
     */
    public void init(List<ShellZKEnvNode> envNodes) {
        super.flush();
        this.controller().init(envNodes);
    }

    @Override
    protected String url() {
        return "/tabs/zk/query/shellZKQueryEnvTab.fxml";
    }

    @Override
    protected ShellZKQueryEnvTabController controller() {
        return (ShellZKQueryEnvTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.env();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建zk查询环境变量标签页
     *
     * @param envNodes 环境变量节点
     * @return zk查询环境变量标签页
     */
    public static ShellZKQueryEnvTab of(List<ShellZKEnvNode> envNodes) {
        ShellZKQueryEnvTab tab = new ShellZKQueryEnvTab();
        tab.init(envNodes);
        return tab;
    }
}
