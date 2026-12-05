package cn.oyzh.easyshell.controller;

import cn.oyzh.common.dto.Project;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.event.setting.ShellSettingChangedEvent;
import cn.oyzh.easyshell.fx.ShellWindowBackgroundManager;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.ParentStageController;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.pane.FXPane;
import cn.oyzh.i18n.I18nResourceBundle;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.WindowEvent;

import java.util.Arrays;
import java.util.List;

/**
 * 主页
 *
 * @author oyzh
 * @since 2023-08-16
 */
@StageAttribute(
        usePrimary = true,
        fullScreenAble = true,
        alwaysOnTopAble = true,
        stageStyle = FXStageStyle.EXTENDED,
        value = FXConst.FXML_PATH + "main.fxml"
)
public class MainController extends ParentStageController {

    /**
     * 项目信息
     */
    private final Project project = Project.load();

    /**
     * 头部页面
     */
    @FXML
    private HeaderController headerController;

    /**
     * shell主页业务
     */
    @FXML
    private ShellMainController shellMainController;

    /**
     * 主窗口根节点
     */
    @FXML
    private FXPane mainRoot;

    /**
     * shell相关配置
     */
    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 设置存储
     */
    private final ShellSettingStore settingStore = ShellSettingStore.INSTANCE;

    /**
     * 主窗口背景
     */
    private ShellWindowBackgroundManager windowBackgroundManager;

    @Override
    public List<? extends StageController> getSubControllers() {
        return Arrays.asList(this.shellMainController, this.headerController);
    }

    @Override
    public void onWindowCloseRequest(WindowEvent event) {
        JulLog.warn("main view closing.");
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
                event.consume();
            }
        }
    }

    @Override
    public void onSystemExit() {
        if (this.windowBackgroundManager != null) {
            this.windowBackgroundManager.dispose();
        }
        boolean savePageInfo = false;
        // 记住页面大小
        if (this.setting.isRememberPageSize()) {
            this.setting.setPageWidth(this.stage.getWidth());
            this.setting.setPageHeight(this.stage.getHeight());
            this.setting.setPageMaximized(this.stage.isMaximized());
            savePageInfo = true;
        }
        // 记住页面位置
        if (this.setting.isRememberPageLocation()) {
            this.setting.setPageScreenX(this.stage.getX());
            this.setting.setPageScreenY(this.stage.getY());
            savePageInfo = true;
        }
        // 保存页面信息
        if (savePageInfo) {
            this.settingStore.replace(this.setting);
        }
        // // 关闭托盘
        // TrayManager.destroy();
        super.onSystemExit();
    }

    @Override
    public void onStageInitialize(StageAdapter stage) {
        try {
            super.onStageInitialize(stage);
            this.windowBackgroundManager = new ShellWindowBackgroundManager(this.mainRoot);
            this.windowBackgroundManager.apply(this.setting);
            // 设置上次保存的页面大小
            if (this.setting.isRememberPageSize()) {
                if (this.setting.isPageMaximized()) {
                    this.stage.setMaximized(true);
                    if (JulLog.isDebugEnabled()) {
                        JulLog.debug("view maximized");
                    }
                } else if (this.setting.getPageWidth() != null && this.setting.getPageHeight() != null) {
                    this.stage.setSize(this.setting.getPageWidth(), this.setting.getPageHeight());
                    if (JulLog.isDebugEnabled()) {
                        JulLog.debug("view width:{} height:{}", this.setting.getPageWidth(), this.setting.getPageHeight());
                    }
                }
            }
            // 设置上次保存的页面位置
            if (this.setting.isRememberPageLocation() && !this.setting.isPageMaximized() && this.setting.getPageScreenX() != null && this.setting.getPageScreenY() != null) {
                this.stage.setLocation(this.setting.getPageScreenX(), this.setting.getPageScreenY());
                if (JulLog.isDebugEnabled()) {
                    JulLog.debug("view x:{} y:{}", this.setting.getPageScreenX(), this.setting.getPageScreenY());
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            JulLog.warn("onStageInitialize error", ex);
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        if (this.windowBackgroundManager != null) {
            FXUtil.runLater(() -> this.windowBackgroundManager.apply(this.setting), 100);
        }
    }

    @Override
    public String getViewTitle() {
        return I18nResourceBundle.i18nString("shell.title.main");
    }

    /**
     * 设置已更新
     *
     * @param event 事件
     */
    @EventSubscribe
    private void settingChanged(ShellSettingChangedEvent event) {
        if (this.windowBackgroundManager != null) {
            this.windowBackgroundManager.apply(this.setting);
        }
    }
}
