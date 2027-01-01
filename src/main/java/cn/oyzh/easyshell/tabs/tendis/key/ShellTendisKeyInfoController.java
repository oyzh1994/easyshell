package cn.oyzh.easyshell.tabs.tendis.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.easyshell.tendis.ShellTendisKeyUtil;
import cn.oyzh.easyshell.tendis.key.ShellTendisKey;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisKeyTreeItem;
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
 * redis键信息组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisKeyInfoController extends RichTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab infoRoot;

    /**
     * redis客户端
     */
    private ShellTendisClient client;

    /**
     * redis键
     */
    private ShellTendisKey tendisKey;

    /**
     * redis树节点
     */
    private ShellTendisKeyTreeItem treeItem;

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
                ShellI18nHelper.label(I18nHelper.encoding(), this.tendisKey.getObjectedEncoding()) + System.lineSeparator() +
                ShellI18nHelper.label(I18nHelper.idleTime(), this.tendisKey.getObjectIdletime()) + System.lineSeparator() +
                ShellI18nHelper.label(I18nHelper.refcount(), this.tendisKey.getObjectRefcount()) + System.lineSeparator();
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
     * @param treeItem redis树键
     */
    public void init(ShellTendisKeyTreeItem treeItem) {
        if (treeItem == null || treeItem.getTreeView() == null) {
            return;
        }
        // 重置渲染标志位
        this.treeItem = treeItem;
        this.tendisKey = treeItem.value();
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
                ShellTendisKeyUtil.keyObject(this.tendisKey, dbIndex, key, this.client);
                this.objectIdletime.text(ShellI18nHelper.label(I18nHelper.idleTime(), this.tendisKey.objectIdletimeString()));
                this.objectRefcount.text(ShellI18nHelper.label(I18nHelper.refcount(), this.tendisKey.objectRefcountString()));
                this.objectEncoding.text(ShellI18nHelper.label(I18nHelper.encoding(), this.tendisKey.objectedEncodingString()));
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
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
