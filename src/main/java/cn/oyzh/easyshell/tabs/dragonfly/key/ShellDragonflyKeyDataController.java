package cn.oyzh.easyshell.tabs.dragonfly.key;

import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyHashKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyJsonKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyListKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflySetKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyStringKeyTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyZSetKeyTreeItem;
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
 * dragonfly键数据内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeyDataController extends ParentTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab dataRoot;

    /**
     * set键
     */
    @FXML
    private ShellDragonflySetKeyController setKeyController;

    /**
     * zset键
     */
    @FXML
    private ShellDragonflyZSetKeyController zsetKeyController;

    /**
     * list键
     */
    @FXML
    private ShellDragonflyListKeyController listKeyController;

    /**
     * hylog键
     */
    @FXML
    private ShellDragonflyHylogKeyController hylogKeyController;

    /**
     * hash键
     */
    @FXML
    private ShellDragonflyHashKeyController hashKeyController;

    /**
     * json键
     */
    @FXML
    private ShellDragonflyJsonKeyController jsonKeyController;

    /**
     * string键
     */
    @FXML
    private ShellDragonflyStringKeyController stringKeyController;

    /**
     * stream键
     */
    @FXML
    private ShellDragonflyStreamKeyController streamKeyController;

    /**
     * 坐标键
     */
    @FXML
    private ShellDragonflyCoordinateKeyController coordinateKeyController;

    /**
     * 当前item
     */
    private ShellDragonflyKeyTreeItem treeItem;

    /**
     * 键扩展信息
     */
    @FXML
    private ShellDragonflyKeyExtraController keyExtraController;

    /**
     * 执行初始化
     *
     * @param treeItem 节点
     */
    public void init(ShellDragonflyKeyTreeItem treeItem) {
        this.treeItem = treeItem;
        // 隐藏旧内容
        NodeGroupUtil.disappear(this.dataRoot, "key-data");
        // 处理具体业务
        if (treeItem instanceof ShellDragonflyStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                this.hylogKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#hylogKey");
                NodeUtil.display(node);
            } else {
                this.stringKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#stringKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellDragonflyJsonKeyTreeItem item1) {
            this.jsonKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#jsonKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellDragonflyZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                this.coordinateKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#coordinateKey");
                NodeUtil.display(node);
            } else {
                this.zsetKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#zsetKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellDragonflyHashKeyTreeItem item1) {
            this.hashKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#hashKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellDragonflyListKeyTreeItem item1) {
            this.listKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#listKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellDragonflySetKeyTreeItem item1) {
            this.setKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#setKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellDragonflyStreamKeyTreeItem item1) {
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
            String tips = ShellI18nHelper.dragonflyExpiredKeyDeleteConfirm(treeItem.key());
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
    private ShellDragonflyKeyController<?> getKeyController() {
        if (this.treeItem instanceof ShellDragonflyStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                return this.hylogKeyController;
            }
            return this.stringKeyController;
        }
        if (this.treeItem instanceof ShellDragonflyJsonKeyTreeItem) {
            return this.jsonKeyController;
        }
        if (this.treeItem instanceof ShellDragonflyZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                return this.zsetKeyController;
            }
            return this.coordinateKeyController;
        }
        if (this.treeItem instanceof ShellDragonflyHashKeyTreeItem) {
            return this.hashKeyController;
        }
        if (this.treeItem instanceof ShellDragonflyListKeyTreeItem) {
            return this.listKeyController;
        }
        if (this.treeItem instanceof ShellDragonflySetKeyTreeItem) {
            return this.setKeyController;
        }
        if (this.treeItem instanceof ShellDragonflyStreamKeyTreeItem) {
            return this.streamKeyController;
        }
        return null;
    }

    /**
     * 重载键
     */
    public void reloadKey() {
        ShellDragonflyKeyController<?> controller = this.getKeyController();
        if (controller != null) {
            controller.reloadKey();
        }
    }

    /**
     * 刷新ttl
     */
    public void flushTTL() {
        //        ShellDragonflyKeyController<?> controller = this.getKeyController();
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
