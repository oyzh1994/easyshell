package cn.oyzh.easyshell.controller.kvrocks.row;

import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksStringKeyTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.List;
import java.util.stream.Collectors;

/**
 * redis添加hyLog元素
 *
 * @author oyzh
 * @since 2027-01-02
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "kvrocks/row/shellKVRocksHylogElementsAdd.fxml"
)
/**
 * KVRocks Hylog Elements Add 控制器。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksHylogElementsAddController extends StageController {

    /**
     * 行数据
     */
    @FXML
    private Editor rowValue;

    /**
     * redis键
     */
    private ShellKVRocksStringKeyTreeItem treeItem;

    /**
     * 添加行
     */
    @FXML
    private void addRow() {
        try {
            // 行数据
            String rowValue = this.rowValue.getText();
            if (StringUtil.isEmpty(rowValue) || StringUtil.isBlank(rowValue)) {
                MessageBox.tipMsg(I18nHelper.contentCanNotEmpty(), this.rowValue);
                return;
            }
            List<String> elements = rowValue.lines().collect(Collectors.toList());
            CollectionUtil.removeBlank(elements);
            if (elements.isEmpty()) {
                MessageBox.tipMsg(I18nHelper.contentCanNotEmpty(), this.rowValue);
                return;
            }
            // redis键
            String key = this.treeItem.key();
            // 获取键值
            int dbIndex = this.treeItem.dbIndex();
            // redis客户端
            ShellKVRocksClient client = this.treeItem.client();
            String[] array = ArrayUtil.toArray(elements, String.class);
            if (client.pfadd(dbIndex, key, array) <= 0) {
                MessageBox.warn(ShellI18nHelper.kvrocksAddTip3(), this.getWindow());
                return;
            }
            // 结果
            this.setProp("result", true);
            // // 发送事件
            // ShellEventUtil.kvrocksHyLogElementsAdded(this.treeItem, key, array);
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

    @Override
    public void onWindowShown(WindowEvent event) {
        this.treeItem = this.getProp("treeItem");
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.shellKVRocksTitleHyLogElementsAdd();
    }

    @Override
    public void destroy() {
        this.rowValue.destroy();
        super.destroy();
    }
}
