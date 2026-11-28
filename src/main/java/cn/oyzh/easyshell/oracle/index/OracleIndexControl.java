package cn.oyzh.easyshell.oracle.index;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.column.OracleColumn;
import cn.oyzh.easyshell.fx.oracle.table.ShellOracleIndexFieldTextFiled;
import cn.oyzh.easyshell.fx.oracle.table.ShellOracleIndexMethodComboBox;
//import cn.oyzh.easyshell.fx.oracle.table.ShellOracleIndexTypeComboBox;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;

import java.util.ArrayList;
import java.util.List;

/**
 * Oracle索引组件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class OracleIndexControl extends OracleIndex {

    /**
     * 字段列表
     */
    private List<OracleColumn> columnList;

    /**
     * 设置字段列表
     *
     * @param columnList 字段列表
     */
    public void setColumnList(List<OracleColumn> columnList) {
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
    public ShellOracleIndexFieldTextFiled getColumnControl() {
        //List<OracleColumn> columnList = CacheHelper.get("oracle:columnList");
        if (this.columnList == null) {
            this.columnList = new ArrayList<>();
        }
        ShellOracleIndexFieldTextFiled textField = new ShellOracleIndexFieldTextFiled(this, this.columnList, this.getColumns());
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

    // 索引类型仅剩 NORMAL，索引方式由 methodControl 提供。
    // /**
    //  * 获取类型组件
    //  *
    //  * @return 类型组件
    //  */
    // public ShellOracleIndexTypeComboBox getTypeControl() {
    //     ShellOracleIndexTypeComboBox comboBox = new ShellOracleIndexTypeComboBox();
    //     comboBox.selectFirstIfNull(this.typeName());
    //     comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setType(newValue));
    //     TableViewUtil.rowOnCtrlS(comboBox);
    //     TableViewUtil.selectRowOnMouseClicked(comboBox);
    //     // 初始化数据
    //     this.setType(comboBox.getValue());
    //     return comboBox;
    // }

    /**
     * 获取方式组件
     *
     * @return 方式组件
     */
    public ShellOracleIndexMethodComboBox getMethodControl() {
        ShellOracleIndexMethodComboBox comboBox = new ShellOracleIndexMethodComboBox();
        comboBox.selectFirstIfNull(this.getMethod());
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setMethod(newValue));
        TableViewUtil.rowOnCtrlS(comboBox);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 根据索引构建组件
     *
     * @param index 索引
     * @return 组件
     */
    public static OracleIndexControl of(OracleIndex index) {
        OracleIndexControl control = new OracleIndexControl();
        control.copy(index);
        return control;
    }

    /**
     * 根据索引列表构建组件列表
     *
     * @param indices 索引列表
     * @return 组件列表
     */
    public static List<OracleIndexControl> of(List<OracleIndex> indices) {
        List<OracleIndexControl> controls = new ArrayList<>();
        for (OracleIndex index : indices) {
            controls.add(of(index));
        }
        return controls;
    }
}
