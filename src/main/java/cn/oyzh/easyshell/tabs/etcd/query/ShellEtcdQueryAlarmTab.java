package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

import java.util.List;

/**
 * etcd查询告警标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryAlarmTab extends RichTab {

    /**
     * 初始化告警数据
     *
     * @param alarms 告警列表
     */
    public void init(List<ShellEtcdAlarm> alarms) {
        super.flush();
        this.controller().init(alarms);
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryAlarmTab.fxml";
    }

    @Override
    protected ShellEtcdQueryAlarmTabController controller() {
        return (ShellEtcdQueryAlarmTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdServerTabAlarms();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询告警标签页
     *
     * @param alarms 告警列表
     * @return etcd查询告警标签页
     */
    public static ShellEtcdQueryAlarmTab of(List<ShellEtcdAlarm> alarms) {
        ShellEtcdQueryAlarmTab tab = new ShellEtcdQueryAlarmTab();
        tab.init(alarms);
        return tab;
    }
}