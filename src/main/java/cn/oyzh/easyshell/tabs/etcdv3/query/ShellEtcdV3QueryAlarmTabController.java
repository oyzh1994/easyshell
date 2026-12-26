package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.label.SystemLabel;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * etcdv3查询告警内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryAlarmTabController extends RichTabController {

    /**
     * 无告警提示
     */
    @FXML
    private SystemLabel emptyLabel;

    /**
     * 告警表格
     */
    @FXML
    private FXTableView<ShellEtcdV3Alarm> alarmTable;

    /**
     * 初始化告警数据
     *
     * @param alarms 告警列表
     */
    public void init(List<ShellEtcdV3Alarm> alarms) {
        List<ShellEtcdV3Alarm> items = alarms == null ? List.of() : alarms;
        this.alarmTable.getItems().setAll(items);
        boolean empty = items.isEmpty();
        this.emptyLabel.setManaged(empty);
        this.emptyLabel.setVisible(empty);
    }
}