package cn.oyzh.easyshell.tabs.valkey.key;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.valkey.ShellValkeyKeyTTLUpdatedEvent;
import cn.oyzh.easyshell.event.valkey.ShellValkeyZSetReverseViewEvent;
import cn.oyzh.easyshell.trees.valkey.key.ShellValkeyKeyTreeItem;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * redis键标签页控制器
 *
 * @author oyzh
 * @since 2026-11-07
 */
public class ShellValkeyKeyTabController extends ParentTabController {

    /**
     * 键数据
     */
    @FXML
    private ShellValkeyKeyDataController keyDataController;

    /**
     * 键hex
     */
    @FXML
    private ShellValkeyKeyHexController keyHexController;

    /**
     * 键信息
     */
    @FXML
    private ShellValkeyKeyInfoController keyInfoController;

    /**
     * 当前键节点
     */
    private ShellValkeyKeyTreeItem item;

    /**
     * 初始化
     *
     * @param item 键节点
     */
    public void init(ShellValkeyKeyTreeItem item) {
        this.item = item;
        this.keyDataController.init(item);
        this.keyInfoController.init(item);
        this.keyHexController.init(item);
    }

    /**
     * 获取键节点
     *
     * @return 键节点
     */
    public ShellValkeyKeyTreeItem item() {
        return item;
    }

    /**
     * 重载键
     */
    public void reloadKey() {
        this.keyDataController.reloadKey();
    }

    /**
     * 刷新ttl
     */
    public void flushTTL() {
        this.keyDataController.flushTTL();
    }

    /**
     * ttl改变事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onTTLUpdate(ShellValkeyKeyTTLUpdatedEvent event) {
        if (this.item == null) {
            return;
        }
        if (event.data() != this.item.shellConnect()) {
            return;
        }
        if (event.getDbIndex() != this.item.dbIndex()) {
            return;
        }
        if (StringUtil.notEquals(this.item.key(), event.getKey())) {
            return;
        }
        this.flushTTL();
    }

    /**
     * 视图改变事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void onReverseView(ShellValkeyZSetReverseViewEvent event) {
        if (this.item == event.data()) {
            this.init(this.item);
        }
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(
                this.keyDataController,
                this.keyHexController,
                this.keyInfoController
        );
    }
}
