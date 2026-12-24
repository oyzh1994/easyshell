package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.label.SystemLabel;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * etcd查询告警内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryAlarmTabController extends RichTabController {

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

    /**
     * 初始化告警数据
     *
     * @param alarms 告警列表
     */
    public void init(List<ShellEtcdAlarm> alarms) {
        List<ShellEtcdAlarm> items = alarms == null ? List.of() : alarms;
        this.alarmTable.getItems().setAll(items);
        boolean empty = items.isEmpty();
        this.emptyLabel.setManaged(empty);
        this.emptyLabel.setVisible(empty);
    }
}