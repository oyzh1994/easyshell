//package cn.oyzh.easyshell.filter.zk;
//
//import cn.oyzh.easyshell.popups.zk.ShellZKFilterSettingPopupController;
//import cn.oyzh.fx.plus.skin.gui.ClearableTextFieldSkin;
//import cn.oyzh.fx.plus.glyph.svg.gui.SettingSVGGlyph;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.fx.plus.node.NodeDestroyUtil;
//import cn.oyzh.fx.plus.window.PopupAdapter;
//import cn.oyzh.fx.plus.window.PopupManager;
//import javafx.beans.property.ObjectProperty;
//import javafx.event.EventHandler;
//import javafx.scene.Node;
//import javafx.scene.control.TextField;
//import javafx.scene.input.KeyCode;
//import javafx.scene.input.KeyEvent;
//import javafx.scene.input.MouseEvent;
//
///**
// * zk节点过滤文本域皮肤
// *
// * @author oyzh
// * @since 2025/01/23
// */
//public class ShellZKNodeFilterTextFieldSkin extends ClearableTextFieldSkin {
//
//    /**
//     * 过滤设置按钮
//     */
//    protected SVGGlyph setting;
//
//    /**
//     * 过滤设置弹窗
//     */
//    protected PopupAdapter popup;
//
//    public PopupAdapter getPopup() {
//        return popup;
//    }
//
//    /**
//     * 过滤参数
//     */
//    private ShellZKNodeFilterParam filterParam;
//
//    public ShellZKNodeFilterParam filterParam() {
//        if (this.filterParam == null) {
//            this.filterParam = new ShellZKNodeFilterParam();
//        }
//        return this.filterParam;
//    }
//
//    /**
//     * 显示弹窗
//     */
//    protected void showPopup() {
//        if (this.popup != null) {
//            this.closePopup();
//        }
//        this.popup = PopupManager.parsePopup(ShellZKFilterSettingPopupController.class);
//        this.popup.setProp("filterParam", this.filterParam());
//        this.popup.setSubmitHandler(o -> {
//            if (o instanceof ShellZKNodeFilterParam param) {
//                this.filterParam = param;
//                this.onSearch(this.getText());
//            }
//        });
//        this.popup.show(this.setting);
//    }
//
//    /**
//     * 关闭历史弹窗组件
//     */
//    protected void closePopup() {
//        if (this.popup != null && this.popup.isShowing()) {
//            this.popup.hide();
//        }
//    }
//
//    private EventHandler<? super KeyEvent> onKeyPressed = event -> {
//        if (event.getCode() == KeyCode.ENTER) {
//            this.onSearch(this.getText());
//        }
//    };
//
//    private EventHandler<? super MouseEvent> onMousePressed = event -> {
//        this.closePopup();
//    };
//
//    public ShellZKNodeFilterTextFieldSkin(TextField textField) {
//        super(textField);
//        // 初始化按钮
//        // this.button = new SettingSVGGlyph();
//        // this.button.setOnMousePrimaryClicked(e -> this.showPopup());
//        // this.button.setOnMouseMoved(mouseEvent -> this.button.setColor("#E36413"));
//        // this.button.setOnMouseExited(mouseEvent -> this.button.setColor(this.getButtonColor()));
//        // this.getChildren().add(this.button);
//        // 按键监听
//        this.getSkinnable().addEventFilter(KeyEvent.KEY_PRESSED, this.onKeyPressed);
//        // 鼠标监听
//        this.getSkinnable().addEventFilter(MouseEvent.MOUSE_PRESSED, this.onMousePressed);
//        // 文本变化监听
//        this.getSkinnable().textProperty().addListener((observable, oldValue, newValue) -> this.onSearch(this.getText()));
//    }
//
//    /**
//     * 搜索触发事件
//     *
//     * @param text 当前内容
//     */
//    public void onSearch(String text) {
//        this.closePopup();
//    }
//
////    @Override
////    protected Color getButtonColor() {
////        if (!ThemeManager.isDarkMode()) {
////            return Color.valueOf("#696969");
////        }
////        return super.getButtonColor();
////    }
//
//    // @Override
//    // protected void layoutChildren(double x, double y, double w, double h) {
//    //     super.layoutChildren(x, y, w, h);
//    //     // 组件大小
//    //     double size = h * .8;
//    //     // 计算组件大小
//    //     double btnSize = this.snapSizeX(size);
//    //     // 设置组件大小
//    //     this.button.setSize(size);
//    //     // 获取边距
//    //     Insets padding = this.getSkinnable().getPadding();
//    //     // 计算左边距
//    //     double paddingLeft = btnSize + 8;
//    //     // 设置左边距
//    //     if (padding.getLeft() != paddingLeft) {
//    //         padding = new Insets(padding.getTop(), padding.getRight(), padding.getBottom(), paddingLeft);
//    //         this.getSkinnable().setPadding(padding);
//    //     }
//    //     // 设置组件位置
//    //     // super.positionInArea(this.button, 3, y * 0.9, w, h, btnSize, HPos.LEFT, VPos.CENTER);
//    //     super.positionInArea(this.button, 3, y * 0.9, 0, h, btnSize, HPos.LEFT, VPos.CENTER);
//    // }
//
//    // @Override
//    // protected void layoutChildren(double x, double y, double w, double h) {
//    //     // 组件大小
//    //     double size = h * .8;
//    //     // 计算组件大小
//    //     double btnSize = this.snapSizeX(size);
//    //     // 设置组件大小
//    //     this.button.setSize(size);
//    //     // if (!this.checkSizeChanged(w, h)) {
//    //     //     return;
//    //     // }
//    //     super.layoutChildren(x + btnSize, y, w + btnSize, h);
//    //     // 设置组件位置
//    //     this.button.resizeRelocate(3, y + h * 0.1, btnSize, btnSize);
//    // }
//
//    @Override
//    public ObjectProperty<Node> leftProperty() {
//        if (super.leftProperty == null) {
//            this.setting = new SettingSVGGlyph();
//            this.setting.setPadding(DEFAULT_LEFT_PADDING);
//            this.setting.setFocusTraversable(false);
//            this.setting.setOnMousePrimaryClicked(e -> this.showPopup());
//            this.setting.setOnMouseEntered(mouseEvent -> this.setting.setColor("#E36413"));
//            this.setting.setOnMouseExited(mouseEvent -> this.setting.setColor(this.getButtonColor()));
//            super.leftProperty().setValue(this.setting);
//        }
//        return super.leftProperty();
//    }
//
//    @Override
//    public void dispose() {
//        NodeDestroyUtil.destroyObject(this.popup);
//        this.popup = null;
//        NodeDestroyUtil.destroyObject(this.setting);
//        this.setting = null;
//        this.getSkinnable().removeEventFilter(KeyEvent.KEY_PRESSED, this.onKeyPressed);
//        this.getSkinnable().removeEventFilter(MouseEvent.MOUSE_PRESSED, this.onMousePressed);
//        this.onKeyPressed = null;
//        this.onMousePressed = null;
//        super.dispose();
//    }
//}
