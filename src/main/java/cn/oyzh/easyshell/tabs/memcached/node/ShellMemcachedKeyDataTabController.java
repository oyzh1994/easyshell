package cn.oyzh.easyshell.tabs.memcached.node;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedUtil;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.memcached.ShellMemcachedViewFactory;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorFormatTypeTextField;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.thread.RenderService;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

import java.nio.charset.StandardCharsets;

/**
 * memcached键数据页签控制器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeyDataTabController extends SubTabController {

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 键树
     */
    private ShellMemcachedTreeView treeView;

    /**
     * 键
     */
    private String key;

    /**
     * 当前键标志位
     */
    private int flagsValue;

    /**
     * 当前键剩余存活时间（秒，-1表示永不过期，null表示未知）
     */
    private Long ttlValue;

    /**
     * 是否有未保存的数据
     */
    private boolean unsaved;

    /**
     * 当前键值原始字节
     */
    private byte[] rawValue;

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
     * 剩余存活时间
     */
    @FXML
    private FXLabel ttl;

    /**
     * 键值数据
     */
    @FXML
    private ShellDataEditor keyData;

    /**
     * 数据大小
     */
    @FXML
    private FXLabel dataSize;

    /**
     * 加载耗时
     */
    @FXML
    private FXLabel loadTime;

    /**
     * 标志位
     */
    @FXML
    private FXLabel flags;

    /**
     * CAS
     */
    @FXML
    private FXLabel cas;

    /**
     * 获取memcached客户端
     *
     * @return memcached客户端
     */
    public ShellMemcachedClient getClient() {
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
     * 获取当前键值原始字节
     *
     * @return 原始字节
     */
    public byte[] valueBytes() {
        return this.rawValue;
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
     * @param client   memcached客户端
     * @param key      键
     * @param treeView 键树
     */
    public void init(ShellMemcachedClient client, String key, ShellMemcachedTreeView treeView) {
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
    public void reloadData(boolean confirm) {
        if (confirm && this.unsaved && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                long start = System.currentTimeMillis();
                ShellMemcachedValue value = this.client.load(this.key);
                long cost = System.currentTimeMillis() - start;
                FXUtil.runWait(() -> this.applyData(value, cost));
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 应用键数据到界面
     *
     * @param value 键值信息
     * @param cost  加载耗时
     */
    private void applyData(ShellMemcachedValue value, long cost) {
        this.unsaved = false;
        this.rawValue = value == null ? null : value.getValue();
        boolean readonly = this.readonly();
        // 只读控制
        if (readonly) {
            this.keyData.disable();
        } else {
            this.keyData.enable();
        }
        this.flagsValue = value == null ? 0 : value.getFlags();
        this.ttlValue = value == null ? null : value.getTtlSeconds();
        this.flushTtl();
        if (value == null) {
            // 新键（不存在）
            this.keyData.text("");
            this.dataSave.disable(true);
            this.updateMeta(null);
        } else {
            // 展示数据
            EditorFormatType formatType = this.keyData.showDetectData(value.valueText());
            this.format.selectObj(formatType);
            this.dataSave.disable(true);
            this.updateMeta(value);
        }
        this.keyData.forgetHistory();
        this.dataUndo.disable();
        this.dataRedo.disable();
        // 初始化展示内容与格式时可能触发文本变化监听，这里重置未保存标记
        this.unsaved = false;
        this.flushDataSize();
        this.loadTime.text(cost >= 0 ? ShellI18nHelper.memcachedLoadTime(cost) : "");
        // 刷新hex视图
        ShellMemcachedKeyTabController parent = this.parent();
        if (parent != null) {
            parent.refreshHex();
        }
    }

    /**
     * 刷新TTL展示
     */
    private void flushTtl() {
        if (this.ttlValue == null) {
            this.ttl.text(ShellI18nHelper.memcachedKeyTtlUnknown());
        } else if (this.ttlValue < 0) {
            this.ttl.text(ShellI18nHelper.memcachedKeyTtlNever());
        } else {
            this.ttl.text(ShellI18nHelper.memcachedKeyTtlDisplay(ShellMemcachedUtil.formatTtl(this.ttlValue)));
        }
    }

    /**
     * 刷新TTL（不重新加载键值内容，避免覆盖未保存的编辑）
     */
    public void refreshTtl() {
        if (this.client == null || this.key == null) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellMemcachedValue value = this.client.load(this.key);
                if (value == null) {
                    FXUtil.runLater(() -> {
                        MessageBox.warn(ShellI18nHelper.memcachedKeyNotFound(this.key), this.getWindow());
                        if (this.parent() != null) {
                            this.parent().closeTab();
                        }
                    });
                    return;
                }
                FXUtil.runWait(() -> {
                    this.ttlValue = value.getTtlSeconds();
                    this.flagsValue = value.getFlags();
                    this.flushTtl();
                    this.updateMeta(value);
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 修改TTL
     */
    @FXML
    private void ttlUpdate() {
        if (this.readonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        if (this.client == null || this.key == null) {
            return;
        }
        StageAdapter adapter = ShellMemcachedViewFactory.ttlKey(this.client, this.key, this.ttlValue);
        if (adapter == null) {
            return;
        }
        Integer newTtl = adapter.getProp("ttl");
        if (newTtl == null) {
            return;
        }
        if (newTtl == 0) {
            // 键已被删除
            if (this.treeView != null) {
                this.treeView.reloadAllAsync();
            }
            if (this.parent() != null) {
                this.parent().closeTab();
            }
            return;
        }
        this.refreshTtl();
        if (this.treeView != null) {
            this.treeView.reloadAllAsync(this.key);
        }
    }

    /**
     * 更新元数据展示
     *
     * @param value 键值信息
     */
    private void updateMeta(ShellMemcachedValue value) {
        if (value == null) {
            this.flags.text(ShellI18nHelper.memcachedKeyFlags("—"));
            this.cas.text(ShellI18nHelper.memcachedKeyCas("—"));
            return;
        }
        this.flags.text(ShellI18nHelper.memcachedKeyFlags(value.getFlags()));
        String casText = value.hasCas() ? String.valueOf(value.getCas()) : "—";
        this.cas.text(ShellI18nHelper.memcachedKeyCas(casText));
    }

    /**
     * 刷新数据大小
     */
    private void flushDataSize() {
        String text = this.keyData.textProperty().getValue();
        int size = text == null ? 0 : text.getBytes(StandardCharsets.UTF_8).length;
        this.dataSize.text(ShellI18nHelper.memcachedDataSize(ShellMemcachedUtil.formatSize(size)));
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
        // 当前编辑内容
        String text = this.keyData.textProperty().getValue();
        byte[] value = text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
        // 保存值沿用当前标志位，TTL通过右键菜单或底部TTL展示修改
        final int currentFlags = this.flagsValue;
        long remainingTtl = this.ttlValue == null ? 0 : this.ttlValue;
        final int exptime = remainingTtl > 0 ? (int) Math.min(remainingTtl, Integer.MAX_VALUE) : 0;
        RenderService.submit(() -> {
            try {
                this.client.set(this.key, value, currentFlags, exptime);
                // 重新加载数据
                long start = System.currentTimeMillis();
                ShellMemcachedValue loaded = this.client.load(this.key);
                long cost = System.currentTimeMillis() - start;
                FXUtil.runWait(() -> this.applyData(loaded, cost));
                // 刷新键树
                if (this.treeView != null) {
                    this.treeView.reloadAll();
                    this.treeView.selectKey(this.key);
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
        if (!MessageBox.confirm(ShellI18nHelper.memcachedDeleteKeyConfirm(this.key), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                boolean deleted = this.client.delete(this.key);
                // 刷新键树
                if (this.treeView != null) {
                    this.treeView.reloadAll();
                }
                FXUtil.runLater(() -> {
                    if (deleted) {
                        MessageBox.okToast(ShellI18nHelper.memcachedDeletedKey(this.key), this.getWindow());
                        if (this.parent() != null) {
                            this.parent().closeTab();
                        }
                    } else {
                        MessageBox.warn(ShellI18nHelper.memcachedNotDeleted(this.key), this.getWindow());
                    }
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
    public ShellMemcachedKeyTabController parent() {
        return (ShellMemcachedKeyTabController) super.parent();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 撤销监听
        this.keyData.undoableProperty().addListener((observable, oldValue, newValue) -> this.dataUndo.disable(!newValue));
        // 重做监听
        this.keyData.redoableProperty().addListener((observable, oldValue, newValue) -> this.dataRedo.disable(!newValue));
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
