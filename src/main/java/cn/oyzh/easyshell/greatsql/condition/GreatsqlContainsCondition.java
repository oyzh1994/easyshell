//package cn.oyzh.easyshell.greatsql.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 包含条件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class GreatsqlContainsCondition extends GreatsqlCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static GreatsqlContainsCondition INSTANCE = new GreatsqlContainsCondition();
//
//    /**
//     * 构造包含条件
//     */
//    public GreatsqlContainsCondition() {
//        super(I18nHelper.contains(), "LIKE");
//    }
//
//    /**
//     * 构造包含条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public GreatsqlContainsCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return this.getValue() + " " + super.wrapValue("%" + condition + "%");
//        }
//        return null;
//    }
//}
