//package cn.oyzh.easyshell.dameng.table;
//
//import cn.oyzh.fx.db.column.DBColumns;
//import cn.oyzh.fx.db.param.ShellTableCreateParam;
//import cn.oyzh.easyshell.dameng.column.DamengColumn;
//import cn.oyzh.easyshell.dameng.check.DamengCheck;
//import cn.oyzh.easyshell.dameng.index.DamengIndex;
//import cn.oyzh.easyshell.dameng.trigger.DamengTrigger;
//import cn.oyzh.easyshell.dameng.foreignKey.DamengForeignKey;
//import cn.oyzh.fx.db.object.DBObjects;
//
///**
// * 达梦创建表参数
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellTableCreateParam<?, ?, ?, ?, ?, ?> extends ShellTableCreateParam<DamengTable, DamengColumn, DamengCheck, DBObjects<DamengCheck>, DamengIndex, DBObjects<DamengIndex>, DamengTrigger, DBObjects<DamengTrigger>, DamengForeignKey, DBObjects<DamengForeignKey>> {
//    /**
//     * 构造参数
//     *
//     * @param table 表
//     */
//    public ShellTableCreateParam<?, ?, ?, ?, ?, ?>(DamengTable table) {
//        super(table);
//    }
//
//}
//