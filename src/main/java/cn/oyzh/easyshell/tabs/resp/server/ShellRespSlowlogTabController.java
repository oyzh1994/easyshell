package cn.oyzh.easyshell.tabs.resp.server;

import cn.oyzh.easyshell.dto.resp.ShellRespSlowlogItem;
import cn.oyzh.easyshell.resp.ShellRespClient;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import javafx.fxml.FXML;
import cn.oyzh.easyshell.resp.ShellRespSlowlog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * redis慢查日志tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespSlowlogTabController extends SubTabController {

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
    private FXTableView<ShellRespSlowlogItem> listTable;

    /**
     * 执行初始化
     *
     * @param client redis客户端
     */
    public void init(ShellRespClient client) {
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
        List<ShellRespSlowlog> list = this.client.slowlogGet(1024);
        List<ShellRespSlowlogItem> items = new ArrayList<>(list.size());
        for (ShellRespSlowlog slowlog : list) {
            ShellRespSlowlogItem item = ShellRespSlowlogItem.from(slowlog);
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
