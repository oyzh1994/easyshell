//package cn.oyzh.easyshell.fx.file;

// 旧皮肤实现已由 ShellFileLocationTextField 复合控件（面包屑路径栏 + 可编辑输入框）取代，保留原实现注释备查：
//
// import cn.oyzh.fx.plus.skin.gui.SelectTextFiledSkin;
// import javafx.scene.control.TextField;
// import javafx.scene.input.KeyCode;
// import javafx.scene.input.KeyEvent;
//
// import java.util.List;
// import java.util.function.Consumer;
// import java.util.function.Supplier;
//
// /**
//  * 文件路径输入框皮肤
//  *
//  * @author oyzh
//  * @since 2025-03-27
//  */
// public class ShellFileLocationTextFieldSkin extends SelectTextFiledSkin<String> {
//
//     private Consumer<String> onJumpLocation;
//
//     public void setOnJumpLocation(Consumer<String> onJumpLocation) {
//         this.onJumpLocation = onJumpLocation;
//     }
//
//     public Consumer<String> getOnJumpLocation() {
//         return onJumpLocation;
//     }
//
//     protected void onJumpLocation(String text) {
//         if (this.onJumpLocation != null) {
//             text = text.trim();
//             this.onJumpLocation.accept(text);
//         }
//     }
//
//     public ShellFileLocationTextFieldSkin(TextField textField) {
//         super(textField);
//         // 设置选中事件
//         super.selectItemChanged(newValue -> {
//             this.onJumpLocation(this.getText());
//         });
//         // 按键监听
//         this.getSkinnable().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
//             if (event.getCode() == KeyCode.ENTER) {
//                 this.onJumpLocation(this.getText());
//                 event.consume();
//             }
//         });
//     }
//
//     private Supplier<List<String>> itemListSupplier;
//
//     public Supplier<List<String>> getItemListSupplier() {
//         return itemListSupplier;
//     }
//
//     public void setItemListSupplier(Supplier<List<String>> itemListSupplier) {
//         this.itemListSupplier = itemListSupplier;
//     }
//
//     @Override
//     public List<String> getItemList() {
//         if (this.itemListSupplier != null) {
//             super.setItemList(this.itemListSupplier.get());
//         }
//         return super.getItemList();
//     }
// }
