package cn.oyzh.easyshell.tabs.resp.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.resp.key.ShellRespKeyRow;
import cn.oyzh.easyshell.resp.key.ShellRespZSetValue;
import cn.oyzh.easyshell.trees.resp.key.ShellRespZSetKeyTreeItem;
import cn.oyzh.easyshell.util.resp.ShellRespViewFactory;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorFormatTypeTextField;
import cn.oyzh.fx.plus.gui.svg.label.ExpandListSVGLabel;
import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * zset键tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespZSetKeyController extends ShellRespRowKeyController<ShellRespZSetKeyTreeItem, ShellRespZSetValue.RespZSetRow> {

    /**
     * 数据撤销
     */
    @FXML
    private SVGGlyph dataUndo;

    /**
     * 数据重做
     */
    @FXML
    private SVGGlyph dataRedo;

    /**
     * redis数据保存按钮
     */
    @FXML
    private SVGGlyph saveNodeData;

    /**
     * 反转视图
     */
    @FXML
    private SVGGlyph reverseView;

    /**
     * 分数值
     */
    @FXML
    private DecimalTextField scoreVal;

    /**
     * 数据组件
     */
    @FXML
    private ShellDataEditor nodeData;

    /**
     * 格式
     */
    @FXML
    private EditorFormatTypeTextField format;

    /**
     * 展开列表面板
     */
    @FXML
    private ExpandListSVGLabel expandPane;

    /**
     * 忽略数据变化
     */
    private boolean ignoreDataChange = false;

    /**
     * 数据监听器
     */
    private final ChangeListener<String> dataListener = (observable, oldValue, newValue) -> {
        if (!this.ignoreDataChange && !Objects.equals(this.treeItem.rawData(), newValue)) {
            this.saveNodeData.enable();
            if (this.treeItem.unsavedValue() == null) {
                this.treeItem.data(this.treeItem.currentRow());
            }
            if (this.treeItem.unsavedValue() != null) {
                this.treeItem.unsavedValue().setValue(newValue);
            }
        }
    };

    /**
     * 分数监听器
     */
    private final ChangeListener<String> scoreValListener = (observable, oldValue, newValue) -> {
        Number value = this.scoreVal.getValue();
        ShellRespZSetValue.RespZSetRow row = this.treeItem.rawValue();
        if (!this.ignoreDataChange && row != null && !Objects.equals(row.getScore(), value.doubleValue())) {
            this.saveNodeData.enable();
            if (this.treeItem.unsavedValue() == null) {
                this.treeItem.data(this.treeItem.currentRow());
            }
            if (this.treeItem.unsavedValue() != null) {
                this.treeItem.unsavedValue().setScore(value.doubleValue());
            }
        }
    };

    @Override
    protected void initKey() {
        // 初始化表单
        this.initTable();
        // 显示首页
        this.firstPage();
        // 显示切换按钮
        this.reverseView.visible(this.isSupportCoordinate());
    }

    @Override
    protected List<ShellRespZSetValue.RespZSetRow> getRows() {
        List<ShellRespZSetValue.RespZSetRow> rows = this.treeItem.rows();
        String filterKW = this.filter.getText();
        if (StringUtil.isNotEmpty(filterKW)) {
            rows = rows.parallelStream()
                    .filter(r -> StringUtil.containsIgnoreCase(r.getValue(), filterKW) || StringUtil.containsIgnoreCase(String.valueOf(r.getScore()), filterKW))
                    .collect(Collectors.toList());
        }
        return rows;
    }

    @FXML
    @Override
    protected void addRow() {
        StageAdapter adapter = ShellRespViewFactory.zSetMemberAdd(this.treeItem);
        // 操作成功
        if (adapter != null && BooleanUtil.isTrue(adapter.getProp("result"))) {
            this.firstPage();
            // 刷新内存占用
            this.treeItem.flushMemoryUsage();
        }
    }

    @Override
    protected void initRow(ShellRespZSetValue.RespZSetRow row) {
        if (this.scoreVal == null) {
            return;
        }
        super.initRow(row);
        if (row == null) {
            this.scoreVal.clear();
        } else {
            this.scoreVal.setValue(row.getScore());
            this.treeItem.clearData();
        }
    }

    /**
     * 刷新行
     */
    @FXML
    private void reloadRow() {
        // 放弃保存
        if (this.treeItem.isDataUnsaved() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                // 刷新数据
                if (this.treeItem.reloadRow()) {
                    this.initRow(this.treeItem.currentRow());
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @FXML
    @Override
    protected void saveKeyValue() {
        if (this.treeItem.checkRowExists()) {
            MessageBox.warn(I18nHelper.dataAlreadyExists(), this.getWindow());
            return;
        }
        if (this.treeItem.isDataTooBig()) {
            MessageBox.warn(I18nHelper.dataTooLarge(), this.getWindow());
            return;
        }
        if (this.treeItem.isDataUnsaved()) {
            StageManager.showMask(this.getWindow(), () -> {
                try {
                    this.treeItem.saveKeyValue();
                    this.listTable.refresh();
                    this.saveNodeData.disable();
                    this.treeItem.flushMemoryUsage();
                } catch (Exception ex) {
                    JulLog.error("Exception caught", ex);
                    MessageBox.exception(ex, this.getWindow());
                }
            });
        }
    }

    @FXML
    @Override
    protected void copyRow() {
        if (this.treeItem.isSelectRow()) {
            String builder = ShellI18nHelper.label(I18nHelper.keyName(), this.treeItem.key()) + System.lineSeparator() +
                    ShellI18nHelper.label(I18nHelper.member(), this.treeItem.currentRow().getValue()) + System.lineSeparator() +
                    ShellI18nHelper.label(I18nHelper.score(), this.treeItem.currentRow().getScore());
            ClipboardUtil.setStringAndTip(builder);
        }
    }

    /**
     * 是否支持地理坐标
     *
     * @return 结果
     */
    private boolean isSupportCoordinate() {
        return this.treeItem.isSupportCoordinate();
    }

    /**
     * 反转视图
     */
    @FXML
    private void reverseView() {
        this.treeItem.reverseView();
    }

    /**
     * 数据撤销
     */
    @FXML
    private void dataUndo() {
        this.nodeData.undo();
        this.nodeData.requestFocus();
    }

    /**
     * 数据重做
     */
    @FXML
    private void dataRedo() {
        this.nodeData.redo();
        this.nodeData.requestFocus();
    }

    /**
     * 粘贴数据
     */
    @FXML
    private void pasteData() {
        this.nodeData.paste();
        this.nodeData.requestFocus();
    }

    /**
     * 清除数据
     */
    @FXML
    private void clearData() {
        this.nodeData.clear();
        this.nodeData.requestFocus();
    }

    @Override
    protected void firstShowData() {
        ShellRespZSetValue.RespZSetRow row = this.treeItem.data();
        if (row == null) {
            return;
        }
        // 数据太大
        if (this.treeItem.isDataTooBig()) {
            // 状态处理
            this.nodeData.clear();
            this.nodeData.disable();
            this.ignoreDataChange = true;
            NodeGroupUtil.disable(this.getTab(), "dataToBig");
            MessageBox.warn(I18nHelper.dataTooLarge(), this.getWindow());
            return;
        }
        // 状态处理
        this.nodeData.enable();
        this.ignoreDataChange = false;
        NodeGroupUtil.enable(this.getTab(), "dataToBig");
        EditorFormatType formatType = this.nodeData.showDetectData(row.getValue());
        this.format.select(formatType);
        this.nodeData.forgetHistory();
        this.saveNodeData.disable();
    }

    @FXML
    @Override
    protected void deleteRow() {
        if (!this.treeItem.isSelectRow()) {
            return;
        }
        ShellRespKeyRow row = this.treeItem.currentRow();
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteMember(row.getValue()), this.getWindow())) {
            return;
        }
        if (!this.treeItem.deleteRow()) {
            return;
        }
        // 移除
        if (this.listTable.getItemSize() > 1) {
            this.listTable.removeItem(row);
        } else {// 刷新
            this.firstPage();
        }
        // 刷新内存占用
        this.treeItem.flushMemoryUsage();
    }

    @Override
    protected void clearRow() {
        this.nodeData.clear();
        this.nodeData.disable();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 格式监听
        this.format.selectedItemChanged((observableValue, formatType, t1) -> {
            this.nodeData.setFormatType(t1);
        });
        // // 切换视图
        // this.reverseView.managedBindVisible();
        // 分数处理
        this.scoreVal.addTextChangeListener(this.scoreValListener);
        this.scoreVal.disableProperty().bind(this.nodeData.disabledProperty());
        this.scoreVal.editableProperty().bind(this.nodeData.editableProperty());
        // 键数据处理
        this.nodeData.addTextChangeListener(this.dataListener);
        this.nodeData.undoableProperty().addListener((observableValue, aBoolean, t1) -> this.dataUndo.disable(!t1));
        this.nodeData.redoableProperty().addListener((observableValue, aBoolean, t1) -> this.dataRedo.disable(!t1));
        // 操作绑定
        this.dataAction.disableProperty().bind(this.nodeData.disableProperty());
    }

    /**
     * 展开或收起成员列表
     */
    @FXML
    private void expendList() {
        if (this.expandPane.isCollapse()) {
            NodeGroupUtil.disappear(this.getTab(), "zset_list");
            this.nodeData.setFlexHeight("100% - 117");
            this.expandPane.expand();
        } else {
            NodeGroupUtil.display(this.getTab(), "zset_list");
            this.nodeData.setFlexHeight("100% - 399");
            this.expandPane.collapse();
        }
    }
}
