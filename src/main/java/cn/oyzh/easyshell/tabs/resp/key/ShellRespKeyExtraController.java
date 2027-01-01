package cn.oyzh.easyshell.tabs.resp.key;

import cn.oyzh.easyshell.trees.resp.key.ShellRespKeyTreeItem;
import cn.oyzh.easyshell.util.resp.ShellRespViewFactory;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import javafx.fxml.FXML;

/**
 * redis键额外信息组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespKeyExtraController extends SubTabController {

    /**
     * ttl组件
     */
    @FXML
    private FXLabel ttl;

    /**
     * 加载耗时
     */
    @FXML
    private FXLabel loadTime;

    /**
     * 内存占用
     */
    @FXML
    private FXLabel memoryUsage;

    /**
     * redis键节点
     */
    private ShellRespKeyTreeItem treeItem;

    /**
     * 初始化组件
     *
     * @param treeItem redis树键
     */
    public void init(ShellRespKeyTreeItem treeItem) {
        this.treeItem = treeItem;
        this.memoryUsage.textProperty().bind(this.treeItem.memoryUsageInfoProperty());
        this.flushTTL();
        this.treeItem.flushMemoryUsage();
//        this.flushMemoryUsage();
        this.loadTime.text(ShellI18nHelper.queryTime(this.treeItem.loadTime()));
    }

    /**
     * 刷新ttl
     */
    public void flushTTL() {
        this.ttl.text("TTL : " + this.treeItem.ttl());
    }

//    /**
//     * 刷新内存占用信息
//     */
//    public void flushMemoryUsage() {
//        this.memoryUsage.text(I18nHelper.size() + " : " + this.treeItem.memoryUsageInfo());
//    }

    /**
     * ttl设置
     */
    @FXML
    protected void ttlUpdate() {
        ShellRespViewFactory.ttlKey(this.treeItem);
    }
}
