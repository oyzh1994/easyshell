// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
////package cn.oyzh.easyshell.data.tidb.ui;
////
////import cn.oyzh.easyshell.data.tidb.dto.ShellTidbDataExportTable;
////import cn.oyzh.fx.plus.controls.combo.FXComboBox;
////import cn.oyzh.fx.plus.converter.SimpleStringConverter;
////
/////**
//// * @author oyzh
//// * @since 2024/8/27
//// */
////public class ShellTidbDataExportTableComboBox extends FXComboBox<ShellTidbDataExportTable> {
////
////    @Override
////    public void initNode() {
////        this.setConverter(new SimpleStringConverter<>() {
////            @Override
////            public String toString(ShellTidbDataExportTable object) {
////                if (object != null) {
////                    return object.getName();
////                }
////                return null;
////            }
////        });
////        super.initNode();
////    }
////}
//