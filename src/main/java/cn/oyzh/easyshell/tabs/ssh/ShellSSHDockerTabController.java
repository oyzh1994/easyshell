package cn.oyzh.easyshell.tabs.ssh;

import cn.oyzh.easyshell.ssh.container.AbstractShellContainerExec;
import cn.oyzh.easyshell.tabs.ssh.container.ShellSSHContainerEngineTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerContainerTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerDaemonTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerExtraTabController;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerImageTabController;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * ssh-docker tab内容组件
 *
 * @author oyzh
 * @since 2025-03-12
 */
public class ShellSSHDockerTabController extends ShellSSHContainerEngineTabController {

    /**
     * docker面板
     */
    @FXML
    private FXTab docker;

    /**
     * 容器
     */
    @FXML
    private ShellSSHDockerContainerTabController containerController;

    /**
     * 镜像
     */
    @FXML
    private ShellSSHDockerImageTabController imageController;

    /**
     * 配置文件
     */
    @FXML
    private ShellSSHDockerDaemonTabController daemonController;

    /**
     * 额外
     */
    @FXML
    private ShellSSHDockerExtraTabController extraController;

    @Override
    public AbstractShellContainerExec getExec() {
        return this.getClient().dockerExec();
    }

    @Override
    public String getEngineName() {
        return "Docker";
    }

    @Override
    public void init() {
        this.initialize(this.containerController);
    }

    @Override
    public void initIfSelected() {
        if (this.docker.selectedProperty().get()) {
            this.init();
        }
    }

    @Override
    public void onTabInit(FXTab tab) {
        super.onTabInit(tab);
        this.docker.selectedProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1) {
                this.init();
            }
        });
    }

    @Override
    public void loadContainer() {
        this.containerController.refreshContainer();
    }

    @Override
    public void loadImage() {
        this.imageController.refreshImage();
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(this.containerController,
                this.imageController,
                this.daemonController,
                this.extraController);
    }
}
