// 该类已停用：控件入口已上提到模型基类，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//package cn.oyzh.easyshell.postgresql.trigger;
//
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.easyshell.db.ShellDBTriggerControlHelper;
//import cn.oyzh.easyshell.fx.db.table.ShellDBTriggerPolicyComboBox;
//import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
//import cn.oyzh.fx.gui.text.field.ClearableTextField;
//
//import java.util.List;
//
///**
// * PostgreSQL触发器组件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class PostgresqlTriggerControl extends PostgresqlTrigger {
//
//    /**
//     * 创建名称编辑控件
//     *
//     * @return 名称编辑控件
//     */
//    public ClearableTextField getNameControl() {
//        return ShellDBTriggerControlHelper.nameControl(this);
//    }
//
//    /**
//     * 创建策略选择控件
//     *
//     * @return 策略选择控件
//     */
//    public ShellDBTriggerPolicyComboBox getPolicyControl() {
//        return ShellDBTriggerControlHelper.policyControl(new ShellDBTriggerPolicyComboBox(DBDialect.POSTGRESQL), this);
//    }
//
//    /**
//     * 创建定义编辑控件
//     *
//     * @return 定义编辑控件
//     */
//    public EditorEnlargeTextFiled getDefinitionControl() {
//        return ShellDBTriggerControlHelper.definitionControl(this);
//    }
//
//    /**
//     * 将触发器转换为触发器编辑控件
//     *
//     * @param trigger 触发器
//     * @return 触发器编辑控件
//     */
//    public static PostgresqlTriggerControl of(PostgresqlTrigger trigger) {
//        return ShellDBTriggerControlHelper.of(trigger, PostgresqlTriggerControl::new);
//    }
//
//    /**
//     * 将触发器列表转换为触发器编辑控件列表
//     *
//     * @param triggers 触发器列表
//     * @return 触发器编辑控件列表
//     */
//    public static List<PostgresqlTriggerControl> of(List<PostgresqlTrigger> triggers) {
//        return ShellDBTriggerControlHelper.of(triggers, PostgresqlTriggerControl::new);
//    }
//}
//