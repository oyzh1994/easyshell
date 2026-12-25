//package cn.oyzh.easyshell.greatsql.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 以指定值开头条件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class GreatsqlStartWithCondition extends GreatsqlCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static GreatsqlStartWithCondition INSTANCE = new GreatsqlStartWithCondition();
//
//    /**
//     * 构造以指定值开头条件
//     */
//    public GreatsqlStartWithCondition() {
//        super(I18nHelper.startWith(), "LIKE");
//    }
//
//    /**
//     * 构造以指定值开头条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public GreatsqlStartWithCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return this.getValue() + " " + super.wrapValue(condition + "%");
//        }
//        return null;
//    }
//}
