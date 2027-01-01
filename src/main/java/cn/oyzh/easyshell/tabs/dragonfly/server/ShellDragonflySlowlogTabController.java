package cn.oyzh.easyshell.tabs.dragonfly.server;

import cn.oyzh.easyshell.dto.dragonfly.ShellDragonflySlowlogItem;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;
import redis.clients.jedis.resps.Slowlog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * dragonfly慢查日志tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflySlowlogTabController extends SubTabController {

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
    private FXTableView<ShellDragonflySlowlogItem> listTable;

    /**
     * 执行初始化
     *
     * @param client dragonfly客户端
     */
    public void init(ShellDragonflyClient client) {
        this.client = client;
        this.initSlowlog();
    }

    /**
     * 刷新
     */
    @FXML
    private void refresh() {
        this.initSlowlog();
    }

    /**
     * 初始化慢查日志
     */
    private void initSlowlog() {
        List<Slowlog> list = this.client.slowlogGet(1024);
        List<ShellDragonflySlowlogItem> items = new ArrayList<>(list.size());
        for (Slowlog slowlog : list) {
            ShellDragonflySlowlogItem item = ShellDragonflySlowlogItem.from(slowlog);
            items.add(item);
        }
        Collections.reverse(items);
        this.listTable.setItem(items);
    }

//    @Override
//    public void destroy() {
//        this.listTable.destroy();
//        super.destroy();
//    }
}
