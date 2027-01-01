package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorFormatTypeTextField;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.thread.RenderService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

import java.nio.charset.StandardCharsets;

/**
 * memcached查询数据内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryDataTabController extends RichTabController {

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 键值
     */
    private ShellMemcachedValue value;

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
     * @param client memcached客户端
     * @param value  键值
     */
    public void init(ShellMemcachedClient client, ShellMemcachedValue value) {
        this.client = client;
        this.value = value;
        this.key = value == null ? "" : value.getKey();
        this.flagsValue = value == null ? 0 : value.getFlags();
        this.ttlValue = value == null ? null : value.getTtlSeconds();
        boolean readonly = !this.writable();
        // 显示检测后的数据
        EditorFormatType formatType = this.data.showDetectData(value == null ? "" : value.valueText());
        // 遗忘历史
        this.data.forgetHistory();
        // 选中格式
        this.format.selectObj(formatType);
        this.save.disable();
        this.undo.disable(true);
        this.redo.disable(true);
        if (readonly) {
            this.data.disable();
        }
        // 绑定监听器
        this.data.addTextChangeListener((observable, oldValue, newValue) -> {
            if (!readonly) {
                this.save.enable();
            }
        });
        this.data.undoableProperty().addListener((observable, oldValue, newValue) -> this.undo.disable(!newValue));
        this.data.redoableProperty().addListener((observable, oldValue, newValue) -> this.redo.disable(!newValue));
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
        String text = this.data.getText();
        byte[] bytes = text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
        String currentKey = this.key;
        int currentFlags = this.flagsValue;
        long remainingTtl = this.ttlValue == null ? 0 : this.ttlValue;
        int exptime = remainingTtl > 0 ? (int) Math.min(remainingTtl, Integer.MAX_VALUE) : 0;
        RenderService.submit(() -> {
            try {
                this.client.set(currentKey, bytes, currentFlags, exptime);
                FXUtil.runLater(() -> {
                    this.save.disable();
                    MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                });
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
