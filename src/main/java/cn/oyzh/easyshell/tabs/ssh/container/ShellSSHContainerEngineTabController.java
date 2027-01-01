package cn.oyzh.easyshell.tabs.ssh.container;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.container.AbstractShellContainerExec;
import cn.oyzh.easyshell.tabs.ssh.docker.ShellSSHDockerContainerTabController;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.information.MessageBox;

/**
 * ssh容器引擎tab内容组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellSSHContainerEngineTabController extends ParentTabController {

    /**
     * shell客户端
     */
    private ShellSSHClient client;

    /**
     * 初始化标志位
     */
    private boolean initialized;

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellSSHClient getClient() {
        return client;
    }

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellSSHClient client) {
        this.client = client;
    }

    /**
     * 获取容器引擎执行器
     *
     * @return 容器引擎执行器
     */
    public abstract AbstractShellContainerExec getExec();

    /**
     * 获取容器引擎显示名称
     *
     * @return 容器引擎显示名称
     */
    public abstract String getEngineName();

    /**
     * 执行初始化
     */
    public abstract void init();

    /**
     * 如果当前引擎页签处于选中状态则执行初始化
     */
    public abstract void initIfSelected();

    /**
     * 加载容器
     */
    public abstract void loadContainer();

    /**
     * 加载镜像
     */
    public abstract void loadImage();

    /**
     * 标记初始化开始
     *
     * @return 是否首次初始化
     */
    protected boolean beginInit() {
        if (this.initialized) {
            return false;
        }
        this.initialized = true;
        return true;
    }

    /**
     * 初始化容器页签
     *
     * @param containerController 容器控制器
     */
    protected void initialize(ShellSSHDockerContainerTabController containerController) {
        if (!this.beginInit()) {
            return;
        }
        try {
            AbstractShellContainerExec exec = this.getExec();
            containerController.init(exec);
            String output = exec.ps();
            // 未找到
            if (exec.isCommandNotFoundOutput(output)) {
                MessageBox.info(ShellI18nHelper.containerServiceNotFound(this.getEngineName()), this.getWindow());
                return;
            }
            // 未运行
            if (exec.isServiceNotRunningOutput(output)) {
                MessageBox.warn(ShellI18nHelper.containerServiceNotStarted(this.getEngineName()), this.getWindow());
                return;
            }
            containerController.refreshContainer();
        } catch (Exception ex) {
            JulLog.error("init container engine failed", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
