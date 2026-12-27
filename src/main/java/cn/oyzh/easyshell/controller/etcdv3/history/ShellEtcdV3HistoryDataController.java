package cn.oyzh.easyshell.controller.etcdv3.history;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3HistoryData;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.fx.etcdv3.ShellEtcdV3HistoryDataTableView;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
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
 * etcdv3键历史版本业务（基于etcdv3 MVCC版本历史）
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        multipliable = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "etcdv3/history/shellEtcdV3HistoryData.fxml"
)
/**
 * Etcd V 3 History Data 控制器。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3HistoryDataController extends StageController {

    /**
     * 历史版本列表
     */
    @FXML
    private ShellEtcdV3HistoryDataTableView listTable;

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
                this.historyTip.text(ShellI18nHelper.etcdv3HistoryTip(result.getHistories().size(), result.isCompacted()));
            }
        });
    }

    /**
     * 显示历史数据
     *
     * @param data 历史数据
     */
    private void showData(ShellEtcdV3HistoryData data) {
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
        ShellEtcdV3Client client = this.getProp("client");
        String key = this.getProp("key");
        ShellEtcdV3TreeView treeView = this.getProp("treeView");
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