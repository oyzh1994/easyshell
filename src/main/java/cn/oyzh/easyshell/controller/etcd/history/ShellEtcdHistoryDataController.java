package cn.oyzh.easyshell.controller.etcd.history;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryData;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.fx.etcd.ShellEtcdHistoryDataTableView;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

/**
 * etcd键历史版本业务（基于etcd MVCC版本历史）
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "etcd/history/shellEtcdHistoryData.fxml"
)
public class ShellEtcdHistoryDataController extends StageController {

    /**
     * 历史版本列表
     */
    @FXML
    private ShellEtcdHistoryDataTableView listTable;

    /**
     * 历史数据展示
     */
    @FXML
    private ShellDataEditor editor;

    /**
     * 提示信息
     */
    @FXML
    private FXLabel historyTip;

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.listTable.selectedItemChanged((observable, oldValue, newValue) -> this.showData(newValue));
        this.listTable.setOnLoaded(result -> {
            if (result != null) {
                this.historyTip.text(ShellI18nHelper.etcdHistoryTip(result.getHistories().size(), result.isCompacted()));
            }
        });
    }

    /**
     * 显示历史数据
     *
     * @param data 历史数据
     */
    private void showData(ShellEtcdHistoryData data) {
        if (data == null || data.isDeleted()) {
            this.editor.clear();
            this.editor.disable();
        } else {
            this.editor.showData(data.getData());
            this.editor.enable();
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.hideOnEscape();
        ShellEtcdClient client = this.getProp("client");
        String key = this.getProp("key");
        ShellEtcdTreeView treeView = this.getProp("treeView");
        this.listTable.init(client, key, treeView);
        this.appendTitle("[" + key + "]");
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.dataHistory();
    }

    @Override
    public void destroy() {
        this.editor.destroy();
        super.destroy();
    }
}