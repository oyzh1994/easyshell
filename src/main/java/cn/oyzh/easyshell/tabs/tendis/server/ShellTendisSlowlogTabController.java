package cn.oyzh.easyshell.tabs.tendis.server;

import cn.oyzh.easyshell.dto.tendis.ShellTendisSlowlogItem;
import cn.oyzh.easyshell.tendis.ShellTendisClient;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;
import redis.clients.jedis.resps.Slowlog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * redis慢查日志tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisSlowlogTabController extends SubTabController {

    /**
     * redis客户端
     */
    private ShellTendisClient client;

    /**
     * 获取redis客户端
     *
     * @return redis客户端
     */
    public ShellTendisClient getClient() {
        return client;
    }

    /**
     * 表格组件
     */
    @FXML
    private FXTableView<ShellTendisSlowlogItem> listTable;

    /**
     * 执行初始化
     *
     * @param client redis客户端
     */
    public void init(ShellTendisClient client) {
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
        List<ShellTendisSlowlogItem> items = new ArrayList<>(list.size());
        for (Slowlog slowlog : list) {
            ShellTendisSlowlogItem item = ShellTendisSlowlogItem.from(slowlog);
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
