package cn.oyzh.easyshell.db.base;

import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexMethodComboBox;
import cn.oyzh.easyshell.fx.db.table.ShellDBIndexTypeComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.index.DBIndexBase;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;

import java.util.List;

/**
 * 索引模型公共基类
 * <p>
 * 索引设计页通过 FXML 的 {@code valueName} 反射调用模型实例的控件入口，
 * 因此控件方法必须落在模型上。此类把各方言重复的入口统一为转发到
 * {@link ShellDBIndexControlHelper} 的一行实现。
 * <p>
 * 方言差异通过钩子表达：索引类型、访问方式下拉框需要方言；H2、SQLite 的索引结构
 * 由创建定义语句表达，需覆写列控件与定义控件的默认行为。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public abstract class ShellDBIndexBase extends DBIndexBase {

    public ShellDBIndexBase(DBDialect dialect) {
        super(dialect);
    }

    /**
     * 候选字段列表
     */
    protected List<? extends DBColumn> columnList;

    /**
     * 设计页编辑后是否标记为已变更
     *
     * @return 是否标记
     */
    protected boolean designMarkChanged() {
        return false;
    }

    /**
     * 设置候选字段列表
     *
     * @param columnList 候选字段列表
     */
    public void setColumnList(List<? extends DBColumn> columnList) {
        this.columnList = columnList;
    }

    /**
     * 获取候选字段列表
     *
     * @return 候选字段列表
     */
    protected List<? extends DBColumn> columnList() {
        return this.columnList;
    }

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBIndexControlHelper.nameControl(this);
    }

    /**
     * 创建字段选择控件
     *
     * @return 字段选择控件
     */
    public ShellDBIndexFieldTextFiled getColumnControl() {
        return ShellDBIndexControlHelper.columnControl(this, this.columnList);
    }

    /**
     * 创建唯一选择控件
     *
     * @return 唯一选择控件
     */
    public FXCheckBox getUniqueControl() {
        return ShellDBIndexControlHelper.uniqueControl(this);
    }

    /**
     * 创建类型选择控件
     *
     * @return 类型选择控件
     */
    public ShellDBIndexTypeComboBox getTypeControl() {
        return ShellDBIndexControlHelper.typeControl(new ShellDBIndexTypeComboBox(this.getDialect()), this);
    }

    /**
     * 创建方式选择控件
     *
     * @return 方式选择控件
     */
    public ShellDBIndexMethodComboBox getMethodControl() {
        return ShellDBIndexControlHelper.methodControl(new ShellDBIndexMethodComboBox(this.getDialect()), this);
    }

    /**
     * 创建注释编辑控件
     *
     * @return 注释编辑控件
     */
    public ClearableTextField getCommentControl() {
        return ShellDBIndexControlHelper.commentControl(this.getComment(), this::setComment);
    }

    /**
     * 创建定义编辑控件
     *
     * @return 定义编辑控件
     */
    public EditorEnlargeTextFiled getDefinitionControl() {
        return ShellDBIndexControlHelper.definitionControl(this, this.designMarkChanged());
    }
}
