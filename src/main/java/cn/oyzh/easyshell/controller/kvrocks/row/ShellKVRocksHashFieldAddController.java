package cn.oyzh.easyshell.controller.kvrocks.row;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksHashKeyTreeItem;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

/**
 * redis添加hash字段
 *
 * @author oyzh
 * @since 2027-01-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "kvrocks/row/shellKVRocksHashFieldAdd.fxml"
)
/**
 * KVRocks Hash Field Add 控制器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksHashFieldAddController extends StageController {

    /**
     * 字段
     */
    @FXML
    private Editor fieldName;

    /**
     * 行数据
     */
    @FXML
    private Editor rowValue;

    /**
     * redis键
     */
    private ShellKVRocksHashKeyTreeItem treeItem;

    /**
     * 添加行
     */
    @FXML
    private void addRow() {
        try {
            String fieldName = this.fieldName.getText();
            if (fieldName == null) {
                MessageBox.tipMsg(I18nHelper.contentCanNotEmpty(), this.fieldName);
                return;
            }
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
            ShellKVRocksClient client = this.treeItem.client();
            if (client.hexists(dbIndex, key, fieldName)) {
                MessageBox.warn(ShellI18nHelper.fieldAlreadyExists(fieldName), this.getWindow());
                return;
            }
            // 添加元素
            client.hset(dbIndex, key, fieldName, rowValue);
            // 结果
            this.setProp("result", true);
            // // 发送事件
            // ShellEventUtil.kvrocksHashFieldAdded(this.treeItem, key, fieldValue, rowValue);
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
                this.rowValue.text(jsonStr);
                this.rowValue.setUserData("text");
            } else if (text.contains("{") || text.contains("[") || "text".equals(this.rowValue.getUserData())) {
                String jsonStr = JSONUtil.toPretty(this.rowValue);
                this.rowValue.text(jsonStr);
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
        return ShellI18nHelper.shellKVRocksTitleHashFieldAdd();
    }

    @Override
    public void destroy() {
        this.fieldName.destroy();
        this.rowValue.destroy();
        super.destroy();
    }
}
