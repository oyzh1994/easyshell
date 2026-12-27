package cn.oyzh.easyshell.tabs.zk.query;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.util.zk.ShellZKDataUtil;
import cn.oyzh.easyshell.zk.ShellZKClient;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorFormatTypeTextField;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import javafx.fxml.FXML;
import javafx.scene.input.KeyEvent;

/**
 * 查询数据
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKQueryDataTabController extends RichTabController {

    /**
     * zk路径
     */
    private String path;

    /**
     * zk客户端
     */
    private ShellZKClient zkClient;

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
     * @param path     节点路径
     * @param bytes    节点数据
     * @param zkClient zk客户端
     */
    public void init(String path, byte[] bytes, ShellZKClient zkClient) {
        this.path = path;
        this.zkClient = zkClient;
        // 处理数据
        byte[] bytes1 = bytes == null ? new byte[]{} : bytes;
        // 显示检测后的数据
        EditorFormatType formatType = this.data.showDetectData(new String(bytes1));
        // 遗忘历史
        this.data.forgetHistory();
        // 选中格式
        this.format.selectObj(formatType);
        // 绑定监听器
        this.data.addTextChangeListener((observable, oldValue, newValue) -> this.save.enable());
        this.data.undoableProperty().addListener((observable, oldValue, newValue) -> this.undo.setDisable(!newValue));
        this.data.redoableProperty().addListener((observable, oldValue, newValue) -> this.redo.setDisable(!newValue));
        this.data.highlightProperty().bind(this.filter.textProperty());
        this.data.highlightRegexProperty().bind(this.filter.regexPropery());
        this.data.highlightMacthCaseProperty().bind(this.filter.matchCasePropery());
    }

    /**
     * 保存数据
     */
    @FXML
    private void save() {
        try {
            this.save.disable();
            String data = this.data.getText();
            byte[] bytes = data == null ? null : data.getBytes();
            this.zkClient.setData(this.path, bytes);
            ShellZKDataUtil.addHistory(this.path, bytes, this.zkClient);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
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

//    @Override
//    public void destroy() {
//        this.data.destroy();
//        super.destroy();
//    }
}
