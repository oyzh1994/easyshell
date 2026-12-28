package cn.oyzh.easyshell.tabs.etcd.home;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.tabs.etcd.ShellEtcdTabPane;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.fxml.FXML;

/**
 * etcd主页标签页控制器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdHomeTabController extends RichTabController {

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 服务端版本
     */
    @FXML
    private FXLabel serverVersion;

    /**
     * 集群版本
     */
    @FXML
    private FXLabel clusterVersion;

    /**
     * 集群id
     */
    @FXML
    private FXLabel clusterId;

    /**
     * 成员id
     */
    @FXML
    private FXLabel memberId;

    /**
     * 当前版本
     */
    @FXML
    private FXLabel revision;

    /**
     * 领导者
     */
    @FXML
    private FXLabel leader;

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.tabPaneProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue instanceof ShellEtcdTabPane tabPane) {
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
        ShellEtcdClient client = this.client;
        if (client == null || !client.isConnected()) {
            return;
        }
        // 网络请求与界面更新分离，避免在FX线程阻塞
        BackgroundService.submit(() -> {
            try {
                if (!client.isConnected()) {
                    return;
                }
                ShellEtcdVersion version = client.version();
                ShellEtcdStatus status = client.status();
                ShellEtcdHeader header = status == null ? null : status.getHeader();
                String serverVersion = version == null ? null : version.getServerVersion();
                String clusterVersion = version == null ? null : version.getClusterVersion();
                String clusterId = header == null ? null : header.getClusterId();
                String memberId = header == null ? null : header.getMemberId();
                String revision = header == null ? null : String.valueOf(header.getRevision());
                String leader = status == null ? null : status.getLeader();
                FXUtil.runWait(() -> {
                    this.serverVersion.text(serverVersion);
                    this.clusterVersion.text(clusterVersion);
                    this.clusterId.text(clusterId);
                    this.memberId.text(memberId);
                    this.revision.text(revision);
                    this.leader.text(leader);
                });
            } catch (Exception ex) {
                JulLog.warn("etcd home tab init info error", ex);
            }
        });
    }
}