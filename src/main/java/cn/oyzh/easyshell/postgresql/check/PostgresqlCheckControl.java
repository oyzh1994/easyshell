// 该类已停用：控件入口已上提到模型基类，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//package cn.oyzh.easyshell.postgresql.check;
//
//import cn.oyzh.easyshell.db.ShellDBCheckControlHelper;
//import cn.oyzh.fx.plus.field.text.gui.ClearableTextField;
//
//import java.util.List;
//
///**
// * PostgreSQL数据库检查约束编辑控件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class PostgresqlCheckControl extends PostgresqlCheck {
//
//    /**
//     * 创建名称编辑控件
//     *
//     * @return 名称编辑控件
//     */
//    public ClearableTextField getNameControl() {
//        return ShellDBCheckControlHelper.nameControl(this);
//    }
//
//    /**
//     * 创建子语句编辑控件
//     *
//     * @return 子语句编辑控件
//     */
//    public ClearableTextField getClauseControl() {
//        return ShellDBCheckControlHelper.clauseControl(this);
//    }
//
//    /**
//     * 将检查约束转换为检查约束编辑控件
//     *
//     * @param check 检查约束
//     * @return 检查约束编辑控件
//     */
//    public static PostgresqlCheckControl of(PostgresqlCheck check) {
//        return ShellDBCheckControlHelper.of(check, PostgresqlCheckControl::new);
//    }
//
//    /**
//     * 将检查约束列表转换为检查约束编辑控件列表
//     *
//     * @param checks 检查约束列表
//     * @return 检查约束编辑控件列表
//     */
//    public static List<PostgresqlCheckControl> of(List<PostgresqlCheck> checks) {
//        return ShellDBCheckControlHelper.of(checks, PostgresqlCheckControl::new);
//    }
//}
//
