package cn.oyzh.easyshell.controller.valkey.row;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.valkey.ShellValkeyClient;
import cn.oyzh.easyshell.trees.valkey.key.ShellValkeyListKeyTreeItem;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.toggle.FXToggleGroup;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * redis添加list行
 *
 * @author oyzh
 * @since 2025-09-01
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "valkey/row/shellValkeyListElementAdd.fxml"
)
/**
 * Valkey List Element Add 控制器。
 *
 * @author oyzh
 * @since 2026-11-07
 */
public class ShellValkeyListElementAddController extends StageController {

    /**
     * 行数据
     */
    @FXML
    private Editor rowValue;

    /**
     * 插入模式
     */
    @FXML
    private FXToggleGroup insertMode;

    /**
     * redis键
     */
    private ShellValkeyListKeyTreeItem treeItem;

    /**
     * 添加行
     */
    @FXML
    private void addRow() {
        try {
            // 行数据
            String rowValue = this.rowValue.getText();
            if (StringUtil.isEmpty(rowValue)) {
                MessageBox.tipMsg(I18nHelper.contentCanNotEmpty(), this.rowValue);
                return;
            }
            // redis键
            String key = this.treeItem.key();
            // 获取键值
            int dbIndex = this.treeItem.dbIndex();
            // redis客户端
            ShellValkeyClient client = this.treeItem.client();
            // 添加行
            if (this.insertMode.selectedUserData().equals("0")) {
                client.lpushx(dbIndex, key, rowValue);
            } else if (this.insertMode.selectedUserData().equals("1")) {
                client.rpushx(dbIndex, key, rowValue);
            }
            // 结果
            this.setProp("result", true);
            // // 发送事件
            // ShellEventUtil.redisListRowAdded(this.treeItem, key, rowValue);
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 粘贴数据
     */
    @FXML
    private void pasteData() {
        this.rowValue.paste();
        this.rowValue.requestFocus();
    }

    /**
     * 清空数据
     */
    @FXML
    private void clearData() {
        this.rowValue.clear();
        this.rowValue.requestFocus();
    }

    /**
     * 解析为json
     */
    @FXML
    private void parseToJson() {
        String text = this.rowValue.getTextTrim();
        try {
            if ("json".equals(this.rowValue.getUserData())) {
                String jsonStr = JSONUtil.toJson(this.rowValue);
                this.rowValue.setText(jsonStr);
                this.rowValue.setUserData("text");
            } else if (text.contains("{") || text.contains("[") || "text".equals(this.rowValue.getUserData())) {
                String jsonStr = JSONUtil.toPretty(this.rowValue);
                this.rowValue.setText(jsonStr);
                this.rowValue.setUserData("json");
            }
        } catch (Exception ignore) {
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.treeItem = this.getProp("treeItem");
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.shellValkeyTitleListRowAdd();
    }

    @Override
    public void destroy() {
        this.rowValue.destroy();
        super.destroy();
    }
}
