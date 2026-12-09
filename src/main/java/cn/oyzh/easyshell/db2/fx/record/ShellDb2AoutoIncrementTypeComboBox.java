//package cn.oyzh.easyshell.db2.fx.record;
//
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
///**
// * Db2自动递增类型下拉选择框
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2AoutoIncrementTypeComboBox extends FXComboBox<String> {
//
//    @Override
//    public void initNode() {
//        // DB2 LUW 原生支持 IDENTITY，作为表设计器默认值可生成可执行 DDL。
//        // 保留 SEQUENCE_TRIGGER 以正确显示旧表中通过序列触发器实现的自增属性。
//        this.addItem("IDENTITY");
//        this.addItem("SEQUENCE_TRIGGER");
//        super.initNode();
//    }
//}
//