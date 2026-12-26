package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

import java.util.List;

/**
 * etcdv3查询告警标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryAlarmTab extends RichTab {

    /**
     * 初始化告警数据
     *
     * @param alarms 告警列表
     */
    public void init(List<ShellEtcdV3Alarm> alarms) {
        super.flush();
        this.controller().init(alarms);
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryAlarmTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryAlarmTabController controller() {
        return (ShellEtcdV3QueryAlarmTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdv3ServerTabAlarms();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcdv3查询告警标签页
     *
     * @param alarms 告警列表
     * @return etcdv3查询告警标签页
     */
    public static ShellEtcdV3QueryAlarmTab of(List<ShellEtcdV3Alarm> alarms) {
        ShellEtcdV3QueryAlarmTab tab = new ShellEtcdV3QueryAlarmTab();
        tab.init(alarms);
        return tab;
    }
}