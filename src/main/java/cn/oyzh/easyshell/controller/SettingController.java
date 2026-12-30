package cn.oyzh.easyshell.controller;

import cn.oyzh.common.date.DateHelper;
import cn.oyzh.common.dto.Project;
import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.system.RuntimeUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.domain.ShellShortcut;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.background.ShellBackgroundFillMode;
import cn.oyzh.easyshell.background.ShellBackgroundFillModeComboBox;
import cn.oyzh.easyshell.background.ShellBackgroundImageUtil;
import cn.oyzh.easyshell.background.ShellBackgroundPathField;
import cn.oyzh.easyshell.fx.ShellGraphicModeComboBox;
import cn.oyzh.easyshell.fx.ShellIconColorComboBox;
import cn.oyzh.easyshell.fx.ShellMemoryModeComboBox;
import cn.oyzh.easyshell.fx.ShellShortcutKeyMapComboBox;
import cn.oyzh.easyshell.fx.ShellShortcutKeyTableView;
import cn.oyzh.easyshell.fx.sync.ShellSyncTypeCombobox;
import cn.oyzh.easyshell.fx.term.ShellTemShellComboBox;
import cn.oyzh.easyshell.fx.term.ShellTermCursorBlinkComboBox;
import cn.oyzh.easyshell.fx.term.ShellTermCursorStyleComboBox;
import cn.oyzh.easyshell.fx.term.ShellTermEngineComboBox;
import cn.oyzh.easyshell.fx.term.ShellTermFpsComboBox;
import cn.oyzh.easyshell.shortcut.ShellShortcutManager;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.store.ShellShortcutStore;
import cn.oyzh.easyshell.sync.ShellSyncManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellProcessUtil;
import cn.oyzh.easyshell.util.ShellVersionChecker;
import cn.oyzh.easyshell.x11.ShellX11Manager;
import cn.oyzh.fx.plus.gui.font.FontFamilyTextField;
import cn.oyzh.fx.plus.gui.setting.SettingLeftTreeItem;
import cn.oyzh.fx.plus.gui.setting.SettingLeftTreeItemValue;
import cn.oyzh.fx.plus.gui.setting.SettingLeftTreeView;
import cn.oyzh.fx.plus.gui.setting.SettingMainPane;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.picker.FXColorPicker;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.text.FXSlider;
import cn.oyzh.fx.plus.controls.toggle.FXToggleGroup;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.fx.plus.domain.AppSetting;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.font.FontSizeComboBox;
import cn.oyzh.fx.plus.font.FontWeightComboBox;
import cn.oyzh.fx.plus.i18n.LocaleComboBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.opacity.OpacityManager;
import cn.oyzh.fx.plus.theme.ThemeComboBox;
import cn.oyzh.fx.plus.theme.ThemeManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.fx.tty.TtyTermWidget;
import cn.oyzh.fx.tty.TtyTerminalEngine;
import cn.oyzh.fx.xserver.XAuthorityCookie;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nManager;
import javafx.beans.binding.BooleanBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.RadioButton;
import javafx.scene.paint.Color;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.Date;
import java.util.Objects;

/**
 * 应用设置业务
 *
 * @author oyzh
 * @since 2023-08-16
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "setting.fxml"
)
/**
 * SettingController 类。
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class SettingController extends StageController {

    /**
     * 设置组件
     */
    @FXML
    private SettingLeftTreeView settingTreeView;

    /**
     * 快捷键组件
     */
    @FXML
    private ShellShortcutKeyTableView shortcutKeyTableView;

    /**
     * 快捷键方案
     */
    @FXML
    private ShellShortcutKeyMapComboBox shortcutKeyMapComboBox;

    /**
     * 复制快捷键方案
     */
    @FXML
    private FXButton copyShortcutKeyMapButton;

    /**
     * 重置快捷键方案
     */
    @FXML
    private FXButton resetShortcutKeyMapButton;

    /**
     * 删除快捷键方案
     */
    @FXML
    private FXButton deleteShortcutKeyMapButton;

    /**
     * 快捷键方案管理器
     */
    private ShellShortcutManager shortcutKeyManager;

    /**
     * 主面板
     */
    @FXML
    private SettingMainPane mainPane;

    /**
     * 退出方式
     */
    @FXML
    private FXToggleGroup exitMode;

    // /**
    //  * 退出方式0
    //  */
    // @FXML
    // private RadioButton exitMode0;

    /**
     * 退出方式1
     */
    @FXML
    private RadioButton exitMode1;

    /**
     * 退出方式2
     */
    @FXML
    private RadioButton exitMode2;

    /**
     * 记住页面大小
     */
    @FXML
    private FXCheckBox pageSize;

    // /**
    //  * 记住页面拉伸
    //  */
    // @FXML
    // private FXCheckBox pageResize;

    /**
     * 记住页面位置
     */
    @FXML
    private FXCheckBox pageLocation;

    /**
     * 主题
     */
    @FXML
    private ThemeComboBox theme;

    /**
     * 背景色
     */
    @FXML
    private FXColorPicker bgColor;

    /**
     * 前景色
     */
    @FXML
    private FXColorPicker fgColor;

    /**
     * 强调色
     */
    @FXML
    private FXColorPicker accentColor;

    /**
     * 背景色
     */
    @FXML
    private FXHBox bgColorBox;

    /**
     * 前景色
     */
    @FXML
    private FXHBox fgColorBox;

    /**
     * 强调色
     */
    @FXML
    private FXHBox accentColorBox;

    /**
     * 字体大小
     */
    @FXML
    private FontSizeComboBox fontSize;

    /**
     * 字体粗细
     */
    @FXML
    private FontWeightComboBox fontWeight;

    /**
     * 字体名称
     */
    @FXML
    private FontFamilyTextField fontFamily;

    /**
     * 编辑器字体大小
     */
    @FXML
    private FontSizeComboBox editorFontSize;

    /**
     * 编辑器字体粗细
     */
    @FXML
    private FontWeightComboBox editorFontWeight;

    /**
     * 编辑器字体名称
     */
    @FXML
    private FontFamilyTextField editorFontFamily;

    /**
     * 终端字体大小
     */
    @FXML
    private FontSizeComboBox terminalFontSize;

    /**
     * 终端字体粗细
     */
    @FXML
    private FontWeightComboBox terminalFontWeight;

    /**
     * 终端字体名称
     */
    @FXML
    private FontFamilyTextField terminalFontFamily;

    /**
     * 区域
     */
    @FXML
    private LocaleComboBox locale;

    /**
     * 窗口透明度
     */
    @FXML
    private FXSlider opacity;

    // /**
    //  * 标题栏透明度
    //  */
    // @FXML
    // private FXSlider titleBarOpacity;

    //    /**
    //     * x11目录
    //     */
    //    @FXML
    //    private ChooseDirTextField x11Path;

    //    /**
    //     * ssh效率模式
    //     */
    //    @FXML
    //    private FXToggleSwitch efficiencyMode;

    /**
     * 连接后收起左侧
     */
    @FXML
    private FXToggleSwitch hiddenLeftAfterConnected;

    /**
     * 主页布局-分屏
     */
    @FXML
    private RadioButton homeLayoutSplit;

    /**
     * 主页布局-全屏
     */
    @FXML
    private RadioButton homeLayoutFull;

    /**
     * 显示标签序号
     */
    @FXML
    private FXToggleSwitch showTabIndex;

    /**
     * 终端类型-终端
     */
    @FXML
    private ShellTemShellComboBox termType;

    /**
     * 终端引擎
     */
    @FXML
    private ShellTermEngineComboBox termEngine;

    /**
     * 蜂鸣声-终端
     */
    @FXML
    private FXToggleSwitch termBeep;

    /**
     * 最大行数-终端
     */
    @FXML
    private NumberTextField termMaxLineCount;

    /**
     * 选中时复制-终端
     */
    @FXML
    private FXToggleSwitch termCopyOnSelected;

    /**
     * 刷新率-终端
     */
    @FXML
    private ShellTermFpsComboBox termFps;

    /**
     * 光标样式-终端
     */
    @FXML
    private ShellTermCursorStyleComboBox termCursorStyle;

    /**
     * 光标闪烁-终端
     */
    @FXML
    private ShellTermCursorBlinkComboBox termCursorBlinks;

    /**
     * 使用抗锯齿-终端
     */
    @FXML
    private FXToggleSwitch termUseAntialiasing;

    /**
     * 解析超链接-终端
     */
    @FXML
    private FXToggleSwitch termParseHyperlink;

    // 旧版终端背景图设置已废弃，UI 和运行时均已注释
    // /**
    //  * 背景图片-终端
    //  */
    // @FXML
    // private ChooseFileTextField termBackgroundImage;

    /**
     * 主窗口背景图片
     */
    @FXML
    private ShellBackgroundPathField windowBackgroundImage;

    /**
     * 主窗口背景图片透明度
     */
    @FXML
    private FXSlider windowBackgroundOpacity;

    /**
     * 主窗口背景图片填充模式
     */
    @FXML
    private ShellBackgroundFillModeComboBox windowBackgroundFillMode;

    /**
     * 是否启用背景图
     */
    @FXML
    private FXToggleSwitch enableBackgroundImage;

    /**
     * 是否启用背景图轮播
     */
    @FXML
    private FXToggleSwitch windowBackgroundCarousel;

    /**
     * 背景图轮播间隔（秒）
     */
    @FXML
    private NumberTextField windowBackgroundCarouselInterval;

    /**
     * 当前背景路径是否为文件夹，用于控制轮播选项是否可用
     */
    private final BooleanProperty backgroundCarouselAvailable = new SimpleBooleanProperty(false);

    /**
     * 背景图其他设置容器，启用开关关闭时禁用
     */
    @FXML
    private FXVBox backgroundSettingsBox;

    ///**
    // * 鼠标中键粘贴-终端
    // */
    //@FXML
    //private FXToggleSwitch termPasteByMiddle;

    /**
     * 键加载限制，redis
     */
    @FXML
    private NumberTextField keyLoadLimit;

    /**
     * 节点加载，zookeeper
     */
    @FXML
    private FXToggleGroup loadMode;

    /**
     * 节点加载方式0，zookeeper
     */
    @FXML
    private RadioButton loadMode0;

    /**
     * 节点加载方式1，zookeeper
     */
    @FXML
    private RadioButton loadMode1;

    /**
     * ZK连接后加载方式2，zookeeper
     */
    @FXML
    private RadioButton loadMode2;

    /**
     * 节点视图，zookeeper
     */
    @FXML
    private FXToggleGroup viewport;

    /**
     * 节点视图0，zookeeper
     */
    @FXML
    private RadioButton viewport0;

    /**
     * 节点视图1，zookeeper
     */
    @FXML
    private RadioButton viewport1;

    /**
     * 节点视图，etcd
     */
    @FXML
    private FXToggleGroup etcdViewport;

    /**
     * 节点视图0，etcd
     */
    @FXML
    private RadioButton etcdViewport0;

    /**
     * 节点视图1，etcd
     */
    @FXML
    private RadioButton etcdViewport1;

    //    /**
    //     * 内容视图，zookeeper
    //     */
    //    @FXML
    //    private FXToggleGroup zkContentViewport;
    //
    //    /**
    //     * 内容视图0，zookeeper
    //     */
    //    @FXML
    //    private RadioButton zkContentViewport0;
    //
    //    /**
    //     * 内容视图1，zookeeper
    //     */
    //    @FXML
    //    private RadioButton zkContentViewport1;
    //
    //    ///**
    // * 节点自动认证，zookeeper
    // */
    //@FXML
    // private FXCheckBox authMode;

    /**
     * 节点加载限制，zookeeper
     */
    @FXML
    private NumberTextField nodeLoadLimit;

    /**
     * 配置对象
     */
    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 配置持久化对象
     */
    private final ShellSettingStore settingStore = ShellSettingStore.INSTANCE;

    /**
     * 快捷键配置
     */
    private final ShellShortcut shortcutSetting = ShellShortcutStore.SHORTCUT;

    /**
     * 快捷键配置存储
     */
    private final ShellShortcutStore shortcutStore = ShellShortcutStore.INSTANCE;

    /**
     * 是否初始化完毕，初始化完毕后实时生效
     */
    private boolean initReady = false;

    /**
     * 同步-类型
     */
    @FXML
    private ShellSyncTypeCombobox syncType;

    /**
     * 同步-token
     */
    @FXML
    private PasswordTextField syncToken;

    /**
     * 同步-id
     */
    @FXML
    private ClearableTextField syncId;

    /**
     * 同步-密钥
     */
    @FXML
    private CheckBox syncKey;

    /**
     * 同步-分组
     */
    @FXML
    private CheckBox syncGroup;

    /**
     * 同步-片段
     */
    @FXML
    private CheckBox syncSnippet;

    /**
     * 同步-连接
     */
    @FXML
    private CheckBox syncConnect;

    /**
     * 同步-快捷键
     */
    @FXML
    private CheckBox syncShortcut;

    /**
     * 同步-更新时间
     */
    @FXML
    private FXLabel syncTime;

    /**
     * 启用快捷键
     */
    @FXML
    private FXToggleSwitch enableShortcutKey;

    /**
     * 图形模式
     */
    @FXML
    private ShellGraphicModeComboBox graphicMode;

    /**
     * 内存模式
     */
    @FXML
    private ShellMemoryModeComboBox memoryMode;

    /**
     * 图标颜色模式
     */
    @FXML
    private ShellIconColorComboBox iconColor;

    /**
     * x11，端口
     */
    @FXML
    private NumberTextField x11Port;

    /**
     * x11，认证
     */
    @FXML
    private PasswordTextField x11Auth;

    /**
     * x11，glx模式
     */
    @FXML
    private FXCheckBox x11Glx;

    /**
     * x11，本地模式
     */
    @FXML
    private FXCheckBox x11Local;

    /**
     * x11，点击获得焦点
     */
    @FXML
    private FXCheckBox x11FocusOnClick;

    /**
     * x11，单窗口模式
     */
    @FXML
    private FXCheckBox x11SingleWindow;

    /**
     * x11按钮
     */
    @FXML
    private FXButton x11Btn;

    /**
     * x11状态
     */
    @FXML
    private FXLabel x11Status;

    /**
     * 检查更新-当前版本
     */
    @FXML
    private FXLabel updateCurrentVersion;

    /**
     * 检查更新-最新版本
     */
    @FXML
    private FXLabel updateLatestVersion;

    /**
     * 检查更新-提醒设置
     */
    @FXML
    private FXComboBox<String> updateReminder;

    /**
     * 检查更新按钮
     */
    @FXML
    private FXButton updateCheckButton;

    /**
     * 前往最新版本按钮
     */
    @FXML
    private FXButton updateOpenButton;

    /**
     * 检查更新页面是否已完成初始化，避免下拉框初始化时触发保存
     */
    private boolean updateReady;

    /**
     * 检查更新是否正在执行
     */
    private boolean updateChecking;

    /**
     * 提醒设置是否被用户修改
     */
    private boolean updateReminderChanged;

    /**
     * 当前检查结果
     */
    private ShellVersionChecker.CheckResult updateResult;

    /**
     * 窗口首次显示时需要定位的设置项
     */
    private static String pendingSettingItem;

    /**
     * 请求设置窗口打开后定位到指定设置项
     *
     * @param item 设置项
     */
    public static void requestSettingItem(String item) {
        pendingSettingItem = item;
    }

    /**
     * 定位到指定设置项
     *
     * @param item 设置项
     */
    public void selectSettingItem(String item) {
        if (this.settingTreeView != null) {
            this.settingTreeView.selectItem(item);
        }
    }

    /**
     * 窗口首次显示后是否需要提示发现新版本
     */
    private static boolean pendingUpdateNotice;

    /**
     * 请求设置窗口显示后提示发现新版本
     */
    public static void requestUpdateNotice() {
        pendingUpdateNotice = true;
    }

    /**
     * 提示发现新版本
     */
    public void showUpdateNotice() {
        MessageBox.info(ShellI18nHelper.updateFound(), this.getWindow());
    }

    /**
     * 使用最近一次检测结果刷新检查更新页面
     */
    public void refreshUpdateResult() {
        ShellVersionChecker.CheckResult cached = ShellVersionChecker.cachedResult();
        if (cached != null) {
            this.applyUpdateResult(cached);
        }
    }

    @Override
    public void onWindowShowing(WindowEvent event) {
        super.onWindowShowing(event);
        try {
            // 应用退出处理
            //            if (this.setting.getExitMode() != null) {
            //                switch (this.setting.getExitMode()) {
            //                    // case 0 -> this.exitMode0.setSelected(true);
            //                    case 1 -> this.exitMode1.setSelected(true);
            //                    default -> this.exitMode2.setSelected(true);
            //                }
            //            }
            this.exitMode1.setSelected(this.setting.isExitAsk());
            this.exitMode2.setSelected(this.setting.isExitDirectly());
            // 记住页面大小处理
            //            if (this.setting.getRememberPageSize() != null) {
            //                this.pageSize.setSelected(this.setting.isRememberPageSize());
            //            }
            this.pageSize.setSelected(this.setting.isRememberPageSize());
            // // 记住页面拉伸处理
            // if (this.setting.getRememberPageResize() != null) {
            //     this.pageResize.setSelected(this.setting.isRememberPageResize());
            // }
            // 记住页面位置处理
            //            if (this.setting.getRememberPageLocation() != null) {
            //                this.pageLocation.setSelected(this.setting.isRememberPageLocation());
            //            }
            this.pageLocation.setSelected(this.setting.isRememberPageLocation());
            // 主题相关处理
            this.theme.select(this.setting.getTheme());
            this.fgColor.setColor(StringUtil.emptyToDefault(this.setting.getFgColor(), this.theme.getFgColorHex()));
            this.bgColor.setColor(StringUtil.emptyToDefault(this.setting.getBgColor(), this.theme.getBgColorHex()));
            this.accentColor.setColor(StringUtil.emptyToDefault(this.setting.getAccentColor(), this.theme.getAccentColorHex()));
            this.initReady = true;
            // 字体相关处理
            this.fontSize.selectSize(this.setting.getFontSize());
            this.fontFamily.selectItem(this.setting.getFontFamily());
            this.fontWeight.selectWeight(this.setting.getFontWeight());
            this.editorFontSize.selectSize(this.setting.getEditorFontSize());
            this.editorFontFamily.selectItem(this.setting.getEditorFontFamily());
            this.editorFontWeight.selectWeight(this.setting.getEditorFontWeight());
            this.terminalFontSize.selectSize(this.setting.getTerminalFontSize());
            this.terminalFontFamily.selectItem(this.setting.getTerminalFontFamily());
            this.terminalFontWeight.selectWeight(this.setting.getTerminalFontWeight());
            // 区域相关处理
            this.locale.select(this.setting.getLocale());
            // 透明度相关处理
            //            if (this.setting.getOpacity() != null) {
            this.opacity.setValue(this.setting.getOpacity());
            //            }
            // if (this.setting.getTitleBarOpacity() != null) {
            //     this.titleBarOpacity.setValue(this.setting.getTitleBarOpacity());
            // }
            //            // x11目录
            //            this.x11Path.setText(this.setting.x11Path());
            // 终端设置
            this.termType.select(this.setting.getTermType());
            this.termEngine.selectEngine(TtyTerminalEngine.of(this.setting.getTerminalEngine()));
            this.termBeep.setSelected(this.setting.isTermBeep());
            this.termFps.selectFps(this.setting.getTermRefreshRate());
            this.termMaxLineCount.setValue(this.setting.getTermMaxLineCount());
            this.windowBackgroundImage.setValue(this.setting.getWindowBackgroundImage());
            this.windowBackgroundOpacity.setValue(this.setting.getWindowBackgroundOpacity());
            this.windowBackgroundFillMode.selectMode(ShellBackgroundFillMode.of(this.setting.getWindowBackgroundFillMode()));
            this.enableBackgroundImage.setSelected(this.setting.isEnableBackgroundImage());
            this.windowBackgroundCarousel.setSelected(this.setting.isWindowBackgroundCarousel());
            this.windowBackgroundCarouselInterval.setValue(this.setting.getWindowBackgroundCarouselInterval());
            this.updateBackgroundCarouselAvailable();
            //this.termPasteByMiddle.setSelected(this.setting.isTermPasteByMiddle());
            this.termCopyOnSelected.setSelected(this.setting.isTermCopyOnSelected());
            this.termParseHyperlink.setSelected(this.setting.isTermParseHyperlink());
            this.termUseAntialiasing.setSelected(this.setting.isTermUseAntialiasing());
            this.termCursorStyle.selectCursorStyle(this.setting.getTermCursorStyle());
            this.termCursorBlinks.selectCursorBlinks(this.setting.getTermCursorBlinks());
            //        // 效率模式
            //        this.efficiencyMode.setSelected(this.setting.isEfficiencyMode());
            // 连接后收起左侧
            this.hiddenLeftAfterConnected.setSelected(this.setting.isHiddenLeftAfterConnected());
            this.homeLayoutFull.setSelected(this.setting.isLayout2());
            this.homeLayoutSplit.setSelected(this.setting.isLayout1());
            this.showTabIndex.setSelected(this.setting.isShowTabIndex());
            // redis
            this.keyLoadLimit.setValue(this.setting.getKeyLoadLimit());
            // zookeeper
            // 节点加载处理
            //            if (this.setting.getLoadMode() != null) {
            //                switch (this.setting.getLoadMode()) {
            //                    case 0 -> this.loadMode0.setSelected(true);
            //                    case 1 -> this.loadMode1.setSelected(true);
            //                    case 2 -> this.loadMode2.setSelected(true);
            //                }
            //            }
            this.loadMode0.setSelected(this.setting.isLoadFirst());
            this.loadMode1.setSelected(this.setting.isLoadAll());
            this.loadMode2.setSelected(this.setting.isLoadRoot());
            // 节点显示处理
            //            if (this.setting.getViewport() != null) {
            //                switch (this.setting.getViewport()) {
            //                    case 0 -> this.viewport0.setSelected(true);
            //                    case 1 -> this.viewport1.setSelected(true);
            //                }
            //            }
            this.viewport0.setSelected(this.setting.isShowNodeName());
            this.viewport1.setSelected(this.setting.isShowNodePath());
            // etcd节点显示处理
            this.etcdViewport0.setSelected(this.setting.isShowEtcdNodeName());
            this.etcdViewport1.setSelected(this.setting.isShowEtcdNodePath());
            // 内容显示处理
            //            if (this.setting.getZkContentViewportViewport() != null) {
            //                switch (this.setting.getZkContentViewportViewport()) {
            //                    case 0 -> this.zkContentViewport0.setSelected(true);
            //                    case 1 -> this.zkContentViewport1.setSelected(true);
            //                }
            //            }
            //            this.zkContentViewport0.setSelected(this.setting.isZkContentListViewport());
            //            this.zkContentViewport1.setSelected(this.setting.isZkContentTreeViewport());
            //// 节点认证处理
            // if (this.setting.getAuthMode() != null) {
            //    this.authMode.setSelected(this.setting.isAutoAuth());
            //}
            // 节点加载限制
            this.nodeLoadLimit.setValue(this.setting.nodeLoadLimit());

            // 同步
            this.syncToken.setValue(this.setting.getSyncToken());
            if (this.setting.isGiteeType()) {
                this.syncType.selectFirst();
            } else if (this.setting.isGithubType()) {
                this.syncType.select(1);
            }
            this.syncId.setText(this.setting.getSyncId());
            this.syncKey.setSelected(this.setting.isSyncKey());
            this.syncGroup.setSelected(this.setting.isSyncGroup());
            this.syncSnippet.setSelected(this.setting.isSyncSnippet());
            this.syncConnect.setSelected(this.setting.isSyncConnect());
            this.syncShortcut.setSelected(this.setting.isSyncShortcut());

            // 启用快捷键
            this.enableShortcutKey.setSelected(this.shortcutSetting.isEnabled());
            this.initShortcutKeyManager();

            // 图形模式
            this.graphicMode.select(this.setting.getGraphicMode());

            // 内存模式
            this.memoryMode.select(this.setting.getMemoryMode());

            // 图标颜色模式
            this.iconColor.select(this.setting.isColorfulIcon() ? 1 : 0);

            // xserver
            this.x11Auth.setText(this.setting.getX11Auth());
            this.x11Port.setValue(this.setting.getX11Port());
            this.x11Glx.setSelected(this.setting.isX11Glx());
            this.x11Local.setSelected(this.setting.isX11Local());
            this.x11FocusOnClick.setSelected(this.setting.isX11FocusOnClick());
            this.x11SingleWindow.setSelected(this.setting.isX11SingleWindow());
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 保存设置并关闭页面
     */
    @FXML
    private void saveSetting() {
        this.doApplySetting(true);
    }

    /**
     * 应用设置但保持当前页面打开，便于快速预览
     */
    @FXML
    private void applySetting() {
        this.doApplySetting(false);
    }

    /**
     * 应用设置
     *
     * @param closeWindow 是否关闭设置页面
     */
    private void doApplySetting(boolean closeWindow) {
        try {
            String locale = this.locale.name();
            Byte fontSize = this.fontSize.byteValue();
            String fontFamily = this.fontFamily.getText();
            short fontWeight = this.fontWeight.getWeight();
            Byte editorFontSize = this.editorFontSize.byteValue();
            int graphicMode = this.graphicMode.getSelectedIndex();
            int memoryMode = this.memoryMode.getSelectedIndex();
            byte iconColorMode = (byte) Math.max(this.iconColor.getSelectedIndex(), 0);
            short editorFontWeight = this.editorFontWeight.getWeight();
            String editorFontFamily = this.editorFontFamily.getText();
            Byte terminalFontSize = this.terminalFontSize.byteValue();
            short terminalFontWeight = this.terminalFontWeight.getWeight();
            String terminalFontFamily = this.terminalFontFamily.getText();
            byte exitMode = Byte.parseByte(this.exitMode.selectedUserData());

            // 提示文字
            String tips = this.checkConfigForRestart();

            // 图形模式
            this.setting.setGraphicMode(graphicMode);
            // 内存模式
            this.setting.setMemoryMode(memoryMode);
            // 图标颜色模式
            this.setting.setIconColorMode(iconColorMode);
            // 终端设置
            this.setting.setTermBeep(this.termBeep.isSelected());
            this.setting.setTermRefreshRate(this.termFps.getFps());
            this.setting.setTermType(this.termType.getSelectedItem());
            this.setting.setTerminalEngine(this.termEngine.getEngine().id());
            if (System.getProperty(TtyTerminalEngine.PROPERTY) == null) {
                TtyTermWidget.setDefaultEngine(this.termEngine.getEngine());
            }
            this.setting.setTermMaxLineCount(this.termMaxLineCount.getIntValue());
            //this.setting.setTermPasteByMiddle(this.termPasteByMiddle.isSelected());
            this.setting.setTermCopyOnSelected(this.termCopyOnSelected.isSelected());
            this.setting.setTermParseHyperlink(this.termParseHyperlink.isSelected());
            this.setting.setTermCursorStyle(this.termCursorStyle.getCursorStyle());
            this.setting.setTermCursorBlinks(this.termCursorBlinks.getCursorBlinks());
            this.setting.setTermUseAntialiasing(this.termUseAntialiasing.isSelected());
            String windowBackgroundImage = this.windowBackgroundImage.getTextTrim();
            String oldWindowBackgroundImage = this.setting.getWindowBackgroundImage();
            boolean backgroundPathChanged = !Objects.equals(oldWindowBackgroundImage, windowBackgroundImage);
            boolean backgroundFolder = ShellBackgroundImageUtil.isDirectory(windowBackgroundImage);
            boolean oldCarousel = this.setting.isWindowBackgroundCarousel();
            this.setting.setWindowBackgroundImage(windowBackgroundImage);
            this.setting.setWindowBackgroundOpacity((int) this.windowBackgroundOpacity.getValue());
            ShellBackgroundFillMode fillMode = this.windowBackgroundFillMode.value();
            this.setting.setWindowBackgroundFillMode((fillMode == null ? ShellBackgroundFillMode.FIT : fillMode).id());
            this.setting.setEnableBackgroundImage(this.enableBackgroundImage.isSelected());
            // 轮播仅在背景为文件夹时生效
            boolean carousel = backgroundFolder && this.windowBackgroundCarousel.isSelected();
            this.setting.setWindowBackgroundCarousel(carousel);
            this.setting.setWindowBackgroundCarouselInterval(
                    ShellBackgroundImageUtil.normalizeCarouselInterval(this.windowBackgroundCarouselInterval.getIntValue()));
            // 背景路径变化或不再使用文件夹时，重置当前轮播文件与轮播时间
            if (backgroundPathChanged || !backgroundFolder) {
                this.setting.setWindowBackgroundCarouselFile(null);
                this.setting.setWindowBackgroundCarouselTime(null);
            } else if (!oldCarousel && carousel) {
                // 新开启轮播时重新计时，避免立即切换到下一张
                this.setting.setWindowBackgroundCarouselTime(null);
            }
            // 背景图片失效提示
            if (StringUtil.isNotBlank(windowBackgroundImage) && backgroundFolder
                    && !ShellBackgroundImageUtil.hasImages(windowBackgroundImage)) {
                MessageBox.warn(ShellI18nHelper.backgroundFolderEmpty(), this.getWindow());
            } else if (StringUtil.isNotBlank(windowBackgroundImage) && this.setting.isWindowBackgroundImageInvalid()) {
                MessageBox.warn(ShellI18nHelper.connectTip7(), this.getWindow());
            }
            // 字体相关
            this.setting.setFontSize(fontSize);
            this.setting.setFontFamily(fontFamily);
            this.setting.setFontWeight(fontWeight);
            this.setting.setEditorFontSize(editorFontSize);
            this.setting.setEditorFontFamily(editorFontFamily);
            this.setting.setEditorFontWeight(editorFontWeight);
            this.setting.setTerminalFontSize(terminalFontSize);
            this.setting.setTerminalFontFamily(terminalFontFamily);
            this.setting.setTerminalFontWeight(terminalFontWeight);
            // 主题相关
            this.setting.setTheme(this.theme.name());
            this.setting.setBgColor(this.bgColor.getColor());
            this.setting.setFgColor(this.fgColor.getColor());
            this.setting.setAccentColor(this.accentColor.getColor());
            // 区域相关处理
            this.setting.setLocale(locale);
            //            // x11目录
            //            this.setting.setX11Path(this.x11Path.getText());
            // 透明度相关处理
            this.setting.setOpacity((float) this.opacity.getValue());
            // this.setting.setTitleBarOpacity((float) this.titleBarOpacity.getValue());
            // 页面设置
            this.setting.setRememberPageSize((byte) (this.pageSize.isSelected() ? 1 : 0));
            // this.setting.setRememberPageResize((byte) (this.pageResize.isSelected() ? 1 : 0));
            this.setting.setRememberPageLocation((byte) (this.pageLocation.isSelected() ? 1 : 0));
            this.setting.setExitMode(exitMode);
            // 其他设置
            //            this.setting.setEfficiencyMode(this.efficiencyMode.isSelected());
            this.setting.setShowTabIndex(this.showTabIndex.isSelected());
            this.setting.setLayout(this.homeLayoutFull.isSelected() ? 2 : 1);
            this.shortcutSetting.setEnabled(this.enableShortcutKey.isSelected());
            this.shortcutSetting.setKeyMapsJson(this.shortcutKeyManager.toJson());
            this.setting.setHiddenLeftAfterConnected(this.hiddenLeftAfterConnected.isSelected());
            // redis
            int keyLoadLimit = this.keyLoadLimit.getIntValue();
            this.setting.setKeyLoadLimit(keyLoadLimit);
            // zookeeper
            int nodeLoadLimit = this.nodeLoadLimit.getIntValue();
            byte loadMode = Byte.parseByte(this.loadMode.selectedUserData());
            byte viewport = Byte.parseByte(this.viewport.selectedUserData());
            byte etcdViewport = Byte.parseByte(this.etcdViewport.selectedUserData());
            //            byte zkContentViewport = Byte.parseByte(this.zkContentViewport.selectedUserData());
            this.setting.setLoadMode(loadMode);
            this.setting.setViewport(viewport);
            this.setting.setEtcdViewport(etcdViewport);
            this.setting.setNodeLoadLimit(nodeLoadLimit);
            //            this.setting.setZkContentViewport(zkContentViewport);
            // xserver
            this.applyX11();
            // 同步
            this.applySync();
            // 检查更新提醒设置（仅在用户修改后覆盖当前剩余时间）
            if (this.updateReminderChanged) {
                this.applyUpdateReminder();
                this.updateReminderChanged = false;
            }
            // 更新设置
            if (this.shortcutStore.replace(this.shortcutSetting) && this.settingStore.update(this.setting)) {
                ShellEventUtil.settingChanged();
                // 应用区域配置
                I18nManager.apply(this.setting.getLocale());
                // 应用字体配置
                FontManager.apply(this.setting.fontConfig());
                // 应用主题配置
                ThemeManager.apply(this.setting.themeConfig());
                // 应用图标颜色配置
                SVGGlyph.setGlobalColorful(this.setting.isColorfulIcon());
                // 应用透明度配置
                OpacityManager.apply(this.setting.opacityConfig());
                // 保存时提示重启
                if (StringUtil.isNotBlank(tips) && MessageBox.confirm(tips, this.getWindow())) {
                    ShellProcessUtil.restartApplication();
                }
                // 保存时关闭窗口；应用时保持窗口打开
                if (closeWindow) {
                    this.closeWindow();
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 检查重启软件配置
     *
     * @return 结果
     */
    private String checkConfigForRestart() {
        String locale = this.locale.name();
        if (!Objects.equals(this.setting.getLocale(), locale)) {
            return I18nHelper.restartTip1();
        }
        int graphicMode = this.graphicMode.getSelectedIndex();
        if (!Objects.equals(this.setting.getGraphicMode(), graphicMode)) {
            return I18nHelper.restartTip1();
        }
        int memoryMode = this.memoryMode.getSelectedIndex();
        if (!Objects.equals(this.setting.getMemoryMode(), memoryMode)) {
            return I18nHelper.restartTip1();
        }
        int layout = this.homeLayoutFull.isSelected() ? 2 : 1;
        if (this.setting.getLayout() != layout) {
            return I18nHelper.restartTip1();
        }
        return "";
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 启用背景图开关联动其他背景设置
        if (this.backgroundSettingsBox != null && this.enableBackgroundImage != null) {
            this.backgroundSettingsBox.disableProperty().bind(this.enableBackgroundImage.selectedProperty().not());
        }
        // 选择文件夹时才启用轮播选项，关闭轮播时禁用轮播间隔
        if (this.windowBackgroundCarousel != null && this.windowBackgroundCarouselInterval != null) {
            this.windowBackgroundCarousel.disableProperty().bind(this.backgroundCarouselAvailable.not());
            this.windowBackgroundCarouselInterval.disableProperty().bind(
                    this.backgroundCarouselAvailable.not().or(this.windowBackgroundCarousel.selectedProperty().not()));
        }
        if (this.windowBackgroundImage != null) {
            this.windowBackgroundImage.textProperty().addListener(
                    (observable, oldValue, newValue) -> this.updateBackgroundCarouselAvailable());
        }
        BooleanBinding shortcutControlsDisabled = this.enableShortcutKey.selectedProperty().not();
        this.shortcutKeyMapComboBox.disableProperty().bind(shortcutControlsDisabled);
        this.copyShortcutKeyMapButton.disableProperty().bind(shortcutControlsDisabled);
        this.resetShortcutKeyMapButton.disableProperty().bind(shortcutControlsDisabled);
        this.deleteShortcutKeyMapButton.disableProperty().bind(shortcutControlsDisabled);
        this.shortcutKeyTableView.disableProperty().bind(shortcutControlsDisabled);
        this.enableShortcutKey.selectedChanged((observableValue, oldValue, newValue) -> {
            if (!newValue) {
                this.shortcutKeyTableView.cancelEditing();
            }
        });
        this.shortcutKeyMapComboBox.selectedItemChanged((observableValue, oldValue, newValue) -> {
            if (this.shortcutKeyManager != null && newValue != null) {
                this.shortcutKeyTableView.cancelEditing();
                this.shortcutKeyManager.select(newValue.getId());
                this.shortcutKeyTableView.refreshItems();
            }
        });
        this.fgColorBox.disableProperty().bind(this.accentColorBox.disabledProperty());
        this.bgColorBox.disableProperty().bind(this.accentColorBox.disabledProperty());
        this.theme.selectedItemChanged((observableValue, number, t1) -> {
            if (t1 == null || this.theme == null) {
                return;
            }
            this.accentColorBox.setDisable(this.theme.isSystem());
            this.fgColor.setValue(t1.getForegroundColor());
            this.bgColor.setValue(t1.getBackgroundColor());
            this.accentColor.setValue(t1.getAccentColor());
            if (this.initReady) {
                this.applyAndSave();
            }
        });
        this.fgColor.valueProperty().addListener((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.bgColor.valueProperty().addListener((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.accentColor.valueProperty().addListener((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.fontSize.selectedItemChanged((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.fontFamily.selectedItemChanged(val -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.fontWeight.selectedItemChanged((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.editorFontSize.selectedItemChanged((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.editorFontFamily.selectedItemChanged(val -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.editorFontWeight.selectedItemChanged((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.terminalFontSize.selectedItemChanged((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.terminalFontFamily.selectedItemChanged(val -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        this.terminalFontWeight.selectedItemChanged((obs, old, val) -> {
            if (this.initReady && val != null) {
                this.applyAndSave();
            }
        });
        if (!this.theme.isSystem()) {
            this.accentColorBox.enable();
        }
        this.updateReminder.selectedItemChanged((observable, oldValue, newValue) -> {
            if (this.updateReady && newValue != null) {
                this.updateReminderChanged = true;
            }
        });
        this.settingTreeView.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue instanceof SettingLeftTreeItem item && "update_box".equals(item.getItemId())) {
                this.ensureUpdateChecked();
            }
        });
    }

    /**
     * 立即应用并保存设置
     */
    private void applyAndSave() {
        this.setting.setTheme(this.theme.name());
        this.setting.setBgColor(this.bgColor.getColor());
        this.setting.setFgColor(this.fgColor.getColor());
        this.setting.setAccentColor(this.accentColor.getColor());
        ThemeManager.apply(this.setting.themeConfig());

        this.setting.setFontSize(this.fontSize.byteValue());
        this.setting.setFontFamily(this.fontFamily.getText());
        this.setting.setFontWeight(this.fontWeight.getWeight());
        this.setting.setEditorFontSize(this.editorFontSize.byteValue());
        this.setting.setEditorFontFamily(this.editorFontFamily.getText());
        this.setting.setEditorFontWeight(this.editorFontWeight.getWeight());
        this.setting.setTerminalFontSize(this.terminalFontSize.byteValue());
        this.setting.setTerminalFontFamily(this.terminalFontFamily.getText());
        this.setting.setTerminalFontWeight(this.terminalFontWeight.getWeight());
        this.settingStore.replace(this.setting);
        FontManager.apply(this.setting.fontConfig());
    }

    /**
     * 初始化检查更新页面。
     */
    private void initUpdatePage() {
        Project project = Project.load();
        this.updateCurrentVersion.setText(ShellI18nHelper.updateCurrentVersion("v" + project.getVersion()));
        this.updateLatestVersion.setText(ShellI18nHelper.updateLatestVersion(ShellI18nHelper.updateUnchecked()));
        this.updateOpenButton.setDisable(false);
        this.updateReminder.getItems().setAll(
                ShellI18nHelper.updateStartup(),
                ShellI18nHelper.updateIgnoreDay(),
                ShellI18nHelper.updateIgnoreWeek(),
                ShellI18nHelper.updateIgnoreMonth(),
                ShellI18nHelper.updateForever());
        this.updateReady = false;
        String reminder = this.setting.getVersionCheckReminder();
        if ("always".equals(reminder)) {
            this.updateReminder.select(0);
        } else if ("day".equals(reminder)) {
            this.updateReminder.select(1);
        } else if ("week".equals(reminder)) {
            this.updateReminder.select(2);
        } else if ("month".equals(reminder)) {
            this.updateReminder.select(3);
        } else if ("off".equals(reminder)) {
            this.updateReminder.select(4);
        } else {
            this.updateReminder.select(4);
        }
        this.updateReady = true;
        this.updateReminderChanged = false;

        ShellVersionChecker.CheckResult cached = ShellVersionChecker.cachedResult();
        if (cached != null) {
            this.applyUpdateResult(cached);
        }
    }

    /**
     * 进入检查更新页面时检测新版本，已有检测结果时直接复用。
     */
    private void ensureUpdateChecked() {
        ShellVersionChecker.CheckResult cached = ShellVersionChecker.cachedResult();
        if (cached != null) {
            this.applyUpdateResult(cached);
        } else {
            this.checkUpdate();
        }
    }

    /**
     * 手动检查最新版本。
     */
    @FXML
    private void checkUpdate() {
        if (this.updateChecking) {
            return;
        }
        this.updateChecking = true;
        this.updateCheckButton.setDisable(true);
        this.updateCheckButton.setText(ShellI18nHelper.updateChecking());
        this.updateLatestVersion.setText(ShellI18nHelper.updateLatestVersion(ShellI18nHelper.updateChecking()));
        ShellVersionChecker.checkAsync(true, result -> FXUtil.runLater(() -> this.applyUpdateResult(result)));
    }

    /**
     * 应用检查结果。
     *
     * @param result 检查结果
     */
    private void applyUpdateResult(ShellVersionChecker.CheckResult result) {
        this.updateChecking = false;
        this.updateResult = result;
        this.updateCheckButton.setDisable(false);
        this.updateCheckButton.setText(ShellI18nHelper.updateCheck());
        this.updateOpenButton.setDisable(false);
        if (result == null || !result.success() || result.latestVersion() == null) {
            this.updateLatestVersion.setText(ShellI18nHelper.updateLatestVersion(ShellI18nHelper.updateFailed()));
            return;
        }
        this.updateLatestVersion.setText(ShellI18nHelper.updateLatestVersion("v" + result.latestVersion()));
    }

    /**
     * 打开最新版本发布地址。
     */
    @FXML
    private void openLatestRelease() {
        String url = this.updateResult != null && this.updateResult.success()
                && StringUtil.isNotBlank(this.updateResult.releaseUrl())
                ? this.updateResult.releaseUrl()
                : Project.load().getReleaseUrl();
        FXUtil.open(url);
    }

    /**
     * 将检查更新提醒设置写入配置对象。
     */
    private void applyUpdateReminder() {
        int index = this.updateReminder.getSelectedIndex();
        if (index < 0) {
            return;
        }
        switch (index) {
            case 1 -> this.setting.setVersionCheckReminder("day");
            case 2 -> this.setting.setVersionCheckReminder("week");
            case 3 -> this.setting.setVersionCheckReminder("month");
            case 4 -> this.setting.setVersionCheckReminder("off");
            default -> this.setting.setVersionCheckReminder("always");
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        boolean updateNotice = pendingUpdateNotice;
        pendingUpdateNotice = false;
        SettingLeftTreeView treeView = this.mainPane.getLeftTreeView();
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.base(), "ssh_box"));
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.terminal(), "term_box"));
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.window(), "window_box"));
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.shortcutKey(), "shortcut_box"));
        treeView.addItem(SettingLeftTreeItemValue.of(ShellI18nHelper.backgroundTab(), "background_box"));

        // 同步
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.sync(), "sync_box"));

        // redis
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.redis(), "redis_box"));
        // zookeeper
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.zk(), "zk_box"));
        // etcd
        treeView.addItem(SettingLeftTreeItemValue.of(ShellI18nHelper.etcdTitle(), "etcd_box"));
        // xserver
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.xserver(), "xserver_box"));

        SettingLeftTreeItem fontItem = treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.font(), "font_box"));
        fontItem.addItem(SettingLeftTreeItemValue.of(I18nHelper.general(), "font_general_box"));
        fontItem.addItem(SettingLeftTreeItemValue.of(I18nHelper.editor(), "font_editor_box"));
        fontItem.addItem(SettingLeftTreeItemValue.of(I18nHelper.terminal(), "font_terminal_box"));

        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.theme(), "theme_box"));
        treeView.addItem(SettingLeftTreeItemValue.of(I18nHelper.locale(), "locale_box"));
        treeView.addItem(SettingLeftTreeItemValue.of(ShellI18nHelper.updateTab(), "update_box"));
        String pendingItem = pendingSettingItem;
        pendingSettingItem = null;
        treeView.selectItem(pendingItem == null ? "ssh_box" : pendingItem);
        //// linux隐藏x11
        //if (OSUtil.isLinux()) {
        //    NodeGroupUtil.disappear(this.getStage(), "x11");
        //}

        // 更新同步信息
        this.updateSyncInfo();
        // 初始化检查更新页面并异步检查最新版本
        this.initUpdatePage();
        super.onWindowShown(event);
        this.stage.hideOnEscape();
        if (updateNotice) {
            FXUtil.runLater(this::showUpdateNotice);
        }
    }

    /**
     * 重置前景色
     */
    @FXML
    private void resetFgColor() {
        this.fgColor.setValue(this.theme.getValue().getForegroundColor());
    }

    /**
     * 重置背景色
     */
    @FXML
    private void resetBgColor() {
        this.bgColor.setValue(this.theme.getValue().getBackgroundColor());
    }

    /**
     * 重置强调色
     */
    @FXML
    private void resetAccentColor() {
        this.accentColor.setValue(this.theme.getValue().getAccentColor());
    }

    /**
     * 重置区域
     */
    @FXML
    private void resetLocale() {
        this.locale.select((String) null);
    }

    /**
     * 重置透明度
     */
    @FXML
    private void resetOpacity() {
        this.opacity.setValue(OpacityManager.defaultOpacity * 100);
    }

    /**
     * 重置主窗口背景图片透明度
     */
    @FXML
    private void resetWindowBackgroundOpacity() {
        this.windowBackgroundOpacity.setValue(75);
    }

    /**
     * 重置主窗口背景图片填充模式为适合
     */
    @FXML
    private void resetWindowBackgroundFillMode() {
        this.windowBackgroundFillMode.selectMode(ShellBackgroundFillMode.FIT);
    }

    /**
     * 重置主窗口背景图轮播间隔
     */
    @FXML
    private void resetWindowBackgroundCarouselInterval() {
        this.windowBackgroundCarouselInterval.setValue(ShellBackgroundImageUtil.DEFAULT_CAROUSEL_INTERVAL_SECONDS);
    }

    /**
     * 根据当前背景路径是否为文件夹更新轮播选项可用状态
     */
    private void updateBackgroundCarouselAvailable() {
        if (this.windowBackgroundImage == null) {
            return;
        }
        this.backgroundCarouselAvailable.set(ShellBackgroundImageUtil.isDirectory(this.windowBackgroundImage.getTextTrim()));
    }

    // /**
    //  * 重置标题栏透明度
    //  */
    // @FXML
    // private void resetTitleBarOpacity() {
    //     this.titleBarOpacity.setValue(OpacityManager.defaultOpacity * 100);
    // }

    @Override
    public String getViewTitle() {
        return I18nHelper.settingTitle();
    }

    /**
     * 重置字体名称
     */
    @FXML
    private void resetFontFamily() {
        this.fontFamily.selectItem(AppSetting.defaultFontFamily());
    }

    /**
     * 重置字体大小
     */
    @FXML
    private void resetFontSize() {
        this.fontSize.selectSize(AppSetting.defaultFontSize());
    }

    /**
     * 重置字体粗细
     */
    @FXML
    private void resetFontWeight() {
        this.fontWeight.selectWeight(AppSetting.defaultFontWeight());
    }

    /**
     * 重置编辑器字体
     */
    @FXML
    private void resetEditorFontFamily() {
        this.editorFontFamily.selectItem(AppSetting.defaultEditorFontFamily());
    }

    /**
     * 重置编辑器字体大小
     */
    @FXML
    private void resetEditorFontSize() {
        this.editorFontSize.selectSize(AppSetting.defaultEditorFontSize());
    }

    /**
     * 重置编辑器字体粗细
     */
    @FXML
    private void resetEditorFontWeight() {
        this.editorFontWeight.selectWeight(AppSetting.defaultEditorFontWeight());
    }

    /**
     * 重置终端字体
     */
    @FXML
    private void resetTerminalFontFamily() {
        this.terminalFontFamily.selectItem(AppSetting.defaultTerminalFontFamily());
    }

    /**
     * 重置终端字体大小
     */
    @FXML
    private void resetTerminalFontSize() {
        this.terminalFontSize.selectSize(AppSetting.defaultTerminalFontSize());
    }

    /**
     * 重置终端字体粗细
     */
    @FXML
    private void resetTerminalFontWeight() {
        this.terminalFontWeight.selectWeight(AppSetting.defaultTerminalFontWeight());
    }

    //    @FXML
    //    private void chooseX11Path() {
    //        File dir = null;
    //        if (OSUtil.isWindows()) {
    //            String initDir;
    //            if (FileUtil.exists("C:/Program Files/VcXsrv")) {
    //                initDir = "C:/Program Files/VcXsrv";
    //            } else {
    //                initDir = FXChooserHelper.HOME_DIR.getPath();
    //            }
    //            dir = FXChooserHelper.choose(I18nHelper.pleaseSelectDirectory(), initDir, null);
    //
    //        } else if (OSUtil.isMacOS()) {
    //            String initDir;
    //            if (FileUtil.exists("/opt/X11")) {
    //                initDir = "/opt/X11";
    //            } else {
    //                initDir = FXChooserHelper.HOME_DIR.getPath();
    //            }
    //            dir = FXChooserHelper.choose(I18nHelper.pleaseSelectDirectory(), initDir, null);
    //        }
    //        if (dir != null && dir.isDirectory() && dir.exists()) {
    //            this.x11Path.setText(dir.getPath());
    //        }
    //    }

    /**
     * 测试bash路径
     */
    @FXML
    private void testBashPath() {
        String bash = this.termType.getSelectedItem();
        if (OSUtil.isWindows()) {
            String result = null;
            // git-bash
            if (bash.contains("git-bash")) {
                String filePath = "C:\\Program Files\\Git\\bin\\bash.exe";
                String filePath2 = "C:\\Program Files (x86)\\Git\\bin\\bash.exe";
                if (FileUtil.exists(filePath) || FileUtil.exists(filePath2)) {
                    result = "find";
                }
            } else if (bash.contains("git-sh")) {
                String filePath = "C:\\Program Files\\Git\\bin\\sh.exe";
                String filePath2 = "C:\\Program Files (x86)\\Git\\bin\\sh.exe";
                if (FileUtil.exists(filePath) || FileUtil.exists(filePath2)) {
                    result = "find";
                }
            } else if (bash.contains("msys2-bash")) {
                String filePath = "C:\\msys64\\usr\\bin\\bash.exe";
                if (FileUtil.exists(filePath)) {
                    result = "find";
                }
            } else if (bash.contains("cygwin-bash")) {
                String filePath = "C:\\cygwin64\\bin\\bash.exe";
                String filePath2 = "C:\\cygwin\\bin\\bash.exe";
                if (FileUtil.exists(filePath) || FileUtil.exists(filePath2)) {
                    result = "find";
                }
            } else {// cmd、powershell
                result = RuntimeUtil.execForStr("where " + bash);
            }
            if (StringUtil.isNotBlank(result)) {
                MessageBox.info(I18nHelper.testSuccess(), this.getWindow());
            } else {
                MessageBox.warn(I18nHelper.testFailed(), this.getWindow());
            }
        } else {
            String result = RuntimeUtil.execForStr("which " + bash);
            if (StringUtil.isNotBlank(result) && !StringUtil.containsAnyIgnoreCase(result, "not found")) {
                MessageBox.info(I18nHelper.testSuccess(), this.getWindow());
            } else {
                MessageBox.warn(I18nHelper.testFailed(), this.getWindow());
            }
        }
    }

    //    @FXML
    //    private void testX11Path() {
    //        String dir = this.x11Path.getText();
    //        // 寻找存在的二进制命令
    //        String bin;
    //        if (OSUtil.isWindows()) {
    //            // 寻找存在的二进制命令
    //            bin = ShellX11Util.findExist(dir, setting.x11Binary());
    //        } else {
    //            bin = ShellX11Util.findExist(dir, "/bin/", setting.x11Binary());
    //        }
    //        if (bin != null) {
    //            MessageBox.info(I18nHelper.testSuccess());
    //        } else {
    //            MessageBox.warn(I18nHelper.testFailed());
    //        }
    //    }

    /**
     * 初始化同步信息
     */
    private void initSync() {
        if (this.syncToken.isEmpty()) {
            this.syncToken.requestFocus();
            MessageBox.warn(I18nHelper.pleaseInputContent(), this.getWindow());
            return;
        }
        this.applySync();
        this.settingStore.replace(this.setting);
    }

    /**
     * 执行更新
     */
    @FXML
    private void doSync() {
        this.initSync();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellSyncManager.doSync();
                this.updateSyncInfo();
            } catch (Exception ex) {
                JulLog.warn("do sync error", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 初始化快捷键方案
     */
    private void initShortcutKeyManager() {
        this.shortcutKeyManager = ShellShortcutManager.load(this.shortcutSetting);
        this.shortcutKeyTableView.setManager(this.shortcutKeyManager);
        this.shortcutKeyTableView.setKeyMapChanged(keyMap -> this.shortcutKeyMapComboBox.refreshItems());
        this.shortcutKeyMapComboBox.setManager(this.shortcutKeyManager);
    }

    /**
     * 复制快捷键方案
     */
    @FXML
    private void copyShortcutKeyMap() {
        this.shortcutKeyTableView.cancelEditing();
        this.shortcutKeyManager.duplicateSelected();
        this.shortcutKeyMapComboBox.refreshItems();
        this.shortcutKeyTableView.refreshItems();
    }

    /**
     * 恢复快捷键方案
     */
    @FXML
    private void resetShortcutKeyMap() {
        this.shortcutKeyTableView.cancelEditing();
        if (this.shortcutKeyManager.getSelectedKeyMap().isBuiltIn()) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.shortcutResetTitle(),
                ShellI18nHelper.shortcutResetConfirm(this.shortcutKeyManager.getSelectedKeyMap().getName()),
                this.getWindow())) {
            return;
        }
        if (this.shortcutKeyManager.restoreSelected()) {
            this.shortcutKeyMapComboBox.refreshItems();
            this.shortcutKeyTableView.refreshItems();
        }
    }

    /**
     * 删除快捷键方案
     */
    @FXML
    private void deleteShortcutKeyMap() {
        this.shortcutKeyTableView.cancelEditing();
        if (this.shortcutKeyManager.getSelectedKeyMap().isBuiltIn()) {
            return;
        }
        if (!MessageBox.confirm(ShellI18nHelper.shortcutDeleteTitle(),
                ShellI18nHelper.shortcutDeleteConfirm(this.shortcutKeyManager.getSelectedKeyMap().getName()),
                this.getWindow())) {
            return;
        }
        if (this.shortcutKeyManager.deleteSelected()) {
            this.shortcutKeyMapComboBox.refreshItems();
            this.shortcutKeyTableView.refreshItems();
        }
    }

    /**
     * 清除更新
     */
    @FXML
    private void clearSync() {
        if (!MessageBox.confirm(I18nHelper.clearSyncData(), this.getWindow())) {
            return;
        }
        this.initSync();
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellSyncManager.clearSync();
                this.updateSyncInfo();
            } catch (Exception ex) {
                JulLog.warn("clear sync error", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    /**
     * 更新同步信息
     */
    private void updateSyncInfo() {
        Long time = this.setting.getSyncTime();
        if (time == null) {
            this.syncTime.clear();
        } else {
            this.syncTime.text(ShellI18nHelper.label(ShellI18nHelper.settingTip1(), DateHelper.formatDateTimeSimple(new Date(time))));
        }
        String syncId = this.setting.getSyncId();
        if (StringUtil.isEmpty(syncId)) {
            this.syncId.clear();
        } else {
            this.syncId.text(syncId);
        }
    }

    /**
     * 应用同步设置
     */
    private void applySync() {
        // 同步
        this.setting.setSyncId(this.syncId.getTextTrim());
        this.setting.setSyncToken(this.syncToken.getPassword());
        this.setting.setSyncType(this.syncType.getSelectedItem());
        this.setting.setSyncKey(this.syncKey.isSelected());
        this.setting.setSyncGroup(this.syncGroup.isSelected());
        this.setting.setSyncSnippet(this.syncSnippet.isSelected());
        this.setting.setSyncConnect(this.syncConnect.isSelected());
        this.setting.setSyncShortcut(this.syncShortcut.isSelected());
    }

    /**
     * 应用x11设置
     */
    private void applyX11() {
        // xserver
        int x11Port = this.x11Port.getIntValue();
        boolean x11Glx = this.x11Glx.isSelected();
        String x11Auth = this.x11Auth.getPassword();
        boolean x11Local = this.x11Local.isSelected();
        boolean x11FocusOnClick = this.x11FocusOnClick.isSelected();
        boolean x11SingleWindow = this.x11SingleWindow.isSelected();
        this.setting.setX11Glx(x11Glx);
        this.setting.setX11Port(x11Port);
        this.setting.setX11Auth(x11Auth);
        this.setting.setX11Local(x11Local);
        this.setting.setX11FocusOnClick(x11FocusOnClick);
        this.setting.setX11SingleWindow(x11SingleWindow);
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        //        String initDir = null;
        //        if (OSUtil.isWindows()) {
        //            if (FileUtil.exists("C:/Program Files/VcXsrv")) {
        //                initDir = "C:/Program Files/VcXsrv";
        //            }
        //        } else if (OSUtil.isMacOS()) {
        //            if (FileUtil.exists("/opt/X11")) {
        //                initDir = "/opt/X11";
        //            }
        //        }
        //        this.x11Path.setInitDir(initDir);

        // 旧版使用 ChooseFileTextField 仅支持选择单张图片，现已改为 ShellBackgroundPathField（图片/文件夹混合选择）
        // FileExtensionFilter filter = new FileExtensionFilter(I18nHelper.pleaseSelectFile(), "*.jpg", ",*.png", "*.jpeg", "*.gif");
        // 旧版终端背景图设置已废弃，UI 和运行时均已注释
        // this.termBackgroundImage.setFilter(filter);
        // this.windowBackgroundImage.setFilter(filter);

        // 更新x服务
        this.updateXServerStatus();
    }

    /**
     * 更新x服务
     */
    @FXML
    private void updateXServer() {
        try {
            this.applyX11();
            int status = ShellX11Manager.xServerStatus();
            if (status == 0 || status == 2) {
                ShellX11Manager.startXServer_built_in();
            } else {
                ShellX11Manager.stopXServer_built_in();
            }
            this.updateXServerStatus();
            // 保存设置
            this.settingStore.update(this.setting);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 更新xserver状态
     */
    private void updateXServerStatus() {
        int status = ShellX11Manager.xServerStatus();
        int clients = ShellX11Manager.xServerClients();
        if (status == 0) {
            this.x11Btn.text(I18nHelper.start1());
            this.x11Status.text(ShellI18nHelper.x11StatusNotStarted());
            this.x11Status.setTextFill(ThemeManager.currentForegroundColor());
        } else if (status == 1) {
            this.x11Btn.text(I18nHelper.stop1());
            this.x11Status.text(ShellI18nHelper.x11StatusRunning(clients));
            this.x11Status.setTextFill(Color.GREEN);
        } else if (status == 2) {
            this.x11Btn.text(I18nHelper.start1());
            this.x11Status.text(ShellI18nHelper.x11StatusStopped());
            this.x11Status.setTextFill(Color.RED);
        }
    }

    /**
     * 生成x11认证
     */
    @FXML
    private void generateX11Auth() {
        if (StringUtil.isNotBlank(this.x11Auth.getPassword()) && MessageBox.confirm(ShellI18nHelper.x11Tip2(), this.getWindow())) {
            return;
        }
        String hex = XAuthorityCookie.generateHex();
        this.x11Auth.setText(hex);
    }

    //    @Override
    //    public void destroy() {
    //        this.fontSize.destroy();
    //        this.fontFamily.destroy();
    //        this.fontWeight.destroy();
    //        this.editorFontSize.destroy();
    //        this.editorFontWeight.destroy();
    //        this.editorFontFamily.destroy();
    //        this.terminalFontSize.destroy();
    //        this.terminalFontWeight.destroy();
    //        this.terminalFontFamily.destroy();
    //        this.settingTreeView.destroy();
    //        this.shortcutKeyTableView.destroy();
    //        super.destroy();
    //    }
}
