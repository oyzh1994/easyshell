package cn.oyzh.easyshell.tabs.kvrocks.key;

import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksHashKeyTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksJsonKeyTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksKeyTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksListKeyTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksSetKeyTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksStringKeyTreeItem;
import cn.oyzh.easyshell.trees.kvrocks.key.ShellKVRocksZSetKeyTreeItem;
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
 * @since 2027-01-02
 */
public class ShellKVRocksKeyDataController extends ParentTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab dataRoot;

    /**
     * set键
     */
    @FXML
    private ShellKVRocksSetKeyController setKeyController;

    /**
     * zset键
     */
    @FXML
    private ShellKVRocksZSetKeyController zsetKeyController;

    /**
     * list键
     */
    @FXML
    private ShellKVRocksListKeyController listKeyController;

    /**
     * hylog键
     */
    @FXML
    private ShellKVRocksHylogKeyController hylogKeyController;

    /**
     * hash键
     */
    @FXML
    private ShellKVRocksHashKeyController hashKeyController;

    /**
     * json键
     */
    @FXML
    private ShellKVRocksJsonKeyController jsonKeyController;

    /**
     * string键
     */
    @FXML
    private ShellKVRocksStringKeyController stringKeyController;

    /**
     * stream键
     */
    @FXML
    private ShellKVRocksStreamKeyController streamKeyController;

    /**
     * 坐标键
     */
    @FXML
    private ShellKVRocksCoordinateKeyController coordinateKeyController;

    /**
     * 当前item
     */
    private ShellKVRocksKeyTreeItem treeItem;

    /**
     * 键扩展信息
     */
    @FXML
    private ShellKVRocksKeyExtraController keyExtraController;

    /**
     * 执行初始化
     *
     * @param treeItem 节点
     */
    public void init(ShellKVRocksKeyTreeItem treeItem) {
        this.treeItem = treeItem;
        // 隐藏旧内容
        NodeGroupUtil.disappear(this.dataRoot, "key-data");
        // 处理具体业务
        if (treeItem instanceof ShellKVRocksStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                this.hylogKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#hylogKey");
                NodeUtil.display(node);
            } else {
                this.stringKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#stringKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellKVRocksJsonKeyTreeItem item1) {
            this.jsonKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#jsonKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellKVRocksZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                this.coordinateKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#coordinateKey");
                NodeUtil.display(node);
            } else {
                this.zsetKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#zsetKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellKVRocksHashKeyTreeItem item1) {
            this.hashKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#hashKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellKVRocksListKeyTreeItem item1) {
            this.listKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#listKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellKVRocksSetKeyTreeItem item1) {
            this.setKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#setKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellKVRocksStreamKeyTreeItem item1) {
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
            String tips = ShellI18nHelper.kvrocksExpiredKeyDeleteConfirm(treeItem.key());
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
    private ShellKVRocksKeyController<?> getKeyController() {
        if (this.treeItem instanceof ShellKVRocksStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                return this.hylogKeyController;
            }
            return this.stringKeyController;
        }
        if (this.treeItem instanceof ShellKVRocksJsonKeyTreeItem) {
            return this.jsonKeyController;
        }
        if (this.treeItem instanceof ShellKVRocksZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                return this.zsetKeyController;
            }
            return this.coordinateKeyController;
        }
        if (this.treeItem instanceof ShellKVRocksHashKeyTreeItem) {
            return this.hashKeyController;
        }
        if (this.treeItem instanceof ShellKVRocksListKeyTreeItem) {
            return this.listKeyController;
        }
        if (this.treeItem instanceof ShellKVRocksSetKeyTreeItem) {
            return this.setKeyController;
        }
        if (this.treeItem instanceof ShellKVRocksStreamKeyTreeItem) {
            return this.streamKeyController;
        }
        return null;
    }

    /**
     * 重载键
     */
    public void reloadKey() {
        ShellKVRocksKeyController<?> controller = this.getKeyController();
        if (controller != null) {
            controller.reloadKey();
        }
    }

    /**
     * 刷新ttl
     */
    public void flushTTL() {
        //        ShellKVRocksKeyController<?> controller = this.getKeyController();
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
