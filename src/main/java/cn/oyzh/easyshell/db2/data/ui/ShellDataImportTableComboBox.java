// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
////package cn.oyzh.easyshell.db2.data.ui;
////
////import cn.oyzh.easyshell.db2.data.dto.ShellDb2DataImportFile;
////import cn.oyzh.fx.plus.controls.combo.FXComboBox;
////import cn.oyzh.fx.plus.converter.SimpleStringConverter;
////
/////**
//// * @author oyzh
//// * @since 2024/8/27
//// */
////public class ShellDataImportTableComboBox extends FXComboBox<ShellDb2DataImportFile> {
////
////    {
////        this.setConverter(new SimpleStringConverter<>() {
////            @Override
////            public String toString(ShellDb2DataImportFile object) {
////                if (object != null) {
////                    return object.getTableName();
////                }
////                return null;
////            }
////        });
////    }
////
////    public String getSelectedTableName() {
////        return this.getSelectedItem().getTableName();
////    }
////}
//