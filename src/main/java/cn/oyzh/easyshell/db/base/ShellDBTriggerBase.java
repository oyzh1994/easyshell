package cn.oyzh.easyshell.db.base;

import cn.oyzh.easyshell.db.ShellDBTriggerControlHelper;
import cn.oyzh.easyshell.fx.db.table.ShellDBTriggerPolicyComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.trigger.DBTriggerBase;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.fx.gui.text.field.ClearableTextField;

/**
 * 触发器模型公共基类
 * <p>
 * 触发器设计页通过 FXML 的 {@code valueName} 反射调用模型实例的控件入口，
 * 因此控件方法落在模型上。各方言重复的入口统一转发到
 * {@link ShellDBTriggerControlHelper}，方言只提供策略下拉框所需的方言标识。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public abstract class ShellDBTriggerBase extends DBTriggerBase {

    public ShellDBTriggerBase(DBDialect dialect) {
        super(dialect);
    }

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBTriggerControlHelper.nameControl(this);
    }

    /**
     * 创建触发策略选择控件
     *
     * @return 触发策略选择控件
     */
    public ShellDBTriggerPolicyComboBox getPolicyControl() {
        return ShellDBTriggerControlHelper.policyControl(new ShellDBTriggerPolicyComboBox(this.getDialect()), this);
    }

    /**
     * 创建定义编辑控件
     *
     * @return 定义编辑控件
     */
    public EditorEnlargeTextFiled getDefinitionControl() {
        return ShellDBTriggerControlHelper.definitionControl(this);
    }
}
