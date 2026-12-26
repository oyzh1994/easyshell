package cn.oyzh.easyshell.tabs.etcdv3.home;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Header;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.tabs.etcdv3.ShellEtcdV3TabPane;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.thread.BackgroundService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.fxml.FXML;

/**
 * etcdv3主页标签页控制器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3HomeTabController extends RichTabController {

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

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
            if (newValue instanceof ShellEtcdV3TabPane tabPane) {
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
        ShellEtcdV3Client client = this.client;
        if (client == null || !client.isConnected()) {
            return;
        }
        // 网络请求与界面更新分离，避免在FX线程阻塞
        BackgroundService.submit(() -> {
            try {
                if (!client.isConnected()) {
                    return;
                }
                ShellEtcdV3Version version = client.version();
                ShellEtcdV3Status status = client.status();
                ShellEtcdV3Header header = status == null ? null : status.getHeader();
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
                JulLog.warn("etcdv3 home tab init info error", ex);
            }
        });
    }
}