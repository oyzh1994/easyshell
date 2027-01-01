package cn.oyzh.easyshell.tabs.dragonfly.key;

import cn.oyzh.common.log.JulLog;

import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyKeyUtil;
import cn.oyzh.easyshell.dragonfly.key.ShellDragonflyKey;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeyTreeItem;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * dragonfly键信息组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeyInfoController extends RichTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab infoRoot;

    /**
     * dragonfly客户端
     */
    private ShellDragonflyClient client;

    /**
     * dragonfly键
     */
    private ShellDragonflyKey dragonflyKey;

    /**
     * dragonfly树节点
     */
    private ShellDragonflyKeyTreeItem treeItem;

    /**
     * 编码
     */
    @FXML
    private FXLabel objectEncoding;

    /**
     * 空闲时间
     */
    @FXML
    private FXLabel objectIdletime;

    /**
     * 引用数量
     */
    @FXML
    private FXLabel objectRefcount;

    /**
     * 复制信息
     */
    @FXML
    private void copy() {
        String builder = ShellI18nHelper.label(I18nHelper.keyName(), this.treeItem.key()) + System.lineSeparator() +
                ShellI18nHelper.label(I18nHelper.database(), this.treeItem.dbIndex()) + System.lineSeparator() +
                ShellI18nHelper.label(I18nHelper.encoding(), this.dragonflyKey.getObjectedEncoding()) + System.lineSeparator() +
                ShellI18nHelper.label(I18nHelper.idleTime(), this.dragonflyKey.getObjectIdletime()) + System.lineSeparator() +
                ShellI18nHelper.label(I18nHelper.refcount(), this.dragonflyKey.getObjectRefcount()) + System.lineSeparator();
        ClipboardUtil.setStringAndTip(builder);
    }

    /**
     * 刷新信息
     */
    @FXML
    private void refresh() {
        this.initObject();
    }

    /**
     * 初始化组件
     *
     * @param treeItem dragonfly树键
     */
    public void init(ShellDragonflyKeyTreeItem treeItem) {
        if (treeItem == null || treeItem.getTreeView() == null) {
            return;
        }
        // 重置渲染标志位
        this.treeItem = treeItem;
        this.dragonflyKey = treeItem.value();
        this.client = treeItem.client();
        // 选中时则更新
        if (this.infoRoot.isSelected()) {
            this.initObject();
        }
    }

    /**
     * 初始化对象
     */
    protected void initObject() {
        if (this.treeItem != null) {
            try {
                String key = this.treeItem.key();
                int dbIndex = this.treeItem.dbIndex();
                ShellDragonflyKeyUtil.keyObject(this.dragonflyKey, dbIndex, key, this.client);
                this.objectIdletime.text(ShellI18nHelper.label(I18nHelper.idleTime(), this.dragonflyKey.objectIdletimeString()));
                this.objectRefcount.text(ShellI18nHelper.label(I18nHelper.refcount(), this.dragonflyKey.objectRefcountString()));
                this.objectEncoding.text(ShellI18nHelper.label(I18nHelper.encoding(), this.dragonflyKey.objectedEncodingString()));
            } catch (Exception ex) {
                JulLog.warn("Unexpected error in ShellDragonflyKeyInfoController.", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resourceBundle) {
        super.initialize(location, resourceBundle);
        this.infoRoot.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                this.initObject();
            }
        });
    }
}
