package cn.oyzh.easyshell.tabs.resp.server;

import cn.oyzh.easyshell.dto.resp.ShellRespPubsubItem;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * redis订阅发布tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespPubsubTabController extends SubTabController {

    /**
     * redis客户端
     */
    private ShellRespClient client;

    /**
     * 获取redis客户端
     *
     * @return redis客户端
     */
    public ShellRespClient getClient() {
        return client;
    }

    /**
     * 表格组件
     */
    @FXML
    private FXTableView<ShellRespPubsubItem> listTable;

    /**
     * 执行初始化
     *
     * @param client redis客户端
     */
    public void init(ShellRespClient client) {
        this.client = client;
        this.initPubsub();
    }

    // /**
    //  * 执行订阅
    //  */
    // @FXML
    // private void subscribe() {
    //     ShellRespPubsubItem pubsubItem = this.listTable.getSelectedItem();
    //     if (pubsubItem != null) {
    //         pubsubItem.setClient(this.client);
    //         ShellEventUtil.respPubsubOpen(pubsubItem);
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
        List<ShellRespPubsubItem> items = new ArrayList<>(list.size());
        int index = 1;
        for (String l : list) {
            ShellRespPubsubItem item = new ShellRespPubsubItem();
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
