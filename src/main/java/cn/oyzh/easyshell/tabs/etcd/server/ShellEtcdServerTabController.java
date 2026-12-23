package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMemberItem;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.label.SystemLabel;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd服务端标签页控制器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdServerTabController extends RichTabController {

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 服务端版本
     */
    @FXML
    private SystemLabel version;

    /**
     * 集群版本
     */
    @FXML
    private SystemLabel clusterVersion;

    /**
     * 集群id
     */
    @FXML
    private SystemLabel clusterId;

    /**
     * 成员id
     */
    @FXML
    private SystemLabel memberId;

    /**
     * 当前版本
     */
    @FXML
    private SystemLabel revision;

    /**
     * raft任期
     */
    @FXML
    private SystemLabel raftTerm;

    /**
     * raft索引
     */
    @FXML
    private SystemLabel raftIndex;

    /**
     * 已应用raft索引
     */
    @FXML
    private SystemLabel raftAppliedIndex;

    /**
     * 领导者
     */
    @FXML
    private SystemLabel leader;

    /**
     * 是否学习者
     */
    @FXML
    private SystemLabel learner;

    /**
     * 数据库大小
     */
    @FXML
    private SystemLabel dbSize;

    /**
     * 数据库已用大小
     */
    @FXML
    private SystemLabel dbSizeInUse;

    /**
     * 认证状态
     */
    @FXML
    private SystemLabel authStatus;

    /**
     * 告警数量
     */
    @FXML
    private SystemLabel alarms;

    /**
     * 集群成员表格
     */
    @FXML
    private FXTableView<ShellEtcdMemberItem> memberTable;

    /**
     * 初始化
     *
     * @param client etcd客户端
     */
    public void init(ShellEtcdClient client) {
        this.client = client;
        this.refresh();
    }

    /**
     * 刷新服务端信息
     */
    @FXML
    private void refresh() {
        if (this.client == null || !this.client.isConnected()) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellEtcdVersion versionInfo = this.client.version();
                ShellEtcdStatus status = this.client.status();
                List<ShellEtcdMember> members = this.client.members();
                boolean authEnabled = false;
                try {
                    authEnabled = this.client.authEnabled();
                } catch (Exception ex) {
                    JulLog.warn("etcd auth status error", ex);
                }
                int alarmCount = 0;
                try {
                    alarmCount = this.client.alarms().size();
                } catch (Exception ex) {
                    JulLog.warn("etcd alarms error", ex);
                }
                boolean finalAuthEnabled = authEnabled;
                int finalAlarmCount = alarmCount;
                FXUtil.runWait(() -> this.applyData(versionInfo, status, members, finalAuthEnabled, finalAlarmCount));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 应用服务端信息到界面
     *
     * @param versionInfo  版本信息
     * @param status       端点状态
     * @param members      集群成员
     * @param authEnabled  认证是否启用
     * @param alarmCount   告警数量
     */
    private void applyData(ShellEtcdVersion versionInfo, ShellEtcdStatus status, List<ShellEtcdMember> members,
                           boolean authEnabled, int alarmCount) {
        ShellEtcdHeader header = status == null ? null : status.getHeader();
        String leaderId = status == null ? null : status.getLeader();
        this.version.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdServerVersion(),
                status == null ? null : status.getVersion()));
        this.clusterVersion.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdClusterVersion(),
                versionInfo == null ? null : versionInfo.getClusterVersion()));
        this.clusterId.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdClusterId(),
                header == null ? null : header.getClusterId()));
        this.memberId.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdMemberId(),
                header == null ? null : header.getMemberId()));
        this.revision.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdRevision(),
                header == null ? null : header.getRevision()));
        this.raftTerm.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdRaftTerm(),
                status == null ? null : status.getRaftTerm()));
        this.raftIndex.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdRaftIndex(),
                status == null ? null : status.getRaftIndex()));
        this.raftAppliedIndex.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdRaftAppliedIndex(),
                status == null ? null : status.getRaftAppliedIndex()));
        this.leader.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdLeader(), leaderId));
        this.learner.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdLearner(),
                status == null ? null : (status.isLearner() ? ShellI18nHelper.etcdYes() : ShellI18nHelper.etcdNo())));
        this.dbSize.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdDbSize(),
                status == null ? null : ShellEtcdUtil.formatSize(status.getDbSize())));
        this.dbSizeInUse.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdDbSizeInUse(),
                status == null ? null : ShellEtcdUtil.formatSize(status.getDbSizeInUse())));
        this.authStatus.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdAuthStatus(),
                authEnabled ? ShellI18nHelper.etcdEnabled() : ShellI18nHelper.etcdDisabled()));
        this.alarms.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdAlarms(), alarmCount));
        // 成员表格
        String yes = ShellI18nHelper.etcdYes();
        String no = ShellI18nHelper.etcdNo();
        List<ShellEtcdMemberItem> items = new ArrayList<>(members.size());
        for (ShellEtcdMember member : members) {
            ShellEtcdMemberItem item = new ShellEtcdMemberItem();
            item.setId(member.getId());
            item.setName(member.getName());
            item.setPeerUrls(String.join(", ", member.getPeerURLs()));
            item.setClientUrls(String.join(", ", member.getClientURLs()));
            item.setLearner(member.isLearner() ? yes : no);
            item.setLeader(member.isLeader(leaderId) ? yes : no);
            items.add(item);
        }
        this.memberTable.getItems().setAll(items);
    }
}