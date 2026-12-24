package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdServerSnapshot;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.label.SystemLabel;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * etcd告警标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdAlarmTabController extends SubTabController {

    /**
     * 无告警提示
     */
    @FXML
    private SystemLabel emptyLabel;

    /**
     * 告警表格
     */
    @FXML
    private FXTableView<ShellEtcdAlarm> alarmTable;

    @Override
    public ShellEtcdServerTabController parent() {
        return (ShellEtcdServerTabController) super.parent();
    }

    /**
     * 使用最新快照刷新告警
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdServerSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        List<ShellEtcdAlarm> alarms = snapshot.getAlarms();
        this.alarmTable.getItems().setAll(alarms);
        boolean empty = alarms.isEmpty();
        this.emptyLabel.setManaged(empty);
        this.emptyLabel.setVisible(empty);
    }

    /**
     * 刷新告警
     */
    @FXML
    private void refreshAlarms() {
        this.parent().refreshAsync();
    }
}