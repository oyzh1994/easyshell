//package cn.oyzh.easyshell.polardb.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 包含条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class PolardbContainsCondition extends PolardbCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static PolardbContainsCondition INSTANCE = new PolardbContainsCondition();
//
//    /**
//     * 构造包含条件
//     */
//    public PolardbContainsCondition() {
//        super(I18nHelper.contains(), "LIKE");
//    }
//
//    /**
//     * 构造包含条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public PolardbContainsCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return  this.getValue() + " " + super.wrapValue("%" + condition + "%");
//        }
//        return null;
//    }
//}
