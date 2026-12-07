package cn.oyzh.easyshell.tabs.home;

import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.common.dto.Project;
import cn.oyzh.easyshell.event.ShellEventUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.text.FXText;
import javafx.fxml.FXML;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * shell主页tab内容组件
 *
 * @author oyzh
 * @since 2023-08-16
 */
public class ShellHomeTabController extends RichTabController {

    /**
     * 版本
     */
    @FXML
    private FXText version;

    /**
     * 更新日期
     */
    @FXML
    private FXText update;

    /**
     * 环境信息
     */
    @FXML
    private FXText jdkInfo;

    /**
     * 应用Logo
     */
    @FXML
    private ImageView logo;

    /**
     * 彩蛋管理器
     */
    private ShellHomeEasterEggManager easterEggManager;

    /**
     * 项目对象
     */
    private final Project project = Project.load();

    @Override
    public void initialize(URL url, ResourceBundle resource) {
        super.initialize(url, resource);
        //        this.softInfo.text(I18nHelper.soft() + ": v" + this.project.getVersion() + " Powered by oyzh.");
        this.version.text(ShellI18nHelper.versionInfo("v" + this.project.getVersion()));
        this.update.text(ShellI18nHelper.updateDateInfo(this.project.getUpdateDate()));
        String jdkInfo = "";
        if (System.getProperty("java.vm.name") != null) {
            jdkInfo += System.getProperty("java.vm.name");
        }
        if (System.getProperty("java.vm.version") != null) {
            jdkInfo += System.getProperty("java.vm.version");
        }
        this.jdkInfo.text(ShellI18nHelper.environmentInfo(jdkInfo));
        this.logo.addEventFilter(MouseEvent.MOUSE_CLICKED, event -> {
            if (this.easterEggManager == null && this.logo.getParent() instanceof Pane pane) {
                this.easterEggManager = new ShellHomeEasterEggManager(this.logo, pane);
            }
            if (this.easterEggManager != null) {
                this.easterEggManager.click(event);
            }
        });
    }

    /**
     * 新增连接
     */
    @FXML
    private void addConnect() {
        ShellViewFactory.addConnectGuid();
    }

    /**
     * 添加分组
     */
    @FXML
    private void addGroup() {
        ShellEventUtil.addGroup();
    }

    /**
     * 打开终端
     */
    @FXML
    private void openTerminal() {
        ShellEventUtil.showTerminal();
    }

    /**
     * 更新日志
     */
    @FXML
    private void changelog() {
        ShellEventUtil.changelog();
    }

    /**
     * 打开分屏视图
     */
    @FXML
    private void splitView() {
        ShellViewFactory.splitGuid();
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        tab.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1 != null && t1) {
                ShellEventUtil.layout2();
            }
        });
    }
}
