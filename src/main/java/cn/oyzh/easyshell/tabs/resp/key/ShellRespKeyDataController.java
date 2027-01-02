package cn.oyzh.easyshell.tabs.resp.key;

import cn.oyzh.easyshell.trees.resp.key.ShellRespHashKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespJsonKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespListKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespSetKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespStreamKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespStringKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespVectorKeyTreeItem;
import cn.oyzh.easyshell.trees.resp.key.ShellRespZSetKeyTreeItem;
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
public class ShellRespKeyDataController extends ParentTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab dataRoot;

    /**
     * set键
     */
    @FXML
    private ShellRespSetKeyController setKeyController;

    /**
     * zset键
     */
    @FXML
    private ShellRespZSetKeyController zsetKeyController;

    /**
     * list键
     */
    @FXML
    private ShellRespListKeyController listKeyController;

    /**
     * hylog键
     */
    @FXML
    private ShellRespHylogKeyController hylogKeyController;

    /**
     * hash键
     */
    @FXML
    private ShellRespHashKeyController hashKeyController;

    /**
     * json键
     */
    @FXML
    private ShellRespJsonKeyController jsonKeyController;

    /**
     * string键
     */
    @FXML
    private ShellRespStringKeyController stringKeyController;

    /**
     * 向量集合键
     */
    @FXML
    private ShellRespVectorKeyController vectorKeyController;

    /**
     * stream键
     */
    @FXML
    private ShellRespStreamKeyController streamKeyController;

    /**
     * 坐标键
     */
    @FXML
    private ShellRespCoordinateKeyController coordinateKeyController;

    /**
     * 当前item
     */
    private ShellRespKeyTreeItem treeItem;

    /**
     * 键扩展信息
     */
    @FXML
    private ShellRespKeyExtraController keyExtraController;

    /**
     * 执行初始化
     *
     * @param treeItem 节点
     */
    public void init(ShellRespKeyTreeItem treeItem) {
        this.treeItem = treeItem;
        // 隐藏旧内容
        NodeGroupUtil.disappear(this.dataRoot, "key-data");
        // 处理具体业务
        if (treeItem instanceof ShellRespStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                this.hylogKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#hylogKey");
                NodeUtil.display(node);
            } else {
                this.stringKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#stringKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellRespJsonKeyTreeItem item1) {
            this.jsonKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#jsonKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellRespVectorKeyTreeItem item1) {
            this.vectorKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#vectorKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellRespZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                this.coordinateKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#coordinateKey");
                NodeUtil.display(node);
            } else {
                this.zsetKeyController.init(item1);
                Node node = this.dataRoot.getContent().lookup("#zsetKey");
                NodeUtil.display(node);
            }
        } else if (treeItem instanceof ShellRespHashKeyTreeItem item1) {
            this.hashKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#hashKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellRespListKeyTreeItem item1) {
            this.listKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#listKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellRespSetKeyTreeItem item1) {
            this.setKeyController.init(item1);
            Node node = this.dataRoot.getContent().lookup("#setKey");
            NodeUtil.display(node);
        } else if (treeItem instanceof ShellRespStreamKeyTreeItem item1) {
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
            String tips = ShellI18nHelper.respExpiredKeyDeleteConfirm(treeItem.key());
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
    private ShellRespKeyController<?> getKeyController() {
        if (this.treeItem instanceof ShellRespStringKeyTreeItem item1) {
            if (item1.isHyLog()) {
                return this.hylogKeyController;
            }
            return this.stringKeyController;
        }
        if (this.treeItem instanceof ShellRespJsonKeyTreeItem) {
            return this.jsonKeyController;
        }
        if (this.treeItem instanceof ShellRespVectorKeyTreeItem) {
            return this.vectorKeyController;
        }
        if (this.treeItem instanceof ShellRespZSetKeyTreeItem item1) {
            if (item1.isCoordinateView()) {
                return this.zsetKeyController;
            }
            return this.coordinateKeyController;
        }
        if (this.treeItem instanceof ShellRespHashKeyTreeItem) {
            return this.hashKeyController;
        }
        if (this.treeItem instanceof ShellRespListKeyTreeItem) {
            return this.listKeyController;
        }
        if (this.treeItem instanceof ShellRespSetKeyTreeItem) {
            return this.setKeyController;
        }
        if (this.treeItem instanceof ShellRespStreamKeyTreeItem) {
            return this.streamKeyController;
        }
        return null;
    }

    /**
     * 重载键
     */
    public void reloadKey() {
        ShellRespKeyController<?> controller = this.getKeyController();
        if (controller != null) {
            controller.reloadKey();
        }
    }

    /**
     * 刷新ttl
     */
    public void flushTTL() {
        //        ShellRespKeyController<?> controller = this.getKeyController();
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
                this.vectorKeyController,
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
