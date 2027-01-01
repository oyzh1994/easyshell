package cn.oyzh.easyshell.tabs.dragonfly.server;

import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyPubsubItem;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * dragonfly订阅发布tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyPubsubTabController extends SubTabController {

    /**
     * dragonfly客户端
     */
    private ShellDragonflyClient client;

    /**
     * 获取dragonfly客户端
     *
     * @return dragonfly客户端
     */
    public ShellDragonflyClient getClient() {
        return client;
    }

    /**
     * 表格组件
     */
    @FXML
    private FXTableView<ShellDragonflyPubsubItem> listTable;

    /**
     * 执行初始化
     *
     * @param client dragonfly客户端
     */
    public void init(ShellDragonflyClient client) {
        this.client = client;
        this.initPubsub();
    }

    // /**
    //  * 执行订阅
    //  */
    // @FXML
    // private void subscribe() {
    //     ShellDragonflyPubsubItem pubsubItem = this.listTable.getSelectedItem();
    //     if (pubsubItem != null) {
    //         pubsubItem.setClient(this.client);
    //         ShellEventUtil.dragonflyPubsubOpen(pubsubItem);
    //     }
    // }

    /**
     * 刷新
     */
    @FXML
    private void refresh() {
        this.initPubsub();
    }

    /**
     * 初始化订阅发布
     */
    private void initPubsub() {
        List<String> list = this.client.pubsubChannels("*");
        List<ShellDragonflyPubsubItem> items = new ArrayList<>(list.size());
        int index = 1;
        for (String l : list) {
            ShellDragonflyPubsubItem item = new ShellDragonflyPubsubItem();
            item.setIndex(index++);
            item.setChannel(l);
            items.add(item);
        }
        this.listTable.getItems().setAll(items);
    }

//    @Override
//    public void destroy() {
//        this.listTable.destroy();
//        super.destroy();
//    }
}
