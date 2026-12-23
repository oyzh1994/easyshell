package cn.oyzh.easyshell.controller;

import cn.oyzh.common.dto.Project;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.terminal.ShellParallelCommandManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.gui.event.Layout1Event;
import cn.oyzh.fx.plus.gui.event.Layout2Event;
import cn.oyzh.fx.plus.gui.svg.label.LayoutSVGLabel;
import cn.oyzh.fx.plus.gui.svg.label.ParallelSVGLabel;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.FXHeaderBar;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.font.FontUtil;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenu;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.theme.ThemeManager;
import cn.oyzh.fx.plus.theme.ThemeStyle;
import cn.oyzh.fx.plus.theme.ThemeUtil;
import cn.oyzh.fx.plus.theme.Themes;
import cn.oyzh.fx.plus.tooltip.TooltipUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.MenuBar;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundFill;
import javafx.scene.layout.CornerRadii;
import javafx.scene.paint.Color;
import javafx.stage.WindowEvent;

import java.util.Locale;

/**
 * 主页头部业务
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class HeaderController extends StageController {

    /**
     * 项目信息
     */
    private final Project project = Project.load();

    /**
     * shell相关配置
     */
    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 头部组件
     */
    @FXML
    private FXHeaderBar root;

    /**
     * 布局组件
     */
    @FXML
    private LayoutSVGLabel layout;

    /**
     * 并行执行
     */
    @FXML
    private ParallelSVGLabel parallel;

    /**
     * 设置
     */
    @FXML
    private void setting() {
        ShellViewFactory.setting();
    }

    /**
     * 关于
     */
    @FXML
    private void about() {
        ShellViewFactory.about();
    }

    /**
     * 退出
     */
    @FXML
    private void quit() {
        //        if (MessageBox.confirm(I18nHelper.quit() + " " + SysConst.projectName())) {
        //            StageManager.exit();
        //        }
        // 直接退出应用
        if (this.setting.isExitDirectly()) {
            JulLog.info("exit directly.");
            StageManager.exit();
        } else { // 总是询问
            if (MessageBox.confirm(ShellI18nHelper.confirmQuit(this.project.getName()), this.getWindow())) {
                JulLog.info("exit by confirm.");
                StageManager.exit();
            } else {
                JulLog.info("cancel by confirm.");
            }
        }
    }

    /**
     * 传输数据
     */
    @FXML
    private void transport() {
        ShellViewFactory.fileTransport(null);
    }

    /**
     * 密钥
     */
    @FXML
    private void key() {
        ShellEventUtil.showKey();
    }

    /**
     * 片段
     */
    @FXML
    private void snippet() {
        ShellViewFactory.snippet();
    }

    /**
     * 消息
     */
    @FXML
    private void message() {
        // ShellEventUtil.layout2();
        ShellEventUtil.showMessage();
    }

    /**
     * 驱动
     */
    @FXML
    private void driver() {
        ShellViewFactory.driver();
    }

    /**
     * 工具箱
     */
    @FXML
    private void tools() {
        ShellViewFactory.tool();
    }

    /**
     * 主题切换
     */
    @FXML
    private void themeToggle() {
        ThemeStyle current = ThemeManager.currentTheme();
        ThemeStyle target = ThemeUtil.getInverseTheme(current);
        this.setting.setTheme(target.getName());
        this.setting.setBgColor(target.getBackgroundColorHex());
        this.setting.setFgColor(target.getForegroundColorHex());
        this.setting.setAccentColor(target.getAccentColorHex());
        ShellSettingStore.INSTANCE.replace(ShellSettingStore.SETTING);
        ThemeManager.apply(target);
    }

    /**
     * 聊天
     */
    @FXML
    private void chat() {
        ShellEventUtil.chat();
    }

    /**
     * 布局
     */
    @FXML
    private void layout() {
        if (this.layout.isLayout1()) {
            ShellEventUtil.layout2();
        } else {
            ShellEventUtil.layout1();
        }
    }

    /**
     * 布局1事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void layout1(Layout1Event event) {
        this.layout.setTipText(I18nHelper.showLeftSide());
        this.layout.layout1();
    }

    /**
     * 布局2事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void layout2(Layout2Event event) {
        this.layout.setTipText(I18nHelper.hiddenLeftSide());
        this.layout.layout2();
    }

    @Override
    public void onWindowShowing(WindowEvent event) {
        super.onWindowShowing(event);
        this.layout.setTipText(I18nHelper.hiddenLeftSide());
        // 同步命令并行按钮的提示文案与高亮状态
        this.updateParallelState(ShellParallelCommandManager.getInstance().isEnabled());
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        super.onStageInitialize(stage);
        if (OSUtil.isMacOS()) {
            MenuBar menuBar = new MenuBar();

            FXMenu easyshell = new FXMenu(Project.load().getName());
            menuBar.getMenus().add(easyshell);

            FXMenuItem hiddenLeftSide = new FXMenuItem(I18nHelper.hiddenLeftSide(), ShellEventUtil::layout1);
            easyshell.getItems().add(hiddenLeftSide);

            FXMenuItem showLeftSide = new FXMenuItem(I18nHelper.showLeftSide(), ShellEventUtil::layout2);
            easyshell.getItems().add(showLeftSide);

            FXMenuItem addConnect = new FXMenuItem(I18nHelper.addConnect(), ShellViewFactory::addConnectGuid);
            easyshell.getItems().add(addConnect);

            FXMenuItem addFolder1 = new FXMenuItem(I18nHelper.addFolder1(), ShellEventUtil::addGroup);
            easyshell.getItems().add(addFolder1);

            FXMenuItem exportData = new FXMenuItem(I18nHelper.exportData(), ShellViewFactory::dataExport);
            easyshell.getItems().add(exportData);

            FXMenuItem importData = new FXMenuItem(I18nHelper.importData(), ShellViewFactory::dataImport);
            easyshell.getItems().add(importData);

            FXMenuItem minimize = new FXMenuItem(I18nHelper.minimize(), () -> StageManager.getPrimaryStage().setIconified(true));
            easyshell.getItems().add(minimize);

            FXMenu features1 = new FXMenu(I18nHelper.features1());
            menuBar.getMenus().add(features1);

            FXMenuItem key1 = new FXMenuItem(I18nHelper.key1(), this::key);
            features1.getItems().add(key1);

            FXMenuItem snippet = new FXMenuItem(I18nHelper.snippet(), this::snippet);
            features1.getItems().add(snippet);

            FXMenuItem driver = new FXMenuItem(ShellI18nHelper.driver(), this::driver);
            features1.getItems().add(driver);

            FXMenuItem message = new FXMenuItem(I18nHelper.message(), this::message);
            features1.getItems().add(message);

            FXMenuItem tools = new FXMenuItem(I18nHelper.tools(), this::tools);
            features1.getItems().add(tools);

            FXMenuItem termSplitView = new FXMenuItem(I18nHelper.termSplitView(), ShellViewFactory::splitGuid);
            features1.getItems().add(termSplitView);

            FXMenuItem localTerminal = new FXMenuItem(I18nHelper.localTerminal(), ShellEventUtil::showTerminal);
            features1.getItems().add(localTerminal);

            FXMenuItem changelog = new FXMenuItem(I18nHelper.changelog(), ShellEventUtil::changelog);
            features1.getItems().add(changelog);

            FXMenu theme = new FXMenu(I18nHelper.theme());
            menuBar.getMenus().add(theme);

            for (ThemeStyle style : Themes.allThemes()) {
                FXMenuItem menuItem = new FXMenuItem(style.getDesc(Locale.getDefault()), () -> {
                    this.setting.setTheme(style.getName());
                    this.setting.setBgColor(style.getBackgroundColorHex());
                    this.setting.setFgColor(style.getForegroundColorHex());
                    this.setting.setAccentColor(style.getAccentColorHex());
                    ShellSettingStore.INSTANCE.replace(ShellSettingStore.SETTING);
                    ThemeManager.apply(style);
                });
                theme.getItems().add(menuItem);
            }
            FXMenuItem toggleTheme = new FXMenuItem(I18nHelper.toggleTheme(), this::themeToggle);
            theme.getItems().add(toggleTheme);

            FXMenu font = new FXMenu(I18nHelper.font());
            menuBar.getMenus().add(font);

            for (String f : FontUtil.getFamilies()) {
                FXMenuItem menuItem = new FXMenuItem(f, () -> {
                    this.setting.setFontFamily(f);
                    ShellSettingStore.INSTANCE.replace(this.setting);
                    FontManager.apply(this.setting.fontConfig());
                });
                font.getItems().add(menuItem);
            }

            FXMenu help = new FXMenu(I18nHelper.help());
            menuBar.getMenus().add(help);

            FXMenuItem about = new FXMenuItem(I18nHelper.about(), this::about);
            help.getItems().add(about);

            FXMenuItem setting = new FXMenuItem(I18nHelper.setting(), this::setting);
            help.getItems().add(setting);

            FXMenuItem quit = new FXMenuItem(I18nHelper.quit(), this::quit);
            help.getItems().add(quit);

            //            FXMenuItem restart = new FXMenuItem(I18nHelper.restart1(), ShellProcessUtil::restartApplication);
            //            help.getItems().add(restart);

            menuBar.setUseSystemMenuBar(true);
            this.root.setRight(menuBar);
        }
        // 全屏模式
        if (this.setting.isLayout2()) {
            this.layout.setVisible(false);
            this.layout.setManaged(false);
        }
        // 主题切换后重新计算命令并行按钮的半透明高亮背景
        ThemeManager.currentThemeProperty().addListener((observable, oldValue, newValue) -> {
            if (this.parallel != null) {
                FXUtil.runWait(() -> this.updateParallelState(ShellParallelCommandManager.getInstance().isEnabled()));
            }
        });
    }

    /**
     * 命令并行高亮背景向外扩展的内边距
     */
    private static final Insets PARALLEL_BACKGROUND_INSETS = new Insets(-4, -8, -4, -8);

    /**
     * 命令并行高亮背景切角半径
     */
    private static final double PARALLEL_BACKGROUND_CORNER_RADIUS = 7;

    /**
     * 并发命令
     */
    @FXML
    private void parallel() {
        // 旧实现：仅切换按钮自身的纯金色背景，未接入终端输入同步。
        // if (BooleanUtil.isTrue(this.parallel.getProp("active"))) {
        //     this.parallel.setBackground(null);
        //     this.parallel.setProp("active", false);
        // } else {
        //     this.parallel.setBackground(ControlUtil.background(Color.GOLD));
        //     this.parallel.setProp("active", true);
        // }
        // 取代说明：由 ShellParallelCommandManager 统一维护命令并行开关并广播终端输入，
        // 按钮只负责展示开关状态、提示文案和主题化高亮背景。
        boolean active = ShellParallelCommandManager.getInstance().toggle();
        this.updateParallelState(active);
    }

    /**
     * 同步命令并行按钮的提示文案和高亮背景
     *
     * @param active 是否已开启
     */
    private void updateParallelState(boolean active) {
        this.parallel.setProp("active", active);
        String tipText = active ? ShellI18nHelper.parallelTipEnabled() : ShellI18nHelper.parallelTipDisabled();
        this.parallel.setTipText(tipText);
        // 悬浮提示已显示时同步刷新文案，避免点击切换后仍显示旧状态
        Tooltip tooltip = TooltipUtil.getTooltip(this.parallel);
        if (tooltip != null) {
            tooltip.setText(tipText);
        }
        if (active) {
            // 半透明主题强调色 + 向外扩展的切角背景，避免原先贴近图标的纯金色方块
            Color accent = ThemeManager.currentAccentColor();
            double alpha = ThemeManager.isDarkMode() ? 0.34 : 0.18;
            Color fill = Color.color(accent.getRed(), accent.getGreen(), accent.getBlue(), alpha);
            BackgroundFill backgroundFill = new BackgroundFill(fill,
                    new CornerRadii(PARALLEL_BACKGROUND_CORNER_RADIUS), PARALLEL_BACKGROUND_INSETS);
            this.parallel.setBackground(new Background(backgroundFill));
        } else {
            this.parallel.setBackground(null);
        }
    }
}
