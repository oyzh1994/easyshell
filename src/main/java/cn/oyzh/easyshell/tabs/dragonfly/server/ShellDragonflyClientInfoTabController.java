package cn.oyzh.easyshell.tabs.dragonfly.server;

import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflyClientItem;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * dragonfly客户端信息tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyClientInfoTabController extends SubTabController {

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
    private FXTableView<ShellDragonflyClientItem> listTable;

    /**
     * 执行初始化
     *
     * @param client dragonfly客户端
     */
    public void init(ShellDragonflyClient client) {
        this.client = client;
        this.initClientList();
    }

    /**
     * 刷新
     */
    @FXML
    private void refresh() {
        this.initClientList();
    }

    /**
     * 初始化客户端信息
     */
    private void initClientList() {
        String list = this.client.clientList();
        AtomicInteger index = new AtomicInteger(1);
        List<ShellDragonflyClientItem> items = new ArrayList<>(24);
        list.lines().forEach(l -> {
            ShellDragonflyClientItem item = ShellDragonflyClientItem.from(l);
            item.setIndex(index.getAndIncrement());
            items.add(item);
        });
        this.listTable.getItems().setAll(items);
    }

//    @Override
//    public void destroy() {
//        this.listTable.destroy();
//        super.destroy();
//    }
}
