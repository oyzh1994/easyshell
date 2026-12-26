package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorFormatTypeTextField;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.thread.RenderService;
import cn.oyzh.fx.plus.util.FXUtil;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

import java.nio.charset.StandardCharsets;

/**
 * etcdv3查询数据内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryDataTabController extends RichTabController {

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 键值
     */
    private ShellEtcdV3KV kv;

    /**
     * 键
     */
    private String key;

    /**
     * 当前键关联的租约id（null表示无租约）
     */
    private String leaseId;

    /**
     * 保存
     */
    @FXML
    private SVGGlyph save;

    /**
     * 撤销
     */
    @FXML
    private SVGGlyph undo;

    /**
     * 重做
     */
    @FXML
    private SVGGlyph redo;

    /**
     * 过滤
     */
    @FXML
    private HighlightTextField filter;

    /**
     * 数据
     */
    @FXML
    private ShellDataEditor data;

    /**
     * 格式
     */
    @FXML
    private EditorFormatTypeTextField format;

    /**
     * 初始化数据
     *
     * @param client etcdv3客户端
     * @param kv     键值
     */
    public void init(ShellEtcdV3Client client, ShellEtcdV3KV kv) {
        this.client = client;
        this.kv = kv;
        this.key = kv == null ? "" : kv.keyText();
        this.leaseId = kv != null && kv.hasLease() ? kv.getLease() : null;
        boolean readonly = !this.writable();
        // 显示检测后的数据
        EditorFormatType formatType = this.data.showDetectData(kv == null ? "" : kv.valueText());
        // 遗忘历史
        this.data.forgetHistory();
        // 选中格式
        this.format.selectObj(formatType);
        this.save.disable();
        this.undo.setDisable(true);
        this.redo.setDisable(true);
        if (readonly) {
            this.data.disable();
        }
        // 绑定监听器
        this.data.addTextChangeListener((observable, oldValue, newValue) -> {
            if (!readonly) {
                this.save.enable();
            }
        });
        this.data.undoableProperty().addListener((observable, oldValue, newValue) -> this.undo.setDisable(!newValue));
        this.data.redoableProperty().addListener((observable, oldValue, newValue) -> this.redo.setDisable(!newValue));
        this.data.highlightProperty().bind(this.filter.textProperty());
        this.data.highlightRegexProperty().bind(this.filter.regexPropery());
        this.data.highlightMacthCaseProperty().bind(this.filter.matchCasePropery());
        this.format.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue != null) {
                this.data.setFormatType(newValue);
            }
        });
    }

    /**
     * 是否可写
     *
     * @return 结果
     */
    private boolean writable() {
        return this.client != null && this.client.getShellConnect() != null && !this.client.getShellConnect().isReadonly();
    }

    /**
     * 保存数据
     */
    @FXML
    private void save() {
        if (!this.writable()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        if (this.client == null || this.key == null) {
            return;
        }
        this.save.disable();
        String data = this.data.getText();
        byte[] bytes = data == null ? new byte[0] : data.getBytes(StandardCharsets.UTF_8);
        String currentKey = this.key;
        String currentLeaseId = this.leaseId;
        RenderService.submit(() -> {
            try {
                this.client.put(currentKey, bytes, currentLeaseId);
                FXUtil.runLater(() -> this.save.disable());
            } catch (Exception ex) {
                FXUtil.runLater(() -> {
                    this.save.enable();
                    MessageBox.exception(ex, this.getWindow());
                });
            }
        });
    }

    /**
     * 撤销
     */
    @FXML
    private void undo() {
        this.data.undo();
        this.data.requestFocus();
    }

    /**
     * 重做
     */
    @FXML
    private void redo() {
        this.data.redo();
        this.data.requestFocus();
    }

    /**
     * 数据按键事件
     *
     * @param event 事件
     */
    @FXML
    private void onDataKeyPressed(KeyEvent event) {
        if (KeyboardUtil.isCtrlS(event)) {
            this.save();
        }
    }
}