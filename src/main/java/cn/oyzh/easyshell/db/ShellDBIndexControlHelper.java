package cn.oyzh.easyshell.db;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 索引编辑控件公共构造器。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public class ShellDBIndexControlHelper {

    /**
     * 构造ShellDBIndexControlHelper实例
     */
    private ShellDBIndexControlHelper() {
    }

    /**
     * 构造名称编辑控件（名称为空时自动生成）。
     *
     * @param index 索引
     * @return 名称编辑控件
     */
    public static ClearableTextField nameControl(DBIndex index) {
        ClearableTextField textField = new ClearableTextField();
        if (StringUtil.isEmpty(index.getName())) {
            index.setName(DBUtil.genIndexName());
        }
        textField.setText(index.getName());
        textField.setPromptText(I18nHelper.pleaseInputName());
        textField.addTextChangeListener((observable, oldValue, newValue) -> index.setName(newValue));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造字段选择控件。
     *
     * @param index      索引
     * @param columnList 候选字段列表
     * @return 字段选择控件
     */
    public static ShellDBIndexFieldTextFiled columnControl(DBIndex index, List<? extends DBColumn> columnList) {
        List<? extends DBColumn> columns = columnList == null ? new ArrayList<>() : columnList;
        ShellDBIndexFieldTextFiled textField = new ShellDBIndexFieldTextFiled(index, columns, index.getColumns());
        textField.setFlexWidth("100% - 12");
        textField.addTextChangeListener((observable, oldValue, newValue) -> index.setColumns(textField.getColumns()));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造唯一选择控件。
     *
     * @param index 索引
     * @return 唯一选择控件
     */
    public static FXCheckBox uniqueControl(DBIndex index) {
        return uniqueControl(index, false);
    }

    /**
     * 构造唯一选择控件。
     *
     * @param index       索引
     * @param markChanged 编辑后是否标记为已变更
     * @return 唯一选择控件
     */
    public static FXCheckBox uniqueControl(DBIndex index, boolean markChanged) {
        FXCheckBox checkBox = new FXCheckBox();
        checkBox.setSelected(index.isUnique());
        checkBox.selectedChanged((observable, oldValue, newValue) -> {
            index.setUnique(newValue);
            if (markChanged) {
                index.setChanged(true);
            }
        });
        TableViewUtil.rowOnCtrlS(checkBox);
        TableViewUtil.selectRowOnMouseClicked(checkBox);
        return checkBox;
    }

    /**
     * 构造定义编辑控件。
     *
     * @param index       索引
     * @param markChanged 编辑后是否标记为已变更
     * @return 定义编辑控件
     */
    public static EditorEnlargeTextFiled definitionControl(DBIndex index, boolean markChanged) {
        EditorEnlargeTextFiled textField = new EditorEnlargeTextFiled();
        textField.setFormatType(EditorFormatType.SQL);
        textField.setPromptText(I18nHelper.pleaseInputContent());
        textField.setText(index.getDefinition());
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            index.setDefinition(newValue);
            if (markChanged) {
                index.setChanged(true);
            }
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造注释编辑控件。
     *
     * @param comment 注释
     * @param setter  注释设置器
     * @return 注释编辑控件
     */
    public static ClearableTextField commentControl(String comment, Consumer<String> setter) {
        ClearableTextField textField = new ClearableTextField();
        textField.setFlexWidth("100% - 12");
        textField.setPromptText(I18nHelper.pleaseInputComment());
        textField.setText(comment);
        textField.addTextChangeListener((observable, oldValue, newValue) -> setter.accept(newValue));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造索引条件编辑控件。
     *
     * @param index       索引
     * @param markChanged 编辑后是否标记为已变更
     * @return 条件编辑控件
     */
    public static ClearableTextField whereControl(DBIndex index, boolean markChanged) {
        ClearableTextField textField = new ClearableTextField();
        textField.setFlexWidth("100% - 12");
        textField.setPromptText(I18nHelper.pleaseInputContent());
        textField.setText(index.getWhere());
        textField.addTextChangeListener((observable, oldValue, newValue) -> {
            index.setWhere(newValue);
            if (markChanged) {
                index.setChanged(true);
            }
        });
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 构造方式选择控件。
     *
     * @param comboBox 方言提供的方式下拉框
     * @param index    索引
     * @param <C>      下拉框类型
     * @return 方式选择控件
     */
    public static <C extends FXComboBox<String>> C methodControl(C comboBox, DBIndex index) {
        comboBox.selectFirstIfNull(index.getMethod());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> index.setMethod(newValue));
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 构造类型选择控件。
     *
     * @param comboBox 方言提供的类型下拉框
     * @param index    索引
     * @param <C>      下拉框类型
     * @return 类型选择控件
     */
    public static <C extends FXComboBox<String>> C typeControl(C comboBox, DBIndex index) {
        comboBox.selectFirstIfNull(index.typeName());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> index.setType(newValue));
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        // 初始化数据
        index.setType(comboBox.getValue());
        return comboBox;
    }

    /**
     * 将索引转换为索引编辑控件。
     *
     * @param index   索引
     * @param creator 控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 索引编辑控件
     */
    public static <M extends DBIndex, C extends DBIndex & ObjectCopier<M>> C of(M index, Supplier<C> creator) {
        C control = creator.get();
        control.copy(index);
        return control;
    }

    /**
     * 将索引列表转换为索引编辑控件列表。
     *
     * @param indices 索引列表
     * @param creator 控件创建器
     * @param <M> 泛型类型
     * @param <C> 泛型类型
     * @return 索引编辑控件列表
     */
    public static <M extends DBIndex, C extends DBIndex & ObjectCopier<M>> List<C> of(List<M> indices, Supplier<C> creator) {
        List<C> controls = new ArrayList<>();
        if (indices != null) {
            for (M index : indices) {
                controls.add(of(index, creator));
            }
        }
        return controls;
    }
}
