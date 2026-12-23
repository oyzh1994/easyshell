package cn.oyzh.easyshell.fx.file;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellFileCollect;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.fx.plus.gui.svg.glyph.DesktopSVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.SelectSVGGlyph;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.list.FXListView;
import cn.oyzh.fx.plus.controls.pane.FXScrollPane;
import cn.oyzh.fx.plus.controls.popup.FXPopup;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.theme.ThemeManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.util.ListViewUtil;
import javafx.event.EventHandler;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;

import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * 文件位置栏：正常态为可点击跳转的面包屑路径，编辑态为可自由输入的文本框。
 * <p>
 * 保留原 {@code ShellFileLocationTextField} 的公开 API（{@link #text(String)}、{@link #clear()}、
 * {@link #setOnJumpLocation(Consumer)}、{@link #setFileCollectSupplier(Supplier)}），FXML 与控制器无需改动。
 * <p>
 * 交互设计（参考 fx-plus 新版文件选择器的路径栏）：
 * <ul>
 *     <li>面包屑点击历史段直接跳转到该目录；</li>
 *     <li>点击当前（最后一段）标签、双击面包屑空白处、或位置栏聚焦后按 Ctrl+L / 直接键入字符，进入编辑态；</li>
 *     <li>编辑态回车提交跳转，Esc 退出；失焦且焦点未进入本组件/候选弹窗时退出编辑态；</li>
 *     <li>右侧箭头始终可见，用于打开历史路径与收藏路径下拉列表。</li>
 * </ul>
 *
 * @author oyzh
 * @since 2025-03-27
 */
public class ShellFileLocationTextField extends FXHBox {

    /**
     * 样式文件
     */
    private static final String CSS = "/css/file/shell-file-location-bar.css";

    /**
     * 组件样式类
     */
    private static final String STYLE_CLASS = "shell-location-bar";

    /**
     * 编辑态样式类
     */
    private static final String EDITING_CLASS = "location-editing";

    /**
     * 历史记录最大数量
     */
    private static final int MAX_HISTORY = 20;

    /**
     * 候选列表行高
     */
    private static final double LINE_HEIGHT = 25;

    /**
     * 候选列表最大高度
     */
    private static final double POPUP_MAX_HEIGHT = 300;

    /**
     * 文件收藏提供方
     */
    private Supplier<List<ShellFileCollect>> fileCollectSupplier;

    /**
     * 路径跳转回调
     */
    private Consumer<String> onJumpLocation;

    /**
     * 当前路径（规范化后的展示值）
     */
    private String location = "";

    /**
     * 是否编辑态
     */
    private boolean editing;

    /**
     * 暂存的历史纪录
     */
    private final List<String> tempLocations = new ArrayList<>();

    /**
     * 面包屑容器
     */
    private final HBox crumbBox;

    /**
     * 面包屑滚动容器
     */
    private final ScrollPane crumbPane;

    /**
     * 编辑态输入框
     */
    private final FXTextField editField;

    /**
     * 下拉箭头
     */
    private final SelectSVGGlyph arrow;

    /**
     * 下拉箭头容器
     */
    private final StackPane arrowBox;

    /**
     * 候选弹窗
     */
    private FXPopup popup;

    /**
     * 候选列表
     */
    private FXListView<String> listView;

    /**
     * 构造文件位置栏
     */
    public ShellFileLocationTextField() {
        this.getStyleClass().add(STYLE_CLASS);
        this.setAlignment(Pos.CENTER_LEFT);
        this.setSpacing(0);
        this.setFocusTraversable(true);
        this.setPickOnBounds(true);

        // 面包屑容器
        this.crumbBox = new HBox();
        this.crumbBox.getStyleClass().add("location-crumb-box");
        this.crumbBox.setAlignment(Pos.CENTER_LEFT);
        this.crumbBox.setSpacing(0);
        this.crumbBox.setPadding(new Insets(0, 2, 0, 2));

        // 面包屑滚动容器
        this.crumbPane = new ScrollPane(this.crumbBox);
        this.crumbPane.getStyleClass().add("location-crumbs");
        this.crumbPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        this.crumbPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        this.crumbPane.setFitToHeight(true);
        this.crumbPane.setPannable(true);
        this.crumbPane.setMinWidth(0);
        this.crumbPane.setMinHeight(0);
        this.crumbPane.setMaxHeight(Double.MAX_VALUE);
        this.crumbPane.setFocusTraversable(false);
        HBox.setHgrow(this.crumbPane, Priority.ALWAYS);

        // 编辑态输入框：与面包屑互斥显示
        this.editField = new FXTextField();
        this.editField.getStyleClass().add("location-edit-field");
        // 透明无边框，由外层位置栏统一绘制背景与聚焦边框
        this.editField.setStyle("-fx-background-color: transparent; -fx-background-insets: 0;"
                + " -fx-border-width: 0; -fx-padding: 0 4 0 5;");
        this.editField.setMinWidth(0);
        this.editField.setMinHeight(0);
        this.editField.setMaxHeight(Double.MAX_VALUE);
        this.editField.setVisible(false);
        this.editField.setManaged(false);
        HBox.setHgrow(this.editField, Priority.ALWAYS);

        // 下拉箭头容器：正常态与编辑态都保留，用于打开历史/收藏列表
        this.arrow = new SelectSVGGlyph("11");
        this.arrowBox = new StackPane(this.arrow);
        this.arrowBox.getStyleClass().add("location-arrow");
        this.arrowBox.setAlignment(Pos.CENTER);
        this.arrowBox.setMinWidth(Region.USE_PREF_SIZE);
        this.arrowBox.setMaxHeight(Double.MAX_VALUE);
        this.arrowBox.setFocusTraversable(false);

        this.getChildren().addAll(this.crumbPane, this.editField, this.arrowBox);

        URL css = ResourceUtil.getResource(CSS);
        if (css != null) {
            this.getStylesheets().add(css.toExternalForm());
        }
        this.initListeners();
    }

    /**
     * 初始化事件监听
     */
    private void initListeners() {
        // 鼠标按下时让位置栏获得焦点，便于 Ctrl+L / 直接键入进入编辑态
        this.addEventFilter(MouseEvent.MOUSE_PRESSED, event -> {
            if (!this.editing && event.getButton() == MouseButton.PRIMARY) {
                this.requestFocus();
            }
        });

        // 双击面包屑空白处进入编辑态
        EventHandler<MouseEvent> blankClickHandler = event -> {
            if (this.editing || event.getButton() != MouseButton.PRIMARY) {
                return;
            }
            if (this.isInsideButton(event.getTarget())) {
                return;
            }
            if (event.getClickCount() == 2) {
                this.beginEdit();
                event.consume();
            }
        };
        this.crumbBox.setOnMouseClicked(blankClickHandler);
        this.crumbPane.setOnMouseClicked(blankClickHandler);

        // 键盘：Esc 退出编辑态，Ctrl+L 进入编辑态（仅在位置栏自身聚焦时生效，不劫持终端快捷键）
        this.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (this.editing && event.getCode() == KeyCode.ESCAPE) {
                this.cancelEdit();
                event.consume();
                return;
            }
            if (!this.editing && new KeyCodeCombination(KeyCode.L, KeyCombination.CONTROL_DOWN).match(event)) {
                this.beginEdit();
                event.consume();
            }
        });

        // 面包屑态聚焦时直接键入可打印字符：进入编辑态并以该字符开始输入
        this.addEventFilter(KeyEvent.KEY_TYPED, event -> {
            if (this.editing || !this.isFocused()) {
                return;
            }
            if (event.isControlDown() || event.isAltDown() || event.isMetaDown()) {
                return;
            }
            String character = event.getCharacter();
            if (character == null || character.isEmpty()) {
                return;
            }
            char c = character.charAt(0);
            if (c < 0x20 || c == 0x7F) {
                return;
            }
            this.beginEdit();
            this.editField.setText(character);
            this.editField.positionCaret(character.length());
            event.consume();
        });

        // 编辑态输入框：回车提交
        this.editField.setOnAction(event -> this.commitEdit());

        // 编辑态输入框失焦：焦点不在本组件内且候选弹窗未显示时退出编辑态
        this.editField.focusedProperty().addListener((observable, oldValue, focused) -> {
            if (!focused && this.editing) {
                FXUtil.runLater(() -> {
                    if (this.editing && !this.isPopupShowing() && !this.isFocusInside()) {
                        this.cancelEdit();
                    }
                });
            }
        });

        // 下拉箭头：打开/收起历史与收藏列表
        this.arrowBox.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY) {
                this.togglePopup();
                event.consume();
            }
        });
    }

    /**
     * 判断事件目标是否位于按钮内（面包屑标签）
     *
     * @param target 事件目标
     * @return 结果
     */
    private boolean isInsideButton(Object target) {
        if (!(target instanceof Node node)) {
            return false;
        }
        while (node != null && node != this) {
            if (node instanceof Button) {
                return true;
            }
            node = node.getParent();
        }
        return false;
    }

    /**
     * 执行跳转
     *
     * @param path 目标路径
     */
    private void doJump(String path) {
        if (path == null) {
            return;
        }
        path = path.trim();
        if (path.isEmpty()) {
            return;
        }
        if (this.onJumpLocation != null) {
            this.onJumpLocation.accept(path);
        }
    }

    /**
     * 点击面包屑标签
     *
     * @param segment 路径段
     * @param last    是否为当前段
     */
    private void onCrumbClicked(PathSegment segment, boolean last) {
        if (last) {
            // 点击当前目录标签进入编辑态（与系统文件管理器一致）
            this.beginEdit();
        } else {
            this.doJump(segment.path());
        }
    }

    /**
     * 进入编辑态
     */
    public void beginEdit() {
        if (this.editing) {
            return;
        }
        this.editing = true;
        if (!this.getStyleClass().contains(EDITING_CLASS)) {
            this.getStyleClass().add(EDITING_CLASS);
        }
        this.editField.setText(this.location == null ? "" : this.location);
        this.crumbPane.setVisible(false);
        this.crumbPane.setManaged(false);
        this.editField.setVisible(true);
        this.editField.setManaged(true);
        this.editField.requestFocus();
        this.editField.selectAll();
    }

    /**
     * 提交编辑态输入
     */
    private void commitEdit() {
        if (!this.editing) {
            return;
        }
        String text = this.editField.getText();
        text = text == null ? "" : text.trim();
        if (text.isEmpty()) {
            this.cancelEdit();
            return;
        }
        this.finishEdit(true);
        this.doJump(text);
    }

    /**
     * 取消编辑态输入，恢复当前路径面包屑
     */
    public void cancelEdit() {
        if (!this.editing) {
            return;
        }
        this.finishEdit(true);
        this.rebuildCrumbs();
    }

    /**
     * 退出编辑态
     *
     * @param requestFocus 是否将焦点交还位置栏
     */
    private void finishEdit(boolean requestFocus) {
        this.editing = false;
        this.getStyleClass().remove(EDITING_CLASS);
        this.editField.setVisible(false);
        this.editField.setManaged(false);
        this.crumbPane.setVisible(true);
        this.crumbPane.setManaged(true);
        if (requestFocus) {
            this.requestFocus();
        }
    }

    /**
     * 是否编辑态
     *
     * @return 结果
     */
    public boolean isEditing() {
        return this.editing;
    }

    /**
     * 获取当前路径
     *
     * @return 路径
     */
    public String getLocation() {
        return this.location;
    }

    /**
     * 焦点是否在本组件内部
     *
     * @return 结果
     */
    private boolean isFocusInside() {
        Scene scene = this.getScene();
        if (scene == null) {
            return false;
        }
        Node focus = scene.getFocusOwner();
        while (focus != null) {
            if (focus == this) {
                return true;
            }
            focus = focus.getParent();
        }
        return false;
    }

    /**
     * 重建面包屑
     */
    private void rebuildCrumbs() {
        this.crumbBox.getChildren().clear();
        if (StringUtil.isBlank(this.location)) {
            return;
        }
        List<PathSegment> segments = parsePath(this.location);
        for (int i = 0; i < segments.size(); i++) {
            PathSegment segment = segments.get(i);
            boolean last = i == segments.size() - 1;
            if (i > 0) {
                Label separator = new Label("›");
                separator.getStyleClass().add("location-crumb-separator");
                separator.setMouseTransparent(true);
                this.crumbBox.getChildren().add(separator);
            }
            FXButton crumb = new FXButton();
            crumb.getStyleClass().add("location-crumb");
            if (last) {
                crumb.getStyleClass().add("location-crumb-current");
            }
            crumb.setFocusTraversable(false);
            crumb.setMnemonicParsing(false);
            if (i == 0 && segment.root()) {
                // 根路径显示为电脑图标
                crumb.setGraphic(new DesktopSVGGlyph("12"));
                crumb.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
            } else {
                crumb.setText(segment.name());
            }
            crumb.setTooltip(new Tooltip(segment.path()));
            crumb.setOnAction(event -> this.onCrumbClicked(segment, last));
            this.crumbBox.getChildren().add(crumb);
        }
        // 滚动到末尾，保证当前目录可见
        ScrollPane pane = this.crumbPane;
        FXUtil.runLater(() -> pane.setHvalue(1.0));
    }

    /**
     * 解析路径为面包屑段列表
     *
     * @param path 路径
     * @return 路径段列表
     */
    static List<PathSegment> parsePath(String path) {
        List<PathSegment> segments = new ArrayList<>();
        if (StringUtil.isBlank(path)) {
            return segments;
        }
        String normalized = ShellFileUtil.fixFilePath(path.trim());
        if (!"/".equals(normalized) && normalized.endsWith("/")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        if (normalized.startsWith("~")) {
            segments.add(new PathSegment("~", "~", false));
            String rest = normalized.substring(1);
            if (rest.startsWith("/")) {
                rest = rest.substring(1);
            }
            StringBuilder current = new StringBuilder("~");
            for (String name : rest.split("/")) {
                if (name.isEmpty()) {
                    continue;
                }
                current.append("/").append(name);
                segments.add(new PathSegment(name, current.toString(), false));
            }
        } else if (normalized.startsWith("/")) {
            segments.add(new PathSegment("/", "/", true));
            StringBuilder current = new StringBuilder();
            for (String name : normalized.substring(1).split("/")) {
                if (name.isEmpty()) {
                    continue;
                }
                current.append("/").append(name);
                segments.add(new PathSegment(name, current.toString(), false));
            }
        } else {
            segments.add(new PathSegment(normalized, normalized, false));
        }
        return segments;
    }

    /**
     * 路径段
     *
     * @param name 显示名称
     * @param path 跳转路径
     * @param root 是否为根路径
     */
    record PathSegment(String name, String path, boolean root) {
    }

    // ------------------------------ 候选弹窗 ------------------------------

    /**
     * 打开/收起候选弹窗
     */
    private void togglePopup() {
        if (this.popup != null && this.popup.isShowing()) {
            this.popup.hide();
        } else {
            this.showPopup();
        }
    }

    /**
     * 显示候选弹窗
     */
    private void showPopup() {
        List<String> items = this.itemList();
        if (CollectionUtil.isEmpty(items)) {
            this.hidePopup();
            return;
        }
        if (this.popup == null) {
            this.initPopup();
        }
        this.listView.getItems().setAll(items);
        this.listView.getSelectionModel().clearSelection();
        double height = items.size() * LINE_HEIGHT + 4;
        if (height > POPUP_MAX_HEIGHT) {
            height = POPUP_MAX_HEIGHT;
        }
        this.scrollPane().setRealHeight(height);
        this.popup.showFixed(this, 0, 2);
    }

    /**
     * 隐藏候选弹窗
     */
    private void hidePopup() {
        if (this.popup != null && this.popup.isShowing()) {
            this.popup.hide();
        }
    }

    /**
     * 候选弹窗是否显示中
     *
     * @return 结果
     */
    private boolean isPopupShowing() {
        return this.popup != null && this.popup.isShowing();
    }

    /**
     * 选择候选路径
     *
     * @param item 路径
     */
    private void selectItem(String item) {
        if (item == null || item.isBlank()) {
            return;
        }
        if (this.editing) {
            this.finishEdit(true);
        }
        this.hidePopup();
        this.doJump(item.trim());
    }

    /**
     * 初始化候选弹窗
     */
    private void initPopup() {
        this.popup = new FXPopup();
        this.popup.setAutoFix(true);
        this.popup.setOnHidden(event -> this.onPopupHidden());
        this.popup.getScene().setFill(ThemeManager.currentBackgroundColor());

        this.listView = new FXListView<>();
        this.listView.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    this.setText(null);
                } else {
                    this.setText(item);
                    this.setHeight(LINE_HEIGHT);
                    this.setMaxHeight(LINE_HEIGHT);
                    this.setMinHeight(LINE_HEIGHT);
                    this.setPrefHeight(LINE_HEIGHT);
                    ListViewUtil.highlightCell(this);
                }
            }
        });
        // 鼠标点击确认选择
        this.listView.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (this.isPopupShowing()) {
                String item = this.listView.getSelectionModel().getSelectedItem();
                if (item != null) {
                    this.selectItem(item);
                }
            }
        });
        // 键盘回车确认、Esc 关闭
        this.listView.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (event.getCode() == KeyCode.ENTER) {
                String item = this.listView.getSelectionModel().getSelectedItem();
                if (item != null) {
                    this.selectItem(item);
                }
                event.consume();
            } else if (event.getCode() == KeyCode.ESCAPE) {
                this.hidePopup();
                event.consume();
            }
        });
        this.listView.setPadding(Insets.EMPTY);
        FXScrollPane scrollPane = new FXScrollPane(this.listView);
        scrollPane.setPadding(Insets.EMPTY);
        // 绑定大小
        scrollPane.prefWidthProperty().bind(this.widthProperty());
        this.listView.prefWidthProperty().bind(this.widthProperty());
        this.listView.prefHeightProperty().bind(scrollPane.heightProperty());
        this.popup.content(scrollPane);
    }

    /**
     * 获取滚动面板
     *
     * @return 滚动面板
     */
    private FXScrollPane scrollPane() {
        if (this.popup == null) {
            this.initPopup();
        }
        return (FXScrollPane) this.popup.content();
    }

    /**
     * 候选弹窗隐藏事件
     */
    private void onPopupHidden() {
        if (!this.editing) {
            return;
        }
        FXUtil.runLater(() -> {
            if (this.editing && !this.isPopupShowing() && !this.isFocusInside()) {
                this.cancelEdit();
            }
        });
    }

    // ------------------------------ 公开 API ------------------------------

    /**
     * 获取文件收藏提供方
     *
     * @return 文件收藏提供方
     */
    public Supplier<List<ShellFileCollect>> getFileCollectSupplier() {
        return fileCollectSupplier;
    }

    /**
     * 设置文件收藏提供方
     *
     * @param fileCollectSupplier 文件收藏提供方
     */
    public void setFileCollectSupplier(Supplier<List<ShellFileCollect>> fileCollectSupplier) {
        this.fileCollectSupplier = fileCollectSupplier;
    }

    /**
     * 设置文本路径
     *
     * @param text 文本路径
     */
    public void text(String text) {
        if (text == null) {
            return;
        }
        text = text.trim();
        text = ShellFileUtil.fixFilePath(text);
        if (!"/".equals(text) && text.endsWith("/")) {
            text = text.substring(0, text.length() - 1);
        } else if (text.isBlank()) {
            text = "/";
        }
        String newLocation = text;
        FXUtil.runWait(() -> {
            if (StringUtil.equals(newLocation, this.location)) {
                return;
            }
            // 其它方式触发的导航应结束编辑，避免输入框残留旧路径
            if (this.editing) {
                this.finishEdit(false);
            }
            this.location = newLocation;
            this.rebuildCrumbs();
            // 移除再新增，保证顺序
            this.tempLocations.remove(newLocation);
            this.tempLocations.add(newLocation);
        });
    }

    /**
     * 清空路径
     */
    public void clear() {
        FXUtil.runWait(() -> {
            if (this.editing) {
                this.finishEdit(false);
            }
            this.location = "";
            this.crumbBox.getChildren().clear();
        });
    }

    /**
     * 设置路径跳转回调
     *
     * @param onJumpLocation 路径跳转回调
     */
    public void setOnJumpLocation(Consumer<String> onJumpLocation) {
        this.onJumpLocation = onJumpLocation;
    }

    /**
     * 获取路径跳转回调
     *
     * @return 路径跳转回调
     */
    public Consumer<String> getOnJumpLocation() {
        return this.onJumpLocation;
    }

    /**
     * 获取数据列表（最近路径 + 收藏路径）
     *
     * @return 数据列表
     */
    List<String> itemList() {
        // 仅保留20条记录
        List<String> list = this.tempLocations.stream()
                .skip(Math.max(0, this.tempLocations.size() - MAX_HISTORY))
                .toList();
        List<String> newList = new ArrayList<>(list);
        if (this.fileCollectSupplier != null) {
            List<ShellFileCollect> collects = this.fileCollectSupplier.get();
            if (collects != null) {
                for (ShellFileCollect collect : collects) {
                    if (!list.contains(collect.getContent())) {
                        newList.add(collect.getContent());
                    }
                }
            }
        }
        return newList;
    }

// 旧实现已由上方“面包屑路径栏 + 可编辑输入框”复合控件取代（原继承 FXTextField + SelectTextFiledSkin）：
// public class ShellFileLocationTextField extends FXTextField {
//
//    {
//        // 覆盖默认菜单
//        // this.setContextMenu(FXContextMenu.EMPTY);
//    }
//
//    private Supplier<List<ShellFileCollect>> fileCollectSupplier;
//
//    public Supplier<List<ShellFileCollect>> getFileCollectSupplier() {
//        return fileCollectSupplier;
//    }
//
//    public void setFileCollectSupplier(Supplier<List<ShellFileCollect>> fileCollectSupplier) {
//        this.fileCollectSupplier = fileCollectSupplier;
//    }
//
//    private final List<String> tempLocations = new ArrayList<>();
//
//    @Override
//    public void text(String text) {
//        if (text == null) {
//            return;
//        }
//        text = text.trim();
//        if (StringUtil.equals(text, this.getTextTrim())) {
//            return;
//        }
//        text = ShellFileUtil.fixFilePath(text);
//        if (!"/".equals(text) && text.endsWith("/")) {
//            text = text.substring(0, text.length() - 1);
//        } else if (text.isBlank()) {
//            text = "/";
//        }
//        super.text(text);
//        this.tempLocations.remove(text);
//        this.tempLocations.add(text);
//    }
//
//    @Override
//    public ShellFileLocationTextFieldSkin skin() {
//        return (ShellFileLocationTextFieldSkin) super.skin();
//    }
//
//    @Override
//    protected ShellFileLocationTextFieldSkin createDefaultSkin() {
//        ShellFileLocationTextFieldSkin skin = new ShellFileLocationTextFieldSkin(this);
//        skin.setItemListSupplier(this::itemList);
//        return skin;
//    }
//
//    public void setOnJumpLocation(Consumer<String> onJumpLocation) {
//        this.skin().setOnJumpLocation(onJumpLocation);
//    }
//
//    public Consumer<String> getOnJumpLocation() {
//        return this.skin().getOnJumpLocation();
//    }
//
//    private List<String> itemList() {
//        List<String> list = this.tempLocations.stream()
//                .skip(Math.max(0, this.tempLocations.size() - 20))
//                .toList();
//        List<String> newList = new ArrayList<>(list);
//        if (this.fileCollectSupplier != null) {
//            List<ShellFileCollect> collects = this.fileCollectSupplier.get();
//            for (ShellFileCollect collect : collects) {
//                if (!list.contains(collect.getContent())) {
//                    newList.add(collect.getContent());
//                }
//            }
//        }
//        return newList;
//    }
// }
}
