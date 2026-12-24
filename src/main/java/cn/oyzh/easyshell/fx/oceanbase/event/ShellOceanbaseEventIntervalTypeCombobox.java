// 已停用：事件设计页与事件控件统一到 tabs/db/event 与 fx/db/event 下的公共实现。
// 本文件在原路径全文注释保留，仅作历史参考；方言差异由 ShellEventTarget 提供。
// package cn.oyzh.easyshell.fx.oceanbase.event;
// import java.util.Locale;
//
// import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
// /**
//  * OceanBase事件间隔类型下拉框
//  *
//  * @author oyzh
//  * @since 2025-11-06
//  */
// public class ShellOceanbaseEventIntervalTypeCombobox extends FXComboBox<String> {
//
//     {
//         this.addItem("YEAR");
//         this.addItem("QUARTER");
//         this.addItem("MONTH");
//         this.addItem("DAY");
//         this.addItem("HOUR");
//         this.addItem("MINUTE");
//         this.addItem("WEEK");
//         this.addItem("SECOND");
//         this.addItem("YEAR_MONTH");
//         this.addItem("DAY_HOUR");
//         this.addItem("DAY_MINUTE");
//         this.addItem("DAY_SECOND");
//         this.addItem("HOUR_MINUTE");
//         this.addItem("HOUR_SECOND");
//         this.addItem("MINUTE_SECOND");
//     }
//
//     @Override
//     public void select(String val) {
//         if (val != null) {
//             super.select(val.toUpperCase(Locale.ROOT));
//         } else {
//             super.clearSelection();
//         }
//     }
// }
