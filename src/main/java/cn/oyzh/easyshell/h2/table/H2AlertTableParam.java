//package cn.oyzh.easyshell.h2.table;
//
//import cn.oyzh.fx.db.column.DBColumns;
//import cn.oyzh.fx.db.param.ShellTableAlertParam;
//import cn.oyzh.easyshell.h2.column.H2Column;
//import cn.oyzh.easyshell.h2.check.H2Check;
//import cn.oyzh.easyshell.h2.index.H2Index;
//import cn.oyzh.easyshell.h2.trigger.H2Trigger;
//import cn.oyzh.easyshell.h2.foreignKey.H2ForeignKey;
//import cn.oyzh.fx.db.object.DBObjects;
//
///**
// * H2 修改表参数。
// *
// * @author oyzh
// * @since 2026-11-02
// */
//public class ShellTableAlertParam<?, ?, ?, ?, ?, ?> extends ShellTableAlertParam<H2Table, H2Column, H2Check, DBObjects<H2Check>, H2Index, DBObjects<H2Index>, H2Trigger, DBObjects<H2Trigger>, H2ForeignKey, DBObjects<H2ForeignKey>> {
//    /**
//     * 构造参数
//     *
//     * @param table 表
//     */
//    public ShellTableAlertParam<?, ?, ?, ?, ?, ?>(H2Table table) {
//        super(table);
//    }
//
//
//    /**
//     * 注释
//     */
//    private String comment;
//
//    /**
//     * 获取注释
//     *
//     * @return 注释
//     */
//    public String getComment() {
//        return this.comment;
//    }
//
//    /**
//     * 设置注释
//     *
//     * @param comment 注释
//     */
//    public void setComment(String comment) {
//        this.comment = comment;
//    }
//}
//