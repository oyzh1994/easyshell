package cn.oyzh.easyshell.mysql.index;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.mysql.table.ShellMysqlIndexFieldTextFiled;
import cn.oyzh.easyshell.fx.mysql.table.ShellMysqlIndexMethodComboBox;
import cn.oyzh.easyshell.fx.mysql.table.ShellMysqlIndexTypeComboBox;
import cn.oyzh.easyshell.mysql.column.MysqlColumn;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * MySQL索引组件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlIndexControl extends MysqlIndex {

    /**
     * 字段列表
     */
    private List<MysqlColumn> columnList;

    /**
     * 设置字段列表
     *
     * @param columnList 字段列表
     */
    public void setColumnList(List<MysqlColumn> columnList) {
        this.columnList = columnList;
    }

    /**
     * 获取名称组件
     *
     * @return 名称组件
     */
    public ClearableTextField getNameControl() {
        ClearableTextField textField = new ClearableTextField();
        if (StringUtil.isEmpty(this.getName())) {
            this.setName(DBUtil.genIndexName());
        }
        textField.setText(this.getName());
        textField.setPromptText(I18nHelper.pleaseInputName());
        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setName(newValue));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 获取字段组件
     *
     * @return 字段组件
     */
    public ShellMysqlIndexFieldTextFiled getColumnControl() {
        //List<MysqlColumn> columnList = CacheHelper.get("mysql:columnList");
        if (this.columnList == null) {
            this.columnList = new ArrayList<>();
        }
        ShellMysqlIndexFieldTextFiled textField = new ShellMysqlIndexFieldTextFiled(this, this.columnList, this.getColumns());
        textField.setFlexWidth("100% - 12");
        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setColumns(textField.getColumns()));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 获取唯一组件
     *
     * @return 唯一组件
     */
    public FXCheckBox getUniqueControl() {
        FXCheckBox checkBox = new FXCheckBox();
        checkBox.setSelected(this.isUnique());
        checkBox.selectedChanged((observable, oldValue, newValue) -> this.setUnique(newValue));
        TableViewUtil.rowOnCtrlS(checkBox);
        TableViewUtil.selectRowOnMouseClicked(checkBox);
        return checkBox;
    }

    /**
     * 获取类型组件
     *
     * @return 类型组件
     */
    public ShellMysqlIndexTypeComboBox getTypeControl() {
        ShellMysqlIndexTypeComboBox comboBox = new ShellMysqlIndexTypeComboBox();
        comboBox.selectFirstIfNull(this.typeName());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setType(newValue));
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        // 初始化数据
        this.setType(comboBox.getValue());
        return comboBox;
    }

    /**
     * 获取方式组件
     *
     * @return 方式组件
     */
    public ShellMysqlIndexMethodComboBox getMethodControl() {
        ShellMysqlIndexMethodComboBox comboBox = new ShellMysqlIndexMethodComboBox();
        comboBox.selectFirstIfNull(this.getMethod());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setMethod(newValue));
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取注释组件
     *
     * @return 注释组件
     */
    public ClearableTextField getCommentControl() {
        ClearableTextField textField = new ClearableTextField();
        textField.setFlexWidth("100% - 12");
        textField.setPromptText(I18nHelper.pleaseInputComment());
        textField.setText(this.getComment());
        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setComment(newValue));
        TableViewUtil.rowOnCtrlS(textField);
        TableViewUtil.selectRowOnMouseClicked(textField);
        return textField;
    }

    /**
     * 根据索引构建组件
     *
     * @param index 索引
     * @return 组件
     */
    public static MysqlIndexControl of(MysqlIndex index) {
        MysqlIndexControl control = new MysqlIndexControl();
        control.copy(index);
        return control;
    }

    /**
     * 根据索引列表构建组件列表
     *
     * @param indices 索引列表
     * @return 组件列表
     */
    public static List<MysqlIndexControl> of(List<MysqlIndex> indices) {
        List<MysqlIndexControl> controls = new ArrayList<>();
        for (MysqlIndex index : indices) {
            controls.add(of(index));
        }
        return controls;
    }
}
