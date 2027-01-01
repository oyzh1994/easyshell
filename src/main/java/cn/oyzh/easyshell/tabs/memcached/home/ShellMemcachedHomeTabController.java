package cn.oyzh.easyshell.tabs.memcached.home;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedUtil;
import cn.oyzh.easyshell.tabs.memcached.ShellMemcachedTabPane;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.fxml.FXML;

/**
 * memcached主页标签页控制器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedHomeTabController extends RichTabController {

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 服务端版本
     */
    @FXML
    private FXLabel serverVersion;

    /**
     * 运行时长
     */
    @FXML
    private FXLabel uptime;

    /**
     * 当前连接数
     */
    @FXML
    private FXLabel currConnections;

    /**
     * 缓存项数量
     */
    @FXML
    private FXLabel currItems;

    /**
     * 内存使用
     */
    @FXML
    private FXLabel memory;

    /**
     * 命中与未命中
     */
    @FXML
    private FXLabel hitsMisses;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellMemcachedTabPane tabPane) {
                if (tabPane.getClient() != null) {
                    this.client = tabPane.getClient();
                    this.initInfo();
                } else {
                    tabPane.clientProperty().addListener((observable1, oldValue1, newValue1) -> {
                        if (newValue1 != null) {
                            this.client = newValue1;
                            this.initInfo();
                        }
                    });
                }
            }
        });
        super.flushTab();
    }

    /**
     * 初始化信息
     */
    private void initInfo() {
        ShellMemcachedClient client = this.client;
        if (client == null || !client.isConnected()) {
            return;
        }
        // 网络请求与界面更新分离，避免在FX线程阻塞
        BackgroundService.submit(() -> {
            try {
                if (!client.isConnected()) {
                    return;
                }
                ShellMemcachedInfo info = client.info();
                if (info == null) {
                    return;
                }
                FXUtil.runWait(() -> {
                    this.serverVersion.text(info.getVersion());
                    this.uptime.text(ShellMemcachedUtil.formatUptime(info.uptime()));
                    this.currConnections.text(String.valueOf(info.currConnections()));
                    this.currItems.text(String.valueOf(info.currItems()));
                    this.memory.text(ShellMemcachedUtil.formatSize(info.bytes()) + " / " + ShellMemcachedUtil.formatSize(info.limitMaxBytes()));
                    this.hitsMisses.text(info.getHits() + " / " + info.getMisses());
                });
            } catch (Exception ex) {
                JulLog.warn("memcached home tab init info error", ex);
            }
        });
    }
}
