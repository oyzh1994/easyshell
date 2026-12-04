//package cn.oyzh.easyshell.h2.table;
//
//import cn.oyzh.fx.db.column.DBColumns;
//import cn.oyzh.fx.db.param.ShellTableCreateParam;
//import cn.oyzh.easyshell.h2.column.H2Column;
//import cn.oyzh.easyshell.h2.check.H2Check;
//import cn.oyzh.easyshell.h2.index.H2Index;
//import cn.oyzh.easyshell.h2.trigger.H2Trigger;
//import cn.oyzh.easyshell.h2.foreignKey.H2ForeignKey;
//import cn.oyzh.fx.db.object.DBObjects;
//
///**
// * H2 创建表参数。
// *
// * @author oyzh
// * @since 2026-11-02
// */
//public class ShellTableCreateParam<?, ?, ?, ?, ?, ?> extends ShellTableCreateParam<H2Table, H2Column, H2Check, DBObjects<H2Check>, H2Index, DBObjects<H2Index>, H2Trigger, DBObjects<H2Trigger>, H2ForeignKey, DBObjects<H2ForeignKey>> {
//    /**
//     * 构造参数
//     *
//     * @param table 表
//     */
//    public ShellTableCreateParam<?, ?, ?, ?, ?, ?>(H2Table table) {
//        super(table);
//    }
//
//}
//