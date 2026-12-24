//package cn.oyzh.easyshell.polardb.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 以指定值开头条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class PolardbStartWithCondition extends PolardbCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static PolardbStartWithCondition INSTANCE = new PolardbStartWithCondition();
//
//    /**
//     * 构造以指定值开头条件
//     */
//    public PolardbStartWithCondition() {
//        super(I18nHelper.startWith(), "LIKE");
//    }
//
//    /**
//     * 构造以指定值开头条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public PolardbStartWithCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return  this.getValue() + " " + super.wrapValue(condition + "%");
//        }
//        return null;
//    }
//}
