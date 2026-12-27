package cn.oyzh.easyshell.controller.etcdv3.node;

import cn.oyzh.common.Const;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.trees.etcdv3.ShellEtcdV3TreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.thread.RenderService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.Date;

/**
 * etcdv3 ttl设置业务（对齐redis的TTL设置交互：-1永不过期/无租约，0立即过期/删除键，大于0设置租约存活时间）
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcdv3/node/shellEtcdV3KeyTTL.fxml"
)
/**
 * Etcd V 3 Key TTL 控制器。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3KeyTTLController extends StageController {

    /**
     * 当前窗口显示时间
     */
    private Long showTime;

    /**
     * ttl
     */
    @FXML
    private NumberTextField ttl;

    /**
     * 到期预览
     */
    @FXML
    private FXLabel expirePreview;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 键
     */
    private String key;

    /**
     * 打开窗口时的TTL（用于重置）
     */
    private Long originalTtl;

    /**
     * 键树
     */
    private ShellEtcdV3TreeView treeView;

    /**
     * 设置TTL
     */
    @FXML
    private void ttlSetting() {
        Number ttlNumber = this.ttl.getValue();
        if (ttlNumber == null) {
            MessageBox.warn(ShellI18nHelper.etcdv3TtlInvalid(), this.getWindow());
            return;
        }
        long ttlValue = ttlNumber.longValue();
        if (this.client.getShellConnect().isReadonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        // 0表示立刻过期（删除键），与redis语义保持一致
        if (ttlValue == 0 && !MessageBox.confirm(ShellI18nHelper.etcdv3TtlExpireConfirm(), this.getWindow())) {
            return;
        }
        RenderService.submit(() -> {
            try {
                boolean deleted = false;
                ShellEtcdV3KV updated = null;
                if (ttlValue <= -1) {
                    // 永不过期：移除租约，保留原值
                    ShellEtcdV3KV kv = this.client.get(this.key);
                    if (kv == null) {
                        throw new ShellException(ShellI18nHelper.etcdv3KeyNotFound(this.key));
                    }
                    this.client.put(this.key, kv.getValue(), null);
                    updated = this.client.get(this.key);
                } else if (ttlValue == 0) {
                    // 立即过期：删除键
                    this.client.delete(this.key);
                    deleted = true;
                } else {
                    // 授予新租约并重新写入原值，旧租约不主动撤销，避免共享租约误删其他键
                    ShellEtcdV3KV kv = this.client.get(this.key);
                    if (kv == null) {
                        throw new ShellException(ShellI18nHelper.etcdv3KeyNotFound(this.key));
                    }
                    ShellEtcdV3Lease lease = this.client.grantLease(ttlValue);
                    this.client.put(this.key, kv.getValue(), lease.getId());
                    updated = this.client.get(this.key);
                }
                boolean finalDeleted = deleted;
                ShellEtcdV3KV finalKv = updated;
                FXUtil.runWait(() -> {
                    this.refreshView(finalDeleted, finalKv);
                    MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                    this.closeWindow();
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * TTL变更后刷新键树与已打开的键标签页
     *
     * @param deleted 键是否已删除
     * @param kv      最新键值信息
     */
    private void refreshView(boolean deleted, ShellEtcdV3KV kv) {
        if (this.treeView == null) {
            return;
        }
        if (deleted) {
            this.treeView.closeKeyTab(this.key);
            this.treeView.reloadAllAsync();
        } else {
            this.treeView.refreshKeyTtl(this.key);
            this.treeView.refreshKeyNode(this.key, kv);
        }
    }

    /**
     * 永久保存键（移除租约，取消过期）
     */
    @FXML
    private void persistKey() {
        this.ttl.setValue(-1L);
    }

    /**
     * 过期时间设为1天
     */
    @FXML
    private void expireAt1D() {
        this.ttl.setValue(24 * 3600);
    }

    /**
     * 过期时间设为1小时
     */
    @FXML
    private void expireAt1H() {
        this.ttl.setValue(3600);
    }

    /**
     * 过期时间设为1分钟
     */
    @FXML
    private void expireAt1M() {
        this.ttl.setValue(60);
    }

    /**
     * 过期时间追加1分钟
     */
    @FXML
    private void appendWith1M() {
        long ttl = this.ttl.getLongValue();
        if (ttl <= -1) {
            this.expireAt1M();
        } else {
            this.ttl.setValue(ttl + 60);
        }
    }

    /**
     * 过期时间追加1小时
     */
    @FXML
    private void appendWith1H() {
        long ttl = this.ttl.getLongValue();
        if (ttl <= -1) {
            this.expireAt1H();
        } else {
            this.ttl.setValue(ttl + 3600);
        }
    }

    /**
     * 过期时间追加1天
     */
    @FXML
    private void appendWith1D() {
        long ttl = this.ttl.getLongValue();
        if (ttl <= -1) {
            this.expireAt1D();
        } else {
            this.ttl.setValue(ttl + 24 * 3600);
        }
    }

    /**
     * 重置TTL为打开窗口时的值
     */
    @FXML
    private void resetTTL() {
        this.ttl.setValue(this.originalTtl == null ? -1L : this.originalTtl);
    }

    @Override
    protected void bindListeners() {
        this.ttl.addTextChangeListener((observable, oldValue, newValue) -> {
            long ttl = this.ttl.getLongValue();
            if (ttl <= -1) {
                this.expirePreview.setText(I18nHelper.neverExpire());
            } else {
                this.expirePreview.setText(Const.DATE_TIME_FORMAT.format(new Date(this.showTime + ttl * 1000)));
            }
        });
        super.bindListeners();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.showTime = System.currentTimeMillis();
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        this.client = this.getProp("client");
        this.key = this.getProp("key");
        this.treeView = this.getProp("treeView");
        Long ttl = this.getProp("ttl");
        this.originalTtl = ttl;
        if (ttl == null || ttl <= -1) {
            this.ttl.setValue(-1);
            this.expirePreview.setText(I18nHelper.neverExpire());
        } else {
            this.ttl.setValue(ttl);
            this.expirePreview.setText(Const.DATE_TIME_FORMAT.format(new Date(System.currentTimeMillis() + ttl * 1000)));
        }
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.etcdv3KeyTtlUpdateTitle();
    }
}