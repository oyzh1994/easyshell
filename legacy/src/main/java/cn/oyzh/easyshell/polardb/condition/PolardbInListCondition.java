//package cn.oyzh.easyshell.polardb.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 在列表条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class PolardbInListCondition extends PolardbCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static PolardbInListCondition INSTANCE = new PolardbInListCondition();
//
//    /**
//     * 构造在列表条件
//     */
//    public PolardbInListCondition() {
//        super(I18nHelper.inList(), "IN");
//    }
//
//    /**
//     * 构造在列表条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public PolardbInListCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapListCondition(condition);
//    }
//}
