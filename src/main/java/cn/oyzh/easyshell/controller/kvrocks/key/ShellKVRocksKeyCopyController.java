package cn.oyzh.easyshell.controller.kvrocks.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.fx.kvrocks.ShellKVRocksDatabaseComboBox;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksKeyTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.button.SubmitButton;
import cn.oyzh.fx.plus.gui.text.field.DisabledTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * redis键复制业务
 *
 * @author oyzh
 * @since 2027-01-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "kvrocks/key/shellKVRocksKeyCopy.fxml"
)
/**
 * KVRocks Key Copy 控制器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksKeyCopyController extends StageController {

    /**
     * 键
     */
    @FXML
    private DisabledTextField key;

    /**
     * 存在时替换
     */
    @FXML
    private FXCheckBox replace;

    /**
     * 目标数据库
     */
    @FXML
    private ShellKVRocksDatabaseComboBox targetDB;

    /**
     * redis客户端
     */
    private ShellKVRocksClient client;

    /**
     * 提交按钮
     */
    @FXML
    private SubmitButton submit;

    /**
     * 树节点
     */
    private ShellKVRocksKeyTreeItem treeItem;

    /**
     * 转移键
     */
    @FXML
    private void copyKey() {
        String key = this.treeItem.key();
        int fromDBIndex = this.treeItem.dbIndex();
        int targetDBIndex = this.targetDB.getDB();
        try {
            this.client.throwClusterException();
            this.client.throwSentinelException();
            this.client.throwCommandException("copy");
            if (targetDBIndex == fromDBIndex) {
                MessageBox.warn(ShellI18nHelper.kvrocksMoveTip1(), this.getWindow());
                return;
            }
            // 移动键
            boolean result = this.client.copy(fromDBIndex, key, key, targetDBIndex, this.replace.isSelected());
            if (result) {
                this.setProp("dbIndex", targetDBIndex);
                // ShellEventUtil.kvrocksKeyCopied(this.client.shellConnect(), List.of(key), fromDBIndex, targetDBIndex);
                // MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(ShellI18nHelper.kvrocksCopyTip1(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    protected void bindListeners() {
        // 权限变化处理
        this.targetDB.selectedIndexChanged((observable, oldValue, newValue) -> {
            if (newValue.intValue() == this.treeItem.dbIndex()) {
                this.submit.disable();
            } else {
                this.submit.enable();
            }
        });
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
        this.treeItem = this.getProp("treeItem");
        this.client = this.treeItem.client();
        this.key.text(this.treeItem.key() + "（db" + this.treeItem.dbIndex() + "）");
        this.targetDB.setDbCount(this.client.databases());
        this.targetDB.selectFirst();
        this.targetDB.requestFocus();
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.copyKey();
    }
}
