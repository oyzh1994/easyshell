package cn.oyzh.easyshell.tabs.tendis.key;

import cn.oyzh.easyshell.trees.tendis.key.ShellTendisHashKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisJsonKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisListKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisSetKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisStringKeyTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisZSetKeyTreeItem;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import javafx.fxml.FXML;
import javafx.scene.Node;

import java.util.List;

/**
 * redis键数据内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisKeyDataController extends ParentTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab dataRoot;

    /**
     * set键
     */
    @FXML
    private ShellTendisSetKeyController setKeyController;

    /**
     * zset键
     */
    @FXML
    private ShellTendisZSetKeyController zsetKeyController;

    /**
     * list键
     */
    @FXML
    private ShellTendisListKeyController listKeyController;

    /**
     * hylog键
     */
    @FXML
    private ShellTendisHylogKeyController hylogKeyController;

    /**
     * hash键
     */
    @FXML
    private ShellTendisHashKeyController hashKeyController;

    /**
     * json键
     */
    @FXML
    private ShellTendisJsonKeyController jsonKeyController;

    /**
     * string键
     */
    @FXML
    private ShellTendisStringKeyController stringKeyController;

    /**
     * stream键
     */
    @FXML
    private ShellTendisStreamKeyController streamKeyController;

    /**
     * 坐标键
     */
    @FXML
    private ShellTendisCoordinateKeyController coordinateKeyController;

    /**
     * 当前item
     */
    private ShellTendisKeyTreeItem treeItem;

    /**
     * 键扩展信息
     */
    @FXML
    private ShellTendisKeyExtraController keyExtraController;

    /**
     * 执行初始化
     *
     * @param treeItem 节点
     */
    public void init(ShellTendisKeyTreeItem treeItem) {
        this.treeItem = treeItem;
        // 隐藏旧内容
        NodeGroupUtil.disappear(this.dataRoot, "key-data");
        // 处理具体业务
        if (treeItem instanceof ShellTendisStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                this.hylogKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#hylogKey");
                NodeUtil.display(node);
            } else {
                this.stringKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#stringKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellTendisJsonKeyTreeItem item1) {
            this.jsonKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#jsonKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellTendisZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                this.coordinateKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#coordinateKey");
                NodeUtil.display(node);
            } else {
                this.zsetKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#zsetKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellTendisHashKeyTreeItem item1) {
            this.hashKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#hashKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellTendisListKeyTreeItem item1) {
            this.listKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#listKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellTendisSetKeyTreeItem item1) {
            this.setKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#setKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellTendisStreamKeyTreeItem item1) {
            this.streamKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#streamKey");
            NodeUtil.display(node);
        }
        // 处理额外信息
        this.keyExtraController.init(treeItem);
        // 刷新tab
        this.flushTab();
        // 判断这个key是否到期
        if (treeItem.isExpire()) {
            // BackgroundService.submitFXLater(() -> {
            String tips = ShellI18nHelper.tendisExpiredKeyDeleteConfirm(treeItem.key());
            if (MessageBox.confirm(tips, this.getWindow())) {
                this.treeItem.deleteByExpired();
            }
            // });
        }
    }

    /**
     * 获取键Controller
     *
     * @return 键Controller
     */
    private ShellTendisKeyController<?> getKeyController() {
        if (this.treeItem instanceof ShellTendisStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                return this.hylogKeyController;
            }
            return this.stringKeyController;
        }
        if (this.treeItem instanceof ShellTendisJsonKeyTreeItem) {
            return this.jsonKeyController;
        }
        if (this.treeItem instanceof ShellTendisZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                return this.zsetKeyController;
            }
            return this.coordinateKeyController;
        }
        if (this.treeItem instanceof ShellTendisHashKeyTreeItem) {
            return this.hashKeyController;
        }
        if (this.treeItem instanceof ShellTendisListKeyTreeItem) {
            return this.listKeyController;
        }
        if (this.treeItem instanceof ShellTendisSetKeyTreeItem) {
            return this.setKeyController;
        }
        if (this.treeItem instanceof ShellTendisStreamKeyTreeItem) {
            return this.streamKeyController;
        }
        return null;
    }

    /**
     * 重载键
     */
    public void reloadKey() {
        ShellTendisKeyController<?> controller = this.getKeyController();
        if (controller != null) {
            controller.reloadKey();
        }
    }

    /**
     * 刷新ttl
     */
    public void flushTTL() {
        //        ShellTendisKeyController<?> controller = this.getKeyController();
        //        if (controller != null) {
        //            controller.flushTTL();
        //        }
        this.keyExtraController.flushTTL();
    }

    @Override
    public List<? extends SubTabController> getSubControllers() {
        return List.of(
                this.setKeyController,
                this.zsetKeyController,
                this.hashKeyController,
                this.listKeyController,
                this.jsonKeyController,
                this.hylogKeyController,
                this.stringKeyController,
                this.streamKeyController,
                this.coordinateKeyController,
                this.keyExtraController
        );
    }

    //    @Override
    //    public void destroy() {
    //        this.setKeyController.destroy();
    //        this.zsetKeyController.destroy();
    //        this.hashKeyController.destroy();
    //        this.listKeyController.destroy();
    //        this.jsonKeyController.destroy();
    //        this.hylogKeyController.destroy();
    //        this.stringKeyController.destroy();
    //        this.streamKeyController.destroy();
    //        this.coordinateKeyController.destroy();
    //        this.keyExtraController.destroy();
    //        super.destroy();
    //    }
}
