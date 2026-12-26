package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * etcdv3告警标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3AlarmTabController extends SubTabController {

    /**
     * 告警表格
     */
    @FXML
    private FXTableView<ShellEtcdV3Alarm> alarmTable;

    @Override
    public ShellEtcdV3ServerTabController parent() {
        return (ShellEtcdV3ServerTabController) super.parent();
    }

    /**
     * 使用最新快照刷新告警
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdV3ServerSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        List<ShellEtcdV3Alarm> alarms = snapshot.getAlarms();
        this.alarmTable.getItems().setAll(alarms);
    }

    /**
     * 刷新告警
     */
    @FXML
    private void refreshAlarms() {
        this.parent().refreshAsync();
    }
}
