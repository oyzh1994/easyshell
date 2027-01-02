package cn.oyzh.easyshell.tabs.resp.key;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.ShellDataEditor;
import cn.oyzh.easyshell.resp.key.ShellRespVectorSetValue;
import cn.oyzh.easyshell.trees.resp.key.ShellRespVectorKeyTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.resp.ShellRespViewFactory;
import cn.oyzh.easyshell.util.resp.ShellRespVectorUtil;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.pane.FXSplitPane;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.label.ExpandListSVGLabel;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 向量集合键tab内容组件
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespVectorKeyController extends ShellRespRowKeyController<ShellRespVectorKeyTreeItem, ShellRespVectorSetValue.RespVectorRow> {

    /**
     * 成员保存按钮
     */
    @FXML
    private SVGGlyph saveMember;

    /**
     * 成员撤销
     */
    @FXML
    private SVGGlyph memberUndo;

    /**
     * 成员重做
     */
    @FXML
    private SVGGlyph memberRedo;

    /**
     * 成员操作栏
     */
    @FXML
    private FXHBox memberAction;

    /**
     * 成员编辑器
     */
    @FXML
    private ShellDataEditor memberField;

    /**
     * 向量撤销
     */
    @FXML
    private SVGGlyph dataUndo;

    /**
     * 向量重做
     */
    @FXML
    private SVGGlyph dataRedo;

    /**
     * 向量操作栏
     */
    @FXML
    private FXHBox dataAction;

    /**
     * 向量保存按钮
     */
    @FXML
    private SVGGlyph saveNodeData;

    /**
     * 向量编辑器
     */
    @FXML
    private ShellDataEditor nodeData;

    /**
     * 属性撤销
     */
    @FXML
    private SVGGlyph attributeUndo;

    /**
     * 属性重做
     */
    @FXML
    private SVGGlyph attributeRedo;

    /**
     * 属性操作栏
     */
    @FXML
    private FXHBox attributeAction;

    /**
     * 属性保存按钮
     */
    @FXML
    private SVGGlyph saveNodeValue;

    /**
     * 属性编辑器
     */
    @FXML
    private ShellDataEditor attributeData;

    /**
     * 分割面板
     */
    @FXML
    private FXSplitPane splitPane;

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
     * 成员监听器
     */
    private final ChangeListener<String> memberListener = (observable, oldValue, newValue) -> {
        ShellRespVectorSetValue.RespVectorRow row = this.treeItem.rawValue();
        if (!this.ignoreDataChange && row != null && !Objects.equals(row.getValue(), newValue)) {
            this.enableSave();
            this.ensureUnsaved();
            if (this.treeItem.unsavedValue() != null) {
                this.treeItem.unsavedValue().setValue(newValue);
            }
        }
    };

    /**
     * 向量监听器
     */
    private final ChangeListener<String> vectorListener = (observable, oldValue, newValue) -> {
        ShellRespVectorSetValue.RespVectorRow row = this.treeItem.rawValue();
        if (!this.ignoreDataChange && row != null && !Objects.equals(row.getVector(), newValue)) {
            this.enableSave();
            this.ensureUnsaved();
            if (this.treeItem.unsavedValue() != null) {
                this.treeItem.unsavedValue().setVector(newValue);
            }
        }
    };

    /**
     * 属性监听器
     */
    private final ChangeListener<String> attributesListener = (observable, oldValue, newValue) -> {
        ShellRespVectorSetValue.RespVectorRow row = this.treeItem.rawValue();
        String oldAttributes = row == null || row.getAttributes() == null ? "" : row.getAttributes();
        String newAttributes = newValue == null ? "" : newValue;
        if (!this.ignoreDataChange && row != null && !Objects.equals(oldAttributes, newAttributes)) {
            this.enableSave();
            this.ensureUnsaved();
            if (this.treeItem.unsavedValue() != null) {
                this.treeItem.unsavedValue().setAttributes(newAttributes);
            }
        }
    };

    /**
     * 启用保存按钮
     */
    private void enableSave() {
        if (this.saveNodeData != null) {
            this.saveNodeData.enable();
        }
    }

    /**
     * 禁用保存按钮
     */
    private void disableSave() {
        if (this.saveNodeData != null) {
            this.saveNodeData.disable();
        }
    }

    /**
     * 确保存在未保存的数据
     */
    private void ensureUnsaved() {
        if (this.treeItem.unsavedValue() == null) {
            this.treeItem.data(this.treeItem.currentRow());
        }
    }

    @Override
    protected void initKey() {
        this.initTable();
        this.firstPage();
    }

    @Override
    protected List<ShellRespVectorSetValue.RespVectorRow> getRows() {
        List<ShellRespVectorSetValue.RespVectorRow> rows = this.treeItem.rows();
        String filterKW = this.filter.getText();
        if (StringUtil.isNotEmpty(filterKW)) {
            rows = rows.parallelStream()
                    .filter(r -> StringUtil.containsIgnoreCase(r.getValue(), filterKW)
                            || StringUtil.containsIgnoreCase(r.getVector(), filterKW)
                            || StringUtil.containsIgnoreCase(r.getAttributes(), filterKW))
                    .collect(Collectors.toList());
        }
        return rows;
    }

    @Override
    protected void initRow(ShellRespVectorSetValue.RespVectorRow row) {
        if (this.memberField == null) {
            return;
        }
        super.initRow(row);
        this.ignoreDataChange = true;
        if (row == null) {
            this.memberField.clear();
            this.nodeData.clear();
            this.attributeData.clear();
            this.disableSave();
        } else {
            this.memberField.text(row.getValue() == null ? "" : row.getValue());
        }
    }

    @FXML
    @Override
    protected void addRow() {
        StageAdapter adapter = ShellRespViewFactory.vectorMemberAdd(this.treeItem);
        if (adapter != null && BooleanUtil.isTrue(adapter.getProp("result"))) {
            this.firstPage();
            this.treeItem.flushMemoryUsage();
        }
    }

    /**
     * 向量相似搜索
     */
    @FXML
    private void search() {
        ShellRespViewFactory.vectorSearch(this.treeItem);
    }

    /**
     * 刷新行
     */
    @FXML
    private void reloadRow() {
        if (this.treeItem.isDataUnsaved() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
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
        if (!this.treeItem.isSelectRow() || !this.treeItem.isDataUnsaved()) {
            return;
        }
        ShellRespVectorSetValue.RespVectorRow data = this.treeItem.data();
        if (data == null) {
            return;
        }
        if (StringUtil.isBlank(data.getValue())) {
            MessageBox.warn(I18nHelper.contentCanNotEmpty(), this.getWindow());
            return;
        }
        float[] vector = ShellRespVectorUtil.parseVector(data.getVector());
        if (vector == null) {
            MessageBox.warn(ShellI18nHelper.vectorInvalid(), this.getWindow());
            return;
        }
        Integer dimension = this.treeItem.dimension();
        if (dimension != null && dimension > 0 && vector.length != dimension) {
            MessageBox.warn(ShellI18nHelper.vectorDimMismatch(dimension, vector.length), this.getWindow());
            return;
        }
        if (this.treeItem.checkRowExists()) {
            MessageBox.warn(ShellI18nHelper.memberAlreadyExists(data.getValue()), this.getWindow());
            return;
        }
        if (this.treeItem.isDataTooBig()) {
            MessageBox.warn(I18nHelper.dataTooLarge(), this.getWindow());
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                this.treeItem.saveKeyValue();
                if (!this.treeItem.isDataUnsaved()) {
                    this.listTable.refresh();
                    this.disableSave();
                    this.treeItem.flushMemoryUsage();
                }
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    @FXML
    @Override
    protected void copyRow() {
        if (this.treeItem.isSelectRow()) {
            ShellRespVectorSetValue.RespVectorRow row = this.treeItem.currentRow();
            String builder = ShellI18nHelper.label(I18nHelper.keyName(), this.treeItem.key()) + System.lineSeparator() +
                    ShellI18nHelper.label(I18nHelper.member(), row.getValue()) + System.lineSeparator() +
                    ShellI18nHelper.label(ShellI18nHelper.vector(), row.getVector()) + System.lineSeparator() +
                    ShellI18nHelper.label(ShellI18nHelper.attributes(), row.getAttributes());
            ClipboardUtil.setStringAndTip(builder);
        }
    }

    @FXML
    @Override
    protected void deleteRow() {
        if (!this.treeItem.isSelectRow()) {
            return;
        }
        ShellRespVectorSetValue.RespVectorRow row = this.treeItem.currentRow();
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteMember(row.getValue()), this.getWindow())) {
            return;
        }
        if (!this.treeItem.deleteRow()) {
            return;
        }
        if (this.listTable.getItemSize() > 1) {
            this.listTable.removeItem(row);
        } else {
            this.firstPage();
        }
        this.treeItem.flushMemoryUsage();
    }

    @Override
    protected void clearRow() {
        if (this.memberField == null) {
            return;
        }
        this.ignoreDataChange = true;
        this.memberField.clear();
        this.nodeData.clear();
        this.attributeData.clear();
        this.disableSave();
    }

    @Override
    protected void firstShowData() {
        ShellRespVectorSetValue.RespVectorRow row = this.treeItem.data();
        if (row == null) {
            return;
        }
        if (this.treeItem.isDataTooBig()) {
            this.ignoreDataChange = true;
            this.memberField.clear();
            this.nodeData.clear();
            this.attributeData.clear();
            NodeGroupUtil.disable(this.getTab(), "vector_data");
            this.disableSave();
            MessageBox.warn(I18nHelper.dataTooLarge(), this.getWindow());
            return;
        }
        this.ignoreDataChange = true;
        this.memberField.text(row.getValue() == null ? "" : row.getValue());
        this.memberField.forgetHistory();
        this.nodeData.text(row.getVector() == null ? "" : row.getVector());
        this.nodeData.forgetHistory();
        this.attributeData.text(row.getAttributes() == null ? "" : row.getAttributes());
        this.attributeData.forgetHistory();
        NodeGroupUtil.enable(this.getTab(), "vector_data");
        this.disableSave();
        this.ignoreDataChange = false;
    }

    @FXML
    private void memberUndo() {
        this.memberField.undo();
        this.memberField.requestFocus();
    }

    @FXML
    private void memberRedo() {
        this.memberField.redo();
        this.memberField.requestFocus();
    }

    @FXML
    private void pasteMember() {
        this.memberField.paste();
        this.memberField.requestFocus();
    }

    @FXML
    private void clearMember() {
        this.memberField.clear();
        this.memberField.requestFocus();
    }

    @FXML
    private void dataUndo() {
        this.nodeData.undo();
        this.nodeData.requestFocus();
    }

    @FXML
    private void dataRedo() {
        this.nodeData.redo();
        this.nodeData.requestFocus();
    }

    @FXML
    private void pasteData() {
        this.nodeData.paste();
        this.nodeData.requestFocus();
    }

    @FXML
    private void clearData() {
        this.nodeData.clear();
        this.nodeData.requestFocus();
    }

    @FXML
    private void attributeUndo() {
        this.attributeData.undo();
        this.attributeData.requestFocus();
    }

    @FXML
    private void attributeRedo() {
        this.attributeData.redo();
        this.attributeData.requestFocus();
    }

    @FXML
    private void pasteAttribute() {
        this.attributeData.paste();
        this.attributeData.requestFocus();
    }

    @FXML
    private void clearAttribute() {
        this.attributeData.clear();
        this.attributeData.requestFocus();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.memberField.addTextChangeListener(this.memberListener);
        this.nodeData.addTextChangeListener(this.vectorListener);
        this.attributeData.addTextChangeListener(this.attributesListener);
        this.memberField.undoableProperty().addListener((observableValue, aBoolean, t1) -> this.memberUndo.disable(!t1));
        this.memberField.redoableProperty().addListener((observableValue, aBoolean, t1) -> this.memberRedo.disable(!t1));
        this.nodeData.undoableProperty().addListener((observableValue, aBoolean, t1) -> this.dataUndo.disable(!t1));
        this.nodeData.redoableProperty().addListener((observableValue, aBoolean, t1) -> this.dataRedo.disable(!t1));
        this.attributeData.undoableProperty().addListener((observableValue, aBoolean, t1) -> this.attributeUndo.disable(!t1));
        this.attributeData.redoableProperty().addListener((observableValue, aBoolean, t1) -> this.attributeRedo.disable(!t1));
        this.memberAction.disableProperty().bind(this.nodeData.disabledProperty());
        this.dataAction.disableProperty().bind(this.nodeData.disabledProperty());
        this.attributeAction.disableProperty().bind(this.nodeData.disabledProperty());
        // 保存按钮状态保持一致
        this.saveMember.disableProperty().bind(this.saveNodeData.disabledProperty());
        this.saveNodeValue.disableProperty().bind(this.saveNodeData.disabledProperty());
    }

    /**
     * 展开或收起成员列表
     */
    @FXML
    private void expendList() {
        if (this.expandPane.isCollapse()) {
            NodeGroupUtil.disappear(this.getTab(), "vector_list");
            this.splitPane.setFlexHeight("100% - 25");
            this.expandPane.expand();
        } else {
            NodeGroupUtil.display(this.getTab(), "vector_list");
            this.splitPane.setFlexHeight("100% - 310");
            this.expandPane.collapse();
        }
    }
}
