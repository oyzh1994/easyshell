package cn.oyzh.easyshell.tabs.etcd.node;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorFormatTypeTextField;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.thread.RenderService;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

import java.nio.charset.StandardCharsets;

/**
 * etcd键标签页控制器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdKeyTabController extends RichTabController {

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 键树
     */
    private ShellEtcdTreeView treeView;

    /**
     * 键
     */
    private String key;

    /**
     * 是否有未保存的数据
     */
    private boolean unsaved;

    /**
     * 格式
     */
    @FXML
    private EditorFormatTypeTextField format;

    /**
     * 保存按钮
     */
    @FXML
    private SVGGlyph dataSave;

    /**
     * 撤销按钮
     */
    @FXML
    private SVGGlyph dataUndo;

    /**
     * 重做按钮
     */
    @FXML
    private SVGGlyph dataRedo;

    /**
     * 租约存活时间（秒）
     */
    @FXML
    private FXTextField ttl;

    /**
     * 键值数据
     */
    @FXML
    private ShellDataEditor keyData;

    /**
     * 数据大小
     */
    @FXML
    private FXText dataSize;

    /**
     * 加载耗时
     */
    @FXML
    private FXText loadTime;

    /**
     * 创建版本
     */
    @FXML
    private FXLabel createRevision;

    /**
     * 修改版本
     */
    @FXML
    private FXLabel modRevision;

    /**
     * 版本号
     */
    @FXML
    private FXLabel version;

    /**
     * 租约id
     */
    @FXML
    private FXLabel lease;

    /**
     * 获取etcd客户端
     *
     * @return etcd客户端
     */
    public ShellEtcdClient getClient() {
        return client;
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String key() {
        return key;
    }

    /**
     * 是否有未保存的数据
     *
     * @return 结果
     */
    public boolean hasUnsavedData() {
        return this.unsaved;
    }

    /**
     * 是否只读模式
     *
     * @return 结果
     */
    private boolean readonly() {
        return this.client != null && this.client.getShellConnect().isReadonly();
    }

    /**
     * 初始化
     *
     * @param client   etcd客户端
     * @param key      键
     * @param treeView 键树
     */
    public void init(ShellEtcdClient client, String key, ShellEtcdTreeView treeView) {
        this.client = client;
        this.key = key;
        this.treeView = treeView;
        this.reloadData(false);
    }

    /**
     * 重新加载键数据
     *
     * @param confirm 是否确认放弃未保存数据
     */
    private void reloadData(boolean confirm) {
        if (confirm && this.unsaved && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                long start = System.currentTimeMillis();
                ShellEtcdKV kv = this.client.get(this.key);
                long cost = System.currentTimeMillis() - start;
                // 租约剩余存活时间
                long leaseTtl = -1;
                if (kv != null && kv.hasLease()) {
                    try {
                        ShellEtcdLease leaseInfo = this.client.timeToLive(kv.getLease(), false);
                        if (leaseInfo != null) {
                            leaseTtl = leaseInfo.getTtl();
                        }
                    } catch (Exception ex) {
                        JulLog.warn("etcd load lease ttl error", ex);
                    }
                }
                long finalLeaseTtl = leaseTtl;
                FXUtil.runWait(() -> this.applyData(kv, cost, finalLeaseTtl));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 应用键数据到界面
     *
     * @param kv       键值信息
     * @param cost     加载耗时
     * @param leaseTtl 租约剩余存活时间（小于0表示无租约）
     */
    private void applyData(ShellEtcdKV kv, long cost, long leaseTtl) {
        this.unsaved = false;
        boolean readonly = this.readonly();
        // 只读控制
        if (readonly) {
            this.keyData.disable();
            this.ttl.disable();
        } else {
            this.keyData.enable();
            this.ttl.enable();
        }
        // 租约时间
        if (leaseTtl > 0) {
            this.ttl.text(String.valueOf(leaseTtl));
        } else {
            this.ttl.text("");
        }
        if (kv == null) {
            // 新键（不存在）
            this.keyData.text("");
            this.dataSave.setDisable(readonly);
            this.updateMeta(null);
        } else {
            // 展示数据
            EditorFormatType formatType = this.keyData.showDetectData(kv.valueText());
            this.format.selectObj(formatType);
            this.dataSave.setDisable(true);
            this.updateMeta(kv);
        }
        this.keyData.forgetHistory();
        this.dataUndo.disable();
        this.dataRedo.disable();
        this.flushDataSize();
        this.loadTime.text(cost > 0 ? ShellI18nHelper.etcdLoadTime(cost) : "");
    }

    /**
     * 更新元数据展示
     *
     * @param kv 键值信息
     */
    private void updateMeta(ShellEtcdKV kv) {
        if (kv == null) {
            this.createRevision.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdCreateRevision(), "—"));
            this.modRevision.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdModRevision(), "—"));
            this.version.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdKeyVersion(), "—"));
            this.lease.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdKeyLease(), "—"));
            return;
        }
        this.createRevision.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdCreateRevision(), kv.getCreateRevision()));
        this.modRevision.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdModRevision(), kv.getModRevision()));
        this.version.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdKeyVersion(), kv.getVersion()));
        String leaseText = kv.hasLease() ? kv.getLease() : "—";
        this.lease.text(ShellI18nHelper.etcdMeta(ShellI18nHelper.etcdKeyLease(), leaseText));
    }

    /**
     * 刷新数据大小
     */
    private void flushDataSize() {
        String text = this.keyData.textProperty().getValue();
        int size = text == null ? 0 : text.getBytes(StandardCharsets.UTF_8).length;
        this.dataSize.text(ShellI18nHelper.etcdDataSize(size));
    }

    /**
     * 保存键
     */
    @FXML
    private void saveKey() {
        if (this.readonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        // 租约存活时间
        String ttlText = this.ttl.getTextTrim();
        long ttl = 0;
        if (StringUtil.isNotEmpty(ttlText)) {
            try {
                ttl = Long.parseLong(ttlText);
                if (ttl < 0) {
                    throw new NumberFormatException("negative ttl");
                }
            } catch (NumberFormatException ex) {
                MessageBox.warn(ShellI18nHelper.etcdTtlInvalid(), this.getWindow());
                return;
            }
        }
        final long finalTtl = ttl;
        // 当前编辑内容
        String text = this.keyData.textProperty().getValue();
        byte[] value = text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
        RenderService.submit(() -> {
            try {
                String leaseId = null;
                if (finalTtl > 0) {
                    ShellEtcdLease lease = this.client.grantLease(finalTtl);
                    leaseId = lease.getId();
                }
                this.client.put(this.key, value, leaseId);
                // 重新加载数据
                long start = System.currentTimeMillis();
                ShellEtcdKV kv = this.client.get(this.key);
                long cost = System.currentTimeMillis() - start;
                // 租约剩余存活时间
                long leaseTtl = -1;
                if (kv != null && kv.hasLease()) {
                    try {
                        ShellEtcdLease leaseInfo = this.client.timeToLive(kv.getLease(), false);
                        if (leaseInfo != null) {
                            leaseTtl = leaseInfo.getTtl();
                        }
                    } catch (Exception ex) {
                        JulLog.warn("etcd load lease ttl error", ex);
                    }
                }
                long finalLeaseTtl = leaseTtl;
                FXUtil.runWait(() -> this.applyData(kv, cost, finalLeaseTtl));
                // 刷新键树
                if (this.treeView != null) {
                    FXUtil.runWait(() -> {
                        this.treeView.reloadAll();
                        this.treeView.selectKey(this.key);
                    });
                }
                FXUtil.runLater(() -> MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow()));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 刷新键数据
     */
    @FXML
    private void reloadKey() {
        this.reloadData(true);
    }

    /**
     * 删除键
     */
    @FXML
    private void deleteKey() {
        if (this.readonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.etcdDeleteKeyConfirm(this.key), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                long deleted = this.client.delete(this.key);
                // 刷新键树
                if (this.treeView != null) {
                    FXUtil.runWait(() -> this.treeView.reloadAll());
                }
                FXUtil.runLater(() -> {
                    MessageBox.okToast(ShellI18nHelper.etcdDeletedKeys(deleted), this.getWindow());
                    this.closeTab();
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 复制键名
     */
    @FXML
    private void copyKey() {
        ClipboardUtil.setStringAndTip(this.key);
    }

    /**
     * 撤销
     */
    @FXML
    private void dataUndo() {
        this.keyData.undo();
        this.keyData.requestFocus();
    }

    /**
     * 重做
     */
    @FXML
    private void dataRedo() {
        this.keyData.redo();
        this.keyData.requestFocus();
    }

    /**
     * 粘贴数据
     */
    @FXML
    private void pasteData() {
        this.keyData.paste();
        this.keyData.requestFocus();
    }

    /**
     * 清空数据
     */
    @FXML
    private void clearData() {
        this.keyData.clear();
        this.keyData.requestFocus();
    }

    /**
     * 编辑器按键事件
     *
     * @param e 事件
     */
    @FXML
    private void onKeyDataKeyPressed(KeyEvent e) {
        // 保存键
        if (KeyboardUtil.isCtrlS(e)) {
            this.saveKey();
            e.consume();
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 撤销监听
        this.keyData.undoableProperty().addListener((observable, oldValue, newValue) -> this.dataUndo.setDisable(!newValue));
        // 重做监听
        this.keyData.redoableProperty().addListener((observable, oldValue, newValue) -> this.dataRedo.setDisable(!newValue));
        // 格式监听
        this.format.selectedItemChanged((observable, oldValue, newValue) -> {
            if (this.keyData == null || newValue == null) {
                return;
            }
            this.keyData.setFormatType(newValue);
        });
        // 数据变更监听
        this.keyData.addTextChangeListener((observable, oldValue, newValue) -> {
            if (this.keyData.isDisable()) {
                return;
            }
            this.unsaved = true;
            this.dataSave.enable();
            this.flushDataSize();
        });
    }
}