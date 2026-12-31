package cn.oyzh.easyshell.ssh.container;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.docker.ShellDockerCommit;
import cn.oyzh.easyshell.ssh.docker.ShellDockerResource;
import cn.oyzh.easyshell.ssh.docker.ShellDockerRmi;
import cn.oyzh.easyshell.ssh.docker.ShellDockerRun;
import cn.oyzh.easyshell.ssh.docker.ShellDockerSave;
import cn.oyzh.easyshell.ssh.docker.ShellDockerTag;
import cn.oyzh.easyshell.util.ShellUtil;

import java.math.BigDecimal;

/**
 * 容器引擎执行器，统一封装 docker 与 podman 命令行操作
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class AbstractShellContainerExec implements AutoCloseable {

    /**
     * ssh客户端
     */
    protected ShellSSHClient client;

    /**
     * 构造容器引擎执行器
     *
     * @param client ssh客户端
     */
    public AbstractShellContainerExec(ShellSSHClient client) {
        this.client = client;
    }

    /**
     * 获取ssh客户端
     *
     * @return ssh客户端
     */
    public ShellSSHClient getClient() {
        return client;
    }

    /**
     * 获取容器引擎命令
     *
     * @return 容器引擎命令
     */
    public abstract String command();

    /**
     * 获取容器引擎显示名称
     *
     * @return 容器引擎显示名称
     */
    public abstract String engineName();

    /**
     * 获取compose版本
     *
     * @return 结果
     */
    public abstract String composeVersion();

    /**
     * 是否支持重启容器引擎
     *
     * @return 是否支持
     */
    public boolean supportsEngineRestart() {
        return false;
    }

    /**
     * 重启容器引擎
     *
     * @return 结果
     */
    public String restartEngine() {
        return "";
    }

    /**
     * 获取配置文件路径
     *
     * @return 配置文件路径
     */
    public abstract String getConfigFilePath();

    /**
     * 获取容器格式
     *
     * @return 结果
     */
    protected String getContainerFormat() {
        if (this.client.isWindows()) {
            return "\"{{.ID}}\t{{.Image}}\t{{.Command}}\t{{.CreatedAt}}\t{{.Status}}\t{{.Ports}}\t{{.Names}}\"";
        }
        return "'{{.ID}}\t{{.Image}}\t{{.Command}}\t{{.CreatedAt}}\t{{.Status}}\t{{.Ports}}\t{{.Names}}'";
    }

    /**
     * 获取镜像格式
     *
     * @return 结果
     */
    protected String getImageFormat() {
        if (this.client.isWindows()) {
            return "\"{{.Repository}}\t{{.Tag}}\t{{.ID}}\t{{.CreatedAt}}\t{{.Size}}\"";
        }
        return "'{{.Repository}}\t{{.Tag}}\t{{.ID}}\t{{.CreatedAt}}\t{{.Size}}'";
    }

    /**
     * 获取历史格式
     *
     * @return 结果
     */
    protected String getHistoryFormat() {
        if (this.client.isWindows()) {
            return "\"{{.ID}}\u001f{{.CreatedAt}}\u001f{{.CreatedBy}}\u001f{{.Size}}\u001f{{.Comment}}\"";
        }
        return "'{{.ID}}\u001f{{.CreatedAt}}\u001f{{.CreatedBy}}\u001f{{.Size}}\u001f{{.Comment}}'";
    }

    /**
     * 获取提交镜像的格式参数
     *
     * @return 格式参数
     */
    protected String getCommitFormatOption() {
        return null;
    }

    /**
     * 执行容器列表命令
     *
     * @return 结果
     */
    public String ps() {
        return this.client.execUtf8(this.command() + " ps --format " + this.getContainerFormat());
    }

    /**
     * 执行全部容器列表命令
     *
     * @return 结果
     */
    public String psAll() {
        return this.client.execUtf8(this.command() + " ps -a --format " + this.getContainerFormat());
    }

    /**
     * 执行已退出容器列表命令
     *
     * @return 结果
     */
    public String psExited() {
        return this.client.execUtf8(this.command() + " ps -f \"status=exited\" --format " + this.getContainerFormat());
    }

    /**
     * 删除容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String rm(String containerId) {
        return this.client.execUtf8(this.command() + " rm " + containerId);
    }

    /**
     * 查看容器日志
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String logs(String containerId) {
        return this.client.execUtf8(this.command() + " logs " + containerId);
    }

    /**
     * 重命名容器
     *
     * @param containerId 容器id
     * @param newName     新名称
     * @return 结果
     */
    public String rename(String containerId, String newName) {
        return this.client.execUtf8(this.command() + " rename " + containerId + " " + newName);
    }

    /**
     * 查看容器端口
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String port(String containerId) {
        return this.client.execUtf8(this.command() + " port " + containerId);
    }

    /**
     * 强制删除容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String rmForce(String containerId) {
        return this.client.execUtf8(this.command() + " rm -f " + containerId);
    }

    /**
     * 启动容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String start(String containerId) {
        return this.client.execUtf8(this.command() + " start " + containerId);
    }

    /**
     * 重启容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String restart(String containerId) {
        return this.client.execUtf8(this.command() + " restart " + containerId);
    }

    /**
     * 暂停容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String pause(String containerId) {
        return this.client.execUtf8(this.command() + " pause " + containerId);
    }

    /**
     * 恢复暂停的容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String unpause(String containerId) {
        return this.client.execUtf8(this.command() + " unpause " + containerId);
    }

    /**
     * 停止容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String stop(String containerId) {
        return this.client.execUtf8(this.command() + " stop " + containerId);
    }

    /**
     * 终止容器
     *
     * @param containerId 容器id
     * @return 结果
     */
    public String kill(String containerId) {
        return this.client.execUtf8(this.command() + " kill " + containerId);
    }

    /**
     * 删除镜像
     *
     * @param imageId 镜像id
     * @return 结果
     */
    public String rmi(String imageId) {
        return this.client.execUtf8(this.command() + " rmi " + imageId);
    }

    /**
     * 强制删除镜像
     *
     * @param imageId 镜像id
     * @return 结果
     */
    public String rmiForce(String imageId) {
        return this.client.execUtf8(this.command() + " rmi -f " + imageId);
    }

    /**
     * 删除镜像
     *
     * @param rmi 参数
     * @return 结果
     */
    public String rmi(ShellDockerRmi rmi) {
        StringBuilder builder = new StringBuilder(this.command()).append(" rmi");
        if (rmi.isForce()) {
            builder.append(" -f");
        }
        builder.append(" ");
        if (rmi.getImageId() != null) {
            builder.append(rmi.getImageId());
        } else {
            builder.append(rmi.getImageName());
        }
        return this.client.execUtf8(builder.toString());
    }

    /**
     * 查看容器详情
     *
     * @param id id
     * @return 结果
     */
    public String inspect(String id) {
        return inspect(id, null);
    }

    /**
     * 查看容器详情
     *
     * @param id     id
     * @param format 格式
     * @return 结果
     */
    public String inspect(String id, String format) {
        if (format == null) {
            return this.client.execUtf8(this.command() + " inspect " + id);
        }
        return this.client.execUtf8(this.command() + " inspect --format=" + this.quoteArgument(format) + " " + id);
    }

    /**
     * 执行镜像列表命令
     *
     * @return 结果
     */
    public String images() {
        return this.client.execUtf8(this.command() + " images --format " + this.getImageFormat());
    }

    /**
     * 获取容器资源
     *
     * @param id id
     * @return 结果
     */
    public String resource(String id) {
        StringBuilder builder = new StringBuilder();
        builder.append(this.inspect(id, "{{.HostConfig.Memory}}")).append("\t");
        builder.append(this.inspect(id, "{{.HostConfig.MemorySwap}}")).append("\t");
        builder.append(this.inspect(id, "{{.HostConfig.CpuShares}}")).append("\t");
        builder.append(this.inspect(id, "{{.HostConfig.NanoCpus}}")).append("\t");
        builder.append(this.inspect(id, "{{.HostConfig.CpuPeriod}}")).append("\t");
        builder.append(this.inspect(id, "{{.HostConfig.CpuQuota}}"));
        return builder.toString();
    }

    /**
     * 修改容器资源
     *
     * @param resource 资源
     * @param id       id
     * @return 结果
     */
    public String update(ShellDockerResource resource, String id) {
        StringBuilder builder = new StringBuilder(this.command()).append(" update");
        boolean nanoCpusConfigured = resource.getNanoCpus() > 0;
        if (resource.getMemory() > 0) {
            builder.append(" --memory ").append(resource.getMemory()).append("m");
        }
        if (resource.getMemorySwap() > 0) {
            builder.append(" --memory-swap ").append(resource.getMemorySwap()).append("m");
        }
        if (resource.getCpuShares() > 0) {
            builder.append(" --cpu-shares ").append(resource.getCpuShares());
        }
        if (nanoCpusConfigured) {
            builder.append(" --cpus ").append(this.nanoCpusToCores(resource.getNanoCpus()));
        } else {
            if (resource.getCpuPeriod() > 0) {
                builder.append(" --cpu-period ").append(resource.getCpuPeriod());
            }
            if (resource.getCpuQuota() > 0) {
                builder.append(" --cpu-quota ").append(resource.getCpuQuota());
            }
        }
        builder.append(" ").append(id);
        if (JulLog.isInfoEnabled()) {
            JulLog.info("container update:{}", builder.toString());
        }
        return this.client.execUtf8(builder.toString());
    }

    /**
     * 将容器inspect返回的纳秒cpu配额转换为cli使用的核数
     *
     * @param nanoCpus 纳秒cpu配额
     * @return 核数
     */
    private String nanoCpusToCores(long nanoCpus) {
        return BigDecimal.valueOf(nanoCpus)
                .movePointLeft(9)
                .stripTrailingZeros()
                .toPlainString();
    }

    /**
     * 生成端口映射参数
     *
     * @param port 端口
     * @return 结果
     */
    protected String portMapping(ShellDockerRun.DockerPort port) {
        StringBuilder builder = new StringBuilder();
        builder.append(port.getOuterPort()).append(":").append(port.getInnerPort());
        if (!port.isTcp()) {
            builder.append("/udp");
        }
        return builder.toString();
    }

    /**
     * 执行运行容器命令
     *
     * @param run 参数
     * @return 结果
     */
    public String run(ShellDockerRun run) {
        String cmd = this.runCmd(run);
        return this.client.execUtf8(cmd, 300000);
    }

    /**
     * 生成运行容器命令
     *
     * @param run 参数
     * @return 结果
     */
    public String runCmd(ShellDockerRun run) {
        StringBuilder builder = new StringBuilder(this.command()).append(" run ");
        if (StringUtil.isNotEmpty(run.getContainerName())) {
            builder.append("--name ").append(this.quoteArgument(run.getContainerName())).append(" ");
        }
        if (run.isI()) {
            builder.append("-i ");
        }
        if (run.isT()) {
            builder.append("-t ");
        }
        if (run.isD()) {
            builder.append("-d ");
        }
        if (StringUtil.isNotBlank(run.getParams())) {
            builder.append(run.getParams()).append(" ");
        }
        if (run.isRm()) {
            builder.append("--rm ");
        }
        if (run.isPrivileged()) {
            builder.append("--privileged ");
        }
        if (!run.isIgnoreRestart()) {
            builder.append("--restart=").append(this.quoteArgument(run.getRestart())).append(" ");
        }
        // 端口
        if (CollectionUtil.isNotEmpty(run.getPorts())) {
            for (ShellDockerRun.DockerPort port : run.getPorts()) {
                builder.append("-p ").append(this.portMapping(port)).append(" ");
            }
        }
        // 卷
        if (CollectionUtil.isNotEmpty(run.getVolumes())) {
            for (ShellDockerRun.DockerVolume volume : run.getVolumes()) {
                builder.append("-v ").append(this.quoteArgument(volume.getOuterVolume() + ":" + volume.getInnerVolume())).append(" ");
            }
        }
        // 环境
        if (CollectionUtil.isNotEmpty(run.getEnvs())) {
            for (ShellDockerRun.DockerEnv env : run.getEnvs()) {
                builder.append("-e ").append(this.quoteArgument(env.getName() + "=" + env.getValue())).append(" ");
            }
        }
        // 标签
        if (CollectionUtil.isNotEmpty(run.getLabels())) {
            for (ShellDockerRun.DockerLabel label : run.getLabels()) {
                builder.append("--label ").append(this.quoteArgument(label.getName() + "=" + label.getValue())).append(" ");
            }
        }
        if (run.getImageName() != null) {
            builder.append(this.quoteArgument(run.getImageName()));
        } else {
            builder.append(this.quoteArgument(run.getImageId()));
        }
        return builder.toString();
    }

    /**
     * 执行保存镜像命令
     *
     * @param save 参数
     * @return 结果
     */
    public String save(ShellDockerSave save) {
        String cmd = this.saveCmd(save);
        return this.client.execUtf8(cmd, 300000);
    }

    /**
     * 生成保存镜像命令
     *
     * @param save 参数
     * @return 结果
     */
    public String saveCmd(ShellDockerSave save) {
        StringBuilder builder = new StringBuilder(this.command()).append(" save ");
        if (save.isQuiet()) {
            builder.append("-q ");
        }
        builder.append("-o ")
                .append(this.quoteArgument(save.getFilePath()))
                .append(" ");
        if (save.getImageId() != null) {
            builder.append(save.getImageId());
        } else {
            builder.append(save.getImageName());
        }
        return builder.toString();
    }

    /**
     * 执行镜像打标签命令
     *
     * @param tag 参数
     * @return 结果
     */
    public String tag(ShellDockerTag tag) {
        String cmd = this.tagCmd(tag);
        return this.client.execUtf8(cmd);
    }

    /**
     * 生成镜像打标签命令
     *
     * @param tag 参数
     * @return 结果
     */
    public String tagCmd(ShellDockerTag tag) {
        StringBuilder builder = new StringBuilder(this.command()).append(" tag ");
        builder.append(tag.getImageName())
                .append(" ")
                .append(tag.getNewImageName());
        return builder.toString();
    }

    /**
     * 执行提交容器命令
     *
     * @param commit 参数
     * @return 结果
     */
    public String commit(ShellDockerCommit commit) {
        String cmd = this.commitCmd(commit);
        return this.client.execUtf8(cmd, 120000);
    }

    /**
     * 生成提交容器命令
     *
     * @param commit 参数
     * @return 结果
     */
    public String commitCmd(ShellDockerCommit commit) {
        StringBuilder builder = new StringBuilder(this.command()).append(" commit");
        if (StringUtil.isNotBlank(this.getCommitFormatOption())) {
            builder.append(" ").append(this.getCommitFormatOption());
        }
        if (StringUtil.isNotBlank(commit.getComment())) {
            builder.append(" -m ").append(this.quoteArgument(commit.getComment()));
        }
        builder.append(" ").append(commit.getContainerId());
        if (StringUtil.isNotBlank(commit.getRepository())) {
            builder.append(" ").append(commit.getRepository());
            if (StringUtil.isNotBlank(commit.getTag())) {
                builder.append(":").append(commit.getTag());
            }
        }
        return builder.toString();
    }

    /**
     * 保护参数，避免空格等字符被远程shell拆分
     *
     * @param value 参数值
     * @return 处理后的参数
     */
    protected String quoteArgument(String value) {
        if (value == null) {
            return "";
        }
        if (this.client.isPowershellType()) {
            return "'" + value.replace("'", "''") + "'";
        }
        if (this.client.isWindowsPosixShellType()) {
            return "'" + value.replace("'", "'\"'\"'") + "'";
        }
        if (this.client.isWindows() && this.client.isCmdType()) {
            return "\"" + value.replace("\"", "\\\"") + "\"";
        }
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }

    /**
     * 获取容器引擎信息
     *
     * @return 结果
     */
    public String info() {
        return this.client.execUtf8(this.command() + " info");
    }

    /**
     * 获取容器引擎版本
     *
     * @return 结果
     */
    public String version() {
        return this.client.execUtf8(this.command() + " version");
    }

    /**
     * 判断输出是否为命令未找到
     *
     * @param output 输出
     * @param command 命令
     * @return 是否满足条件
     */
    protected boolean isCommandUnavailable(String output, String command) {
        return StringUtil.isBlank(output)
                || ShellUtil.isCommandNotFound(output)
                || (this.client.isWindows() && ShellUtil.isWindowsCommandNotFound(output, command));
    }

    /**
     * 判断输出是否为命令未找到
     *
     * @param output 输出
     * @return 是否满足条件
     */
    public boolean isCommandNotFoundOutput(String output) {
        return StringUtil.isNotBlank(output) && (ShellUtil.isCommandNotFound(output)
                || ShellUtil.isWindowsCommandNotFound(output, "docker")
                || ShellUtil.isWindowsCommandNotFound(output, "podman"));
    }

    /**
     * 判断输出是否为服务未启动
     *
     * @param output 输出
     * @return 是否满足条件
     */
    public boolean isServiceNotRunningOutput(String output) {
        return output != null && StringUtil.containsAnyIgnoreCase(output,
                "daemon running",
                "daemon is not running",
                "system cannot find the file specified.",
                "cannot connect to the docker daemon",
                "cannot connect to podman",
                "unable to connect to podman",
                "is not running",
                "not in running state",
                "vm is not running");
    }

    /**
     * 查看镜像历史
     *
     * @param imageId 镜像id
     * @return 结果
     */
    public String history(String imageId) {
        return this.client.execUtf8(this.command() + " history " + imageId + " --format " + this.getHistoryFormat());
    }

    /**
     * 清理容器数据
     *
     * @return 结果
     */
    public String pruneContainers() {
        return this.client.execUtf8(this.command() + " container prune -f");
    }

    /**
     * 清理镜像数据
     *
     * @return 结果
     */
    public String pruneImages() {
        return this.client.execUtf8(this.command() + " image prune -f");
    }

    /**
     * 清理网络数据
     *
     * @return 结果
     */
    public String pruneNetworks() {
        return this.client.execUtf8(this.command() + " network prune -f");
    }

    /**
     * 清理卷数据
     *
     * @return 结果
     */
    public String pruneVolumes() {
        return this.client.execUtf8(this.command() + " volume prune -f");
    }

    @Override
    public void close() throws Exception {
        this.client = null;
    }
}
