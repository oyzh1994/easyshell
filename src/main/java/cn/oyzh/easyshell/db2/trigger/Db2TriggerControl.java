package cn.oyzh.easyshell.db2.trigger;

import cn.oyzh.easyshell.db.ShellDBTriggerControlHelper;
import cn.oyzh.easyshell.fx.db2.table.ShellDb2TriggerPolicyComboBox;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.fx.gui.text.field.ClearableTextField;

import java.util.List;

/**
 * Db2触发器组件
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2TriggerControl extends Db2Trigger {

    /**
     * 创建名称编辑控件
     *
     * @return 名称编辑控件
     */
    public ClearableTextField getNameControl() {
        return ShellDBTriggerControlHelper.nameControl(this);
    }

    /**
     * 创建策略选择控件
     *
     * @return 策略选择控件
     */
    public ShellDb2TriggerPolicyComboBox getPolicyControl() {
        return ShellDBTriggerControlHelper.policyControl(new ShellDb2TriggerPolicyComboBox(), this);
    }

    /**
     * 创建定义编辑控件
     *
     * @return 定义编辑控件
     */
    public EditorEnlargeTextFiled getDefinitionControl() {
        return ShellDBTriggerControlHelper.definitionControl(this);
    }

    /**
     * 将触发器转换为触发器编辑控件
     *
     * @param trigger 触发器
     * @return 触发器编辑控件
     */
    public static Db2TriggerControl of(Db2Trigger trigger) {
        return ShellDBTriggerControlHelper.of(trigger, Db2TriggerControl::new);
    }

    /**
     * 将触发器列表转换为触发器编辑控件列表
     *
     * @param triggers 触发器列表
     * @return 触发器编辑控件列表
     */
    public static List<Db2TriggerControl> of(List<Db2Trigger> triggers) {
        return ShellDBTriggerControlHelper.of(triggers, Db2TriggerControl::new);
    }
}
