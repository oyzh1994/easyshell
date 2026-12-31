package cn.oyzh.easyshell.test;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.ssh.ShellSSHClient;
import cn.oyzh.easyshell.ssh.docker.ShellDockerCommit;
import cn.oyzh.easyshell.ssh.docker.ShellDockerContainer;
import cn.oyzh.easyshell.ssh.podman.ShellPodmanExec;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImage;
import cn.oyzh.easyshell.ssh.docker.ShellDockerImageHistory;
import cn.oyzh.easyshell.ssh.docker.ShellDockerParser;
import cn.oyzh.easyshell.ssh.docker.ShellDockerPort;
import cn.oyzh.easyshell.ssh.docker.ShellDockerResource;
import cn.oyzh.easyshell.ssh.docker.ShellDockerRmi;
import cn.oyzh.easyshell.ssh.docker.ShellDockerRun;
import cn.oyzh.easyshell.ssh.docker.ShellDockerSave;
import cn.oyzh.easyshell.ssh.docker.ShellDockerTag;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/**
 * ShellJSchPodmanRegression 测试类。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellJSchPodmanRegression {

    private static final String LOCAL_IMAGE = "easyshell-jsch-test:local";

    private static final String EXIT_MARKER = "__JSCH_DOCKER_EXIT__";

    /**
     * 构造ShellJSchPodmanRegression实例
     */
    private ShellJSchPodmanRegression() {
    }

    /**
     * 程序入口
     *
     * @param args 参数
     */
    public static void main(String[] args) {
        try {
            run(args);
            System.out.println("JSch Podman regression passed");
            System.exit(0);
        } catch (Throwable ex) {
            ex.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * 执行运行逻辑
     *
     * @param args 参数
     * @throws Exception 异常
     */
    private static void run(String[] args) throws Exception {
        String host;
        String user;
        String password;
        if (args.length < 3 && System.getProperty("test.host.index") != null) {
            ShellJSchTestHosts.Host testHost = ShellJSchTestHosts.load(Integer.getInteger("test.host.index"));
            host = testHost.host() + ":" + testHost.port();
            user = testHost.user();
            password = testHost.password();
        } else {
            host = value("test.host", args, 0);
            user = value("test.user", args, 1);
            password = value("test.password", args, 2);
        }
        String image = System.getProperty("test.podman.image", System.getenv().getOrDefault("EASYSHELL_TEST_PODMAN_IMAGE", LOCAL_IMAGE));

        ShellConnect connect = new ShellConnect();
        connect.setHost(host.contains(":") ? host : host + ":22");
        connect.setUser(user);
        connect.setPassword(password);
        connect.setAuthMethod("password");
        connect.setCharset("UTF-8");
        connect.setConnectTimeOut(15000);

        try (ShellSSHClient client = new ShellSSHClient(connect)) {
            ShellJSchTestHosts.acceptHostKeys(client);
            client.setVerifyFailureCallback(current -> current);
            client.start(15000);
            ShellPodmanExec podman = client.podmanExec();
            PodmanFixture fixture = new PodmanFixture(image, client);
            boolean imageCreated = false;
            Throwable failure = null;
            try {
                requirePodmanBasics(podman);
                imageCreated = ensureImage(client, podman, image, fixture);
                requireImageVisible(podman, image);
                exerciseContainer(client, podman, image, fixture);
                requireParserResilience();
            } catch (Throwable ex) {
                failure = ex;
                throw ex;
            } finally {
                try {
                    cleanup(client, podman, fixture, imageCreated);
                } catch (Throwable cleanupFailure) {
                    if (failure == null) {
                        throw cleanupFailure;
                    }
                    failure.addSuppressed(cleanupFailure);
                }
            }
        }
    }

    /**
     * 校验PodmanBasics
     *
     * @param podman 参数
     */
    private static void requirePodmanBasics(ShellPodmanExec podman) {
        String version = podman.version();
        requireNotBlank(version, "podman version output is blank");
        requireContains(version, "Client:", "podman version missing client information");
        requireContains(version, "Podman", "podman version missing engine information");

        String info = podman.info();
        requireNotBlank(info, "podman info output is blank");
        String lowerInfo = info.toLowerCase(Locale.ROOT);
        if (!lowerInfo.contains("host") && !lowerInfo.contains("version") && !lowerInfo.contains("containers")) {
            throw new IllegalStateException("unexpected podman info output");
        }

        String compose = podman.composeVersion();
        requireNotBlank(compose, "podman-compose version output is blank");
        String lowerCompose = compose.toLowerCase(Locale.ROOT);
        if (lowerCompose.contains("command not found") || lowerCompose.contains("not recognized")
                || lowerCompose.contains("not found") || lowerCompose.contains("error")
                || lowerCompose.contains("no such") || lowerCompose.contains("unknown")) {
            System.out.println("Podman Compose standalone command is unavailable; method returned the expected not-found response");
        } else if (!lowerCompose.contains("compose")) {
            throw new IllegalStateException("unexpected podman-compose version output");
        }
        System.out.println("Podman basics verified");
    }

    /**
     * 确保图片
     *
     * @param client 客户端
     * @param podman 参数
     * @param image 图片
     * @param fixture 参数
     * @return 是否满足条件
     */
    private static boolean ensureImage(ShellSSHClient client, ShellPodmanExec podman, String image, PodmanFixture fixture) {
        if (imageExists(podman, image)) {
            System.out.println("Podman test image already available");
            return false;
        }
        if (LOCAL_IMAGE.equals(image)) {
            if (client.isWindows()) {
                throw new IllegalStateException("please preload test.podman.image on Windows host: " + image);
            }
            buildLocalImage(client, image, fixture.suffix);
            System.out.println("Podman local test image created");
        } else if (client.isWindows()) {
            String pullOutput = client.exec("podman pull " + shellQuote(image), 180000);
            if (pullOutput == null || pullOutput.toLowerCase(Locale.ROOT).contains("error")) {
                throw new IllegalStateException("podman pull failed: " + pullOutput);
            }
            System.out.println("Podman test image pulled");
        } else {
            execChecked(client, "podman pull " + shellQuote(image), 180000);
            System.out.println("Podman test image pulled");
        }
        if (!imageExists(podman, image)) {
            throw new IllegalStateException("podman test image is not available after preparation");
        }
        return true;
    }

    /**
     * 构建Local图片
     *
     * @param client 客户端
     * @param image 图片
     * @param suffix 后缀
     */
    private static void buildLocalImage(ShellSSHClient client, String image, String suffix) {
        String root = "/tmp/easyshell-jsch-image-" + suffix;
        String tar = root + ".tar";
        String command = "set -e; root=" + shellQuote(root) + "; tar=" + shellQuote(tar)
                + "; trap 'rm -rf \"$root\" \"$tar\"' EXIT"
                + "; mkdir -p \"$root/bin\""
                + "; cp /usr/bin/busybox \"$root/bin/busybox\""
                + "; for command in sh sleep echo cat ip hostname; do ln -s busybox \"$root/bin/$command\"; done"
                + "; tar -C \"$root\" -cf \"$tar\" ."
                + "; podman import --change 'CMD [\"/bin/sh\"]'"
                + " --change 'ENV PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin'"
                + " \"$tar\" " + shellQuote(image);
        execChecked(client, command, 60000);
    }

    /**
     * 校验图片Visible
     *
     * @param podman 参数
     * @param image 图片
     */
    private static void requireImageVisible(ShellPodmanExec podman, String image) {
        List<ShellDockerImage> images = ShellDockerParser.images(podman.images());
        require(!images.isEmpty(), "podman images parser returned no images");
        require(images.stream().anyMatch(current -> image.equals(current.getImageName())),
                "podman images parser did not return the prepared image");
    }

    /**
     * 执行exerciseContainer处理
     *
     * @param client 客户端
     * @param podman 参数
     * @param image 图片
     * @param fixture 参数
     */
    private static void exerciseContainer(ShellSSHClient client, ShellPodmanExec podman, String image, PodmanFixture fixture) {
        requireRunCommandOptions(podman, image);
        createRunningContainer(podman, image, fixture);
        requireRunningContainer(podman, fixture);
        requireContainerMetadata(podman, fixture);
        requirePodmanUpdate(podman, image, fixture);
        requirePauseRestartAndRename(podman, fixture);
        requireLogsAndExec(client, podman, fixture);
        requireStopStartAndKill(podman, fixture);
        requireImageLifecycle(client, podman, fixture);
        requireRemoval(podman, image, fixture);
        System.out.println("Podman container and image lifecycle verified");
    }

    /**
     * 校验Run命令Options
     *
     * @param podman 参数
     * @param image 图片
     */
    private static void requireRunCommandOptions(ShellPodmanExec podman, String image) {
        ShellDockerRun preview = new ShellDockerRun();
        preview.setImageName(image);
        preview.setRm(true);
        preview.setPrivileged(true);
        preview.setRestart("unless-stopped");

        ShellDockerRun.DockerPort udp = new ShellDockerRun.DockerPort();
        udp.setOuterPort(12345);
        udp.setInnerPort(53);
        udp.setType("udp");
        preview.setPorts(List.of(udp));

        String command = podman.runCmd(preview);
        requireContains(command, "--rm", "podman run --rm option is missing");
        requireContains(command, "--privileged", "podman run --privileged option is missing");
        requireContains(command, "--restart=" + shellQuote("unless-stopped"), "podman run restart option is missing");
        requireContains(command, "-p 12345:53/udp", "podman run udp port option is missing");
        require(command.contains(shellQuote(image)), "podman run preview image is not quoted");
    }

    /**
     * 创建RunningContainer
     *
     * @param podman 参数
     * @param image 图片
     * @param fixture 参数
     */
    private static void createRunningContainer(ShellPodmanExec podman, String image, PodmanFixture fixture) {
        ShellDockerRun run = new ShellDockerRun();
        run.setContainerName(fixture.containerName);
        run.setImageName(image);
        run.setD(true);
        run.setI(true);
        run.setT(true);
        run.setRm(false);
        run.setRestart("no");
        run.setParams("--hostname " + fixture.hostname);

        ShellDockerRun.DockerEnv env = new ShellDockerRun.DockerEnv();
        env.setName("JSCH_PODMAN_ENV");
        env.setValue(fixture.envValue);
        run.setEnvs(List.of(env));

        ShellDockerRun.DockerLabel label = new ShellDockerRun.DockerLabel();
        label.setName("jsch.test");
        label.setValue(fixture.labelValue);
        run.setLabels(List.of(label));

        ShellDockerRun.DockerVolume volume = new ShellDockerRun.DockerVolume();
        volume.setOuterVolume(fixture.volumeName);
        volume.setInnerVolume("/data");
        run.setVolumes(List.of(volume));

        ShellDockerRun.DockerPort port = new ShellDockerRun.DockerPort();
        port.setOuterPort(0);
        port.setInnerPort(8080);
        port.setType("tcp");
        run.setPorts(List.of(port));

        String command = podman.runCmd(run);
        int parameterIndex = command.indexOf("--hostname " + fixture.hostname);
        int imageIndex = command.lastIndexOf(image);
        require(parameterIndex >= 0 && parameterIndex < imageIndex, "podman run parameters were not emitted before the image");
        requireContains(command, "-p 8080", "podman run port mapping is missing");
        require(!command.contains("-p 0:"), "podman run port mapping should not use zero host port");
        requireContains(command, "-e " + shellQuote("JSCH_PODMAN_ENV=" + fixture.envValue), "podman run environment is missing or unquoted");
        requireContains(command, "--label " + shellQuote("jsch.test=" + fixture.labelValue), "podman run label is missing or unquoted");
        requireContains(command, "-v " + shellQuote(fixture.volumeName + ":/data"), "podman run volume is missing or unquoted");
        requireContains(command, shellQuote(image), "podman run image is not quoted");
        require(command.trim().endsWith(shellQuote(image)), "podman run image is not the final argument");

        String output = podman.run(run);
        requireNotBlank(output, "podman run returned no container id");
        awaitStatus(podman, fixture.containerName, "running", 15000);
        fixture.containerId = inspect(podman, fixture.containerName, "{{.Id}}");
        require(fixture.containerId.matches("[0-9a-f]{12,64}"), "podman run did not create a valid container");

        String json = podman.inspect(fixture.containerName);
        requireNotBlank(json, "podman inspect returned no container data");
        requireContains(json, fixture.hostname, "container hostname is missing from inspect output");
        requireContains(json, "JSCH_PODMAN_ENV=" + fixture.envValue, "container environment is missing from inspect output");
        requireContains(json, "jsch.test", "container label is missing from inspect output");
        requireContains(json, fixture.labelValue, "container label value is missing from inspect output");
        requireContains(json, fixture.volumeName, "container volume is missing from inspect output");
        requireContains(json, "/data", "container mount target is missing from inspect output");
    }

    /**
     * 校验RunningContainer
     *
     * @param podman 参数
     * @param fixture 参数
     */
    private static void requireRunningContainer(ShellPodmanExec podman, PodmanFixture fixture) {
        List<ShellDockerContainer> running = ShellDockerParser.ps(podman.ps());
        ShellDockerContainer current = findContainer(running, fixture.containerName);
        require(current != null, "running podman ps parser did not return the test container");
        require(current.isRunning(), "test container should be running");
        requireNotBlank(current.getImage(), "podman ps parser returned an empty image");
        requireContains(current.getContainerId(), fixture.containerId.substring(0, 12), "podman ps parser returned an unexpected id");

        List<ShellDockerContainer> all = ShellDockerParser.ps(podman.psAll());
        require(findContainer(all, fixture.containerName) != null, "podman ps -a parser did not return the test container");

        List<ShellDockerPort> ports = ShellDockerParser.port(podman.port(fixture.containerName));
        require(!ports.isEmpty(), "podman port parser returned no mappings");
        require(ports.stream().anyMatch(port -> port.getInnerPort().contains("8080/tcp")
                && port.getOuterPort().contains(":")), "podman port parser did not return the expected mapping");
    }

    /**
     * 校验ContainerMetadata
     *
     * @param podman 参数
     * @param fixture 参数
     */
    private static void requireContainerMetadata(ShellPodmanExec podman, PodmanFixture fixture) {
        ShellDockerResource resource = ShellDockerParser.resource(podman.resource(fixture.containerName));
        require(resource != null, "podman resource parser returned null");
        require(resource.getMemory() == 0, "new container should not have a memory limit");
        require(resource.getCpuShares() == 0, "new container should not have cpu shares");
    }

    /**
     * 校验Podman更新
     *
     * @param podman 参数
     * @param image 图片
     * @param fixture 参数
     */
    private static void requirePodmanUpdate(ShellPodmanExec podman, String image, PodmanFixture fixture) {
        ShellDockerResource update = new ShellDockerResource();
        update.setMemory(64);
        update.setMemorySwap(128);
        update.setCpuShares(512);
        update.setNanoCpus(500_000_000L);
        String output = podman.update(update, fixture.containerName);
        require(output != null, "podman update returned null output");

        ShellDockerResource actual = ShellDockerParser.resource(podman.resource(fixture.containerName));
        require(actual != null, "podman resource parser returned null after update");
        require(actual.getMemory() == 64L * 1024 * 1024, "podman memory limit was not applied");
        require(actual.getMemorySwap() == 128L * 1024 * 1024, "podman memory swap limit was not applied");
        require(actual.getCpuShares() == 512, "podman cpu shares were not applied");
        require(actual.getNanoCpus() == 500_000_000L, "podman cpu limit was not converted to nano cpus");
        require(actual.getCpuPeriod() == 0 || actual.getCpuPeriod() == 100000, "podman cpu period should be empty or derived");
        require(actual.getCpuQuota() == 0 || actual.getCpuQuota() == 50000, "podman cpu quota should be empty or derived");

        ShellDockerResource partial = new ShellDockerResource();
        partial.setCpuShares(256);
        podman.update(partial, fixture.containerName);
        actual = ShellDockerParser.resource(podman.resource(fixture.containerName));
        require(actual != null && actual.getCpuShares() == 256, "partial podman update with zero defaults failed");
        require(actual.getMemory() == 64L * 1024 * 1024, "partial update unexpectedly cleared the memory limit");

        ShellDockerRun resourceRun = new ShellDockerRun();
        resourceRun.setContainerName(fixture.resourceContainerName);
        resourceRun.setImageName(image);
        resourceRun.setD(true);
        resourceRun.setI(true);
        resourceRun.setT(true);
        podman.run(resourceRun);
        awaitStatus(podman, fixture.resourceContainerName, "running", 15000);

        ShellDockerResource periodUpdate = new ShellDockerResource();
        periodUpdate.setCpuShares(128);
        periodUpdate.setCpuPeriod(100000);
        periodUpdate.setCpuQuota(50000);
        podman.update(periodUpdate, fixture.resourceContainerName);
        actual = ShellDockerParser.resource(podman.resource(fixture.resourceContainerName));
        require(actual != null && actual.getCpuShares() == 128, "cpu shares were not applied without nano cpus");
        require(actual.getCpuPeriod() == 100000, "podman cpu period was not applied");
        require(actual.getCpuQuota() == 50000, "podman cpu quota was not applied");
        require(actual.getNanoCpus() == 0 || actual.getNanoCpus() == 500_000_000L,
                "period/quota update unexpectedly set nano cpus");

        podman.rmForce(fixture.resourceContainerName);
        require(!containerExists(podman, fixture.resourceContainerName), "resource test container was not removed");
    }

    /**
     * 校验PauseRestart重命名
     *
     * @param podman 参数
     * @param fixture 参数
     */
    private static void requirePauseRestartAndRename(ShellPodmanExec podman, PodmanFixture fixture) {
        podman.pause(fixture.containerName);
        require("paused".equals(inspect(podman, fixture.containerName, "{{.State.Status}}")), "podman pause did not pause the container");
        ShellDockerContainer paused = findContainer(ShellDockerParser.ps(podman.ps()), fixture.containerName);
        require(paused != null && paused.isPaused() && paused.isRunning(), "paused container parser state is incorrect");

        podman.unpause(fixture.containerName);
        require("running".equals(inspect(podman, fixture.containerName, "{{.State.Status}}")), "podman unpause did not resume the container");

        podman.rename(fixture.containerName, fixture.renamedName);
        require("running".equals(inspect(podman, fixture.renamedName, "{{.State.Status}}")), "podman rename did not rename the container");
        fixture.activeContainerName = fixture.renamedName;

        String before = inspect(podman, fixture.renamedName, "{{.State.StartedAt}}");
        sleep(1100);
        podman.restart(fixture.renamedName);
        awaitStatus(podman, fixture.renamedName, "running", 15000);
        String after = inspect(podman, fixture.renamedName, "{{.State.StartedAt}}");
        require(!before.equals(after), "podman restart did not change the start time");
    }

    /**
     * 校验LogsExec
     *
     * @param client 客户端
     * @param podman 参数
     * @param fixture 参数
     */
    private static void requireLogsAndExec(ShellSSHClient client, ShellPodmanExec podman, PodmanFixture fixture) {
        String execOutput = execChecked(client, "podman exec " + shellQuote(fixture.renamedName)
                + " echo " + shellQuote(fixture.execToken), 30000);
        requireContains(execOutput, fixture.execToken, "podman exec output is missing");

        String runOutput = client.exec("podman run -d --name " + shellQuote(fixture.logContainerName)
                + " " + shellQuote(fixture.image) + " sh -c "
                + shellQuote("echo " + fixture.logToken + "; sleep 30"), 30000);
        require(runOutput != null && !runOutput.toLowerCase(Locale.ROOT).contains("error"),
                "podman log container failed to start: " + runOutput);
        sleep(500);
        String logs = podman.logs(fixture.logContainerName);
        requireContains(logs, fixture.logToken, "podman logs did not return the emitted log line");
        podman.rmForce(fixture.logContainerName);
    }

    /**
     * 校验StopStartKill
     *
     * @param podman 参数
     * @param fixture 参数
     */
    private static void requireStopStartAndKill(ShellPodmanExec podman, PodmanFixture fixture) {
        podman.stop(fixture.renamedName);
        require("exited".equals(inspect(podman, fixture.renamedName, "{{.State.Status}}")), "podman stop did not stop the container");
        require(findContainer(ShellDockerParser.ps(podman.ps()), fixture.renamedName) == null,
                "stopped container should not be returned by podman ps");
        ShellDockerContainer exited = findContainer(ShellDockerParser.ps(podman.psExited()), fixture.renamedName);
        require(exited != null && exited.isExited(), "podman ps exited parser did not return the stopped container");

        podman.start(fixture.renamedName);
        awaitStatus(podman, fixture.renamedName, "running", 15000);

        podman.kill(fixture.renamedName);
        awaitStatus(podman, fixture.renamedName, "exited", 15000);
    }

    /**
     * 校验图片Lifecycle
     *
     * @param client 客户端
     * @param podman 参数
     * @param fixture 参数
     */
    private static void requireImageLifecycle(ShellSSHClient client, ShellPodmanExec podman, PodmanFixture fixture) {
        ShellDockerCommit commit = new ShellDockerCommit();
        commit.setContainerId(fixture.containerId);
        commit.setRepository(fixture.commitRepository);
        commit.setTag("test");
        commit.setComment(fixture.commitComment);
        String commitCommand = podman.commitCmd(commit);
        requireContains(commitCommand, "-m " + shellQuote(fixture.commitComment), "podman commit comment was not quoted");

        String commitOutput = podman.commit(commit);
        requireNotBlank(commitOutput, "podman commit returned no image id");
        require(imageExists(podman, fixture.commitImage), "podman commit image is not visible");

        List<ShellDockerImage> images = ShellDockerParser.images(podman.images());
        require(images.stream().anyMatch(current -> current.getImageName() != null
                        && (fixture.commitImage.equals(current.getImageName()) || current.getImageName().endsWith("/" + fixture.commitImage))),
                "podman images parser did not return the committed image");

        List<ShellDockerImageHistory> history = ShellDockerParser.history(podman.history(fixture.commitImage));
        require(!history.isEmpty(), "podman history parser returned no records");
        require(history.stream().anyMatch(current -> current.getComment().contains(fixture.commitComment)),
                "podman history parser did not return the commit comment");

        ShellDockerTag tag = new ShellDockerTag();
        tag.setImageName(fixture.commitImage);
        tag.setNewImageName(fixture.tagImage);
        podman.tag(tag);
        require(imageExists(podman, fixture.tagImage), "podman tag did not create the new image reference");

        ShellDockerSave save = new ShellDockerSave();
        save.setImageName(fixture.commitImage);
        save.setFilePath(fixture.savePath);
        String saveCommand = podman.saveCmd(save);
        requireContains(saveCommand, "podman save -o " + shellQuote(fixture.savePath), "podman save command is malformed");
        podman.save(save);
        if (client.isWindows()) {
            String sizeOutput = client.exec("(Get-Item -LiteralPath " + shellQuote(fixture.savePath) + ").Length", 30000);
            boolean present = sizeOutput != null && sizeOutput.trim().matches("\\d+")
                    && Long.parseLong(sizeOutput.trim()) > 0;
            require(present, "podman save did not create a non-empty archive: " + sizeOutput);
        } else {
            String fileState = execChecked(client, "test -s " + shellQuote(fixture.savePath) + " && echo present || echo missing", 30000);
            require("present".equals(fileState.trim()), "podman save did not create a non-empty archive");
        }

        ShellDockerRmi rmi = new ShellDockerRmi();
        rmi.setImageName(fixture.tagImage);
        rmi.setForce(true);
        podman.rmi(rmi);
        require(!imageExists(podman, fixture.tagImage), "podman rmi parameter object did not remove the tag image");

        podman.rmiForce(fixture.commitImage);
        require(!imageExists(podman, fixture.commitImage), "podman rmi -f did not remove the committed image");
    }

    /**
     * 校验Removal
     *
     * @param podman 参数
     * @param image 图片
     * @param fixture 参数
     */
    private static void requireRemoval(ShellPodmanExec podman, String image, PodmanFixture fixture) {
        String rmOutput = podman.rm(fixture.renamedName);
        requireContains(rmOutput, fixture.renamedName, "podman rm did not return the removed container name");
        require(!containerExists(podman, fixture.renamedName), "podman rm did not remove the stopped container");

        ShellDockerRun secondRun = new ShellDockerRun();
        secondRun.setContainerName(fixture.secondContainerName);
        secondRun.setImageName(image);
        secondRun.setD(true);
        secondRun.setI(true);
        secondRun.setT(true);
        podman.run(secondRun);
        awaitStatus(podman, fixture.secondContainerName, "running", 15000);
        String forceRmOutput = podman.rmForce(fixture.secondContainerName);
        requireContains(forceRmOutput, fixture.secondContainerName, "podman rm -f did not return the removed container name");
        require(!containerExists(podman, fixture.secondContainerName), "podman rm -f did not remove the running container");
    }

    /**
     * 校验ParserResilience
     */
    private static void requireParserResilience() {
        require(ShellDockerParser.ps("Error response from daemon: unavailable").isEmpty(),
                "podman ps parser should ignore non-tabular error output");
        require(ShellDockerParser.images("Error response from daemon: unavailable").isEmpty(),
                "podman images parser should ignore non-tabular error output");
        require(ShellDockerParser.port("Error response from daemon: unavailable").isEmpty(),
                "podman port parser should ignore invalid output");

        ShellDockerResource resource = ShellDockerParser.resource("invalid\t2\t3\t4\t5\t6");
        require(resource != null && resource.getMemory() == 0 && resource.getMemorySwap() == 2,
                "podman resource parser should preserve valid fields around invalid values");

        List<ShellDockerImageHistory> legacy = ShellDockerParser.history("abc\\r\tcreated\\r\tcommand\\r\t1MB\\r\tcomment");
        require(legacy.size() == 1 && "comment".equals(legacy.getFirst().getComment()),
                "podman history parser should remain compatible with the legacy separator");
        System.out.println("Podman parser resilience verified");
    }

    /**
     * 执行cleanup处理
     *
     * @param client 客户端
     * @param podman 参数
     * @param fixture 参数
     * @param imageCreated 图片Created
     */
    private static void cleanup(ShellSSHClient client, ShellPodmanExec podman, PodmanFixture fixture, boolean imageCreated) {
        for (String name : new String[]{fixture.containerName, fixture.renamedName, fixture.activeContainerName,
                fixture.secondContainerName, fixture.resourceContainerName, fixture.logContainerName}) {
            if (name != null) {
                client.exec("podman rm -f " + shellQuote(name));
            }
        }
        for (String image : new String[]{fixture.commitImage, fixture.tagImage}) {
            if (image != null) {
                client.exec("podman rmi -f " + shellQuote(image));
            }
        }
        client.exec("podman volume rm " + shellQuote(fixture.volumeName));
        if (client.isWindows()) {
            client.exec("Remove-Item -LiteralPath " + shellQuote(fixture.savePath) + " -Force -ErrorAction SilentlyContinue");
        } else {
            client.exec("rm -f " + shellQuote(fixture.savePath));
        }
        if (imageCreated) {
            client.exec("podman rmi -f " + shellQuote(fixture.image));
        }
        if (containerExists(podman, fixture.containerName) || containerExists(podman, fixture.renamedName)
                || containerExists(podman, fixture.secondContainerName) || containerExists(podman, fixture.resourceContainerName)) {
            throw new IllegalStateException("podman test container cleanup failed");
        }
    }

    /**
     * 等待状态
     *
     * @param podman 参数
     * @param name 名称
     * @param expected 参数
     * @param timeout 超时时间
     */
    private static void awaitStatus(ShellPodmanExec podman, String name, String expected, long timeout) {
        long deadline = System.currentTimeMillis() + timeout;
        String status = null;
        while (System.currentTimeMillis() < deadline) {
            status = inspect(podman, name, "{{.State.Status}}");
            if (expected.equals(status)) {
                return;
            }
            sleep(200);
        }
        throw new IllegalStateException("podman container " + name + " did not reach " + expected + ", actual: " + status);
    }

    /**
     * 获取inspect
     *
     * @param podman 参数
     * @param id 标识
     * @param format 格式
     * @return 结果字符串
     */
    private static String inspect(ShellPodmanExec podman, String id, String format) {
        String output = podman.inspect(id, format);
        requireNotBlank(output, "podman inspect returned no output");
        return output.trim();
    }

    /**
     * 判断是否图片Exists
     *
     * @param podman 参数
     * @param image 图片
     * @return 是否满足条件
     */
    private static boolean imageExists(ShellPodmanExec podman, String image) {
        String output = podman.inspect(image, "{{.Id}}");
        return output != null && output.trim().matches("(sha256:)?[0-9a-f]{12,64}");
    }

    /**
     * 判断是否containerExists
     *
     * @param podman 参数
     * @param name 名称
     * @return 是否满足条件
     */
    private static boolean containerExists(ShellPodmanExec podman, String name) {
        String output = podman.inspect(name, "{{.Id}}");
        return output != null && output.trim().matches("[0-9a-f]{12,64}");
    }

    /**
     * 查找Container
     *
     * @param containers 参数
     * @param name 名称
     * @return 处理结果
     */
    private static ShellDockerContainer findContainer(List<ShellDockerContainer> containers, String name) {
        return containers.stream()
                .filter(container -> name.equals(container.getNames()))
                .findFirst()
                .orElse(null);
    }

    /**
     * 执行Checked
     *
     * @param client 客户端
     * @param command 命令
     * @param timeout 超时时间
     * @return 结果字符串
     */
    private static String execChecked(ShellSSHClient client, String command, int timeout) {
        if (client.isWindows()) {
            String wrapped = command + "; if ($LASTEXITCODE -ne 0) { Write-Output '__JSCH_PODMAN_EXIT__:' + $LASTEXITCODE }";
            String output = client.exec(wrapped, timeout);
            if (output == null) {
                throw new IllegalStateException("remote command returned null");
            }
            int markerIndex = output.lastIndexOf("__JSCH_PODMAN_EXIT__:");
            if (markerIndex >= 0) {
                throw new IllegalStateException("remote command failed: " + output.substring(markerIndex));
            }
            return output.trim();
        }
        String wrapped = command + "; __jsch_podman_rc=$?; printf '\\n" + EXIT_MARKER + ":%s\\n' \"$__jsch_podman_rc\"";
        String output = client.exec(wrapped, timeout);
        if (output == null) {
            throw new IllegalStateException("remote command returned null");
        }
        int markerIndex = output.lastIndexOf(EXIT_MARKER + ":");
        if (markerIndex < 0) {
            throw new IllegalStateException("remote command did not return an exit status: " + output);
        }
        String exitCode = output.substring(markerIndex + EXIT_MARKER.length() + 1).trim();
        String result = output.substring(0, markerIndex).trim();
        if (!"0".equals(exitCode)) {
            throw new IllegalStateException("remote command failed with exit code " + exitCode + ": " + result);
        }
        return result;
    }

    /**
     * 获取ShellQuote
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String shellQuote(String value) {
        return "'" + value.replace("'", "'\"'\"'") + "'";
    }

    /**
     * 获取值
     *
     * @param property 属性
     * @param args 参数
     * @param index 索引
     * @return 结果字符串
     */
    private static String value(String property, String[] args, int index) {
        String result = System.getProperty(property);
        if (result == null && args.length > index) {
            result = args[index];
        }
        if (result == null) {
            String name = property.substring("test.".length()).toUpperCase(Locale.ROOT).replace('.', '_');
            result = System.getenv("EASYSHELL_TEST_" + name);
        }
        if (result == null || result.isBlank()) {
            throw new IllegalArgumentException("missing integration test value: " + property);
        }
        return result;
    }

    /**
     * 校验
     *
     * @param condition 条件
     * @param message 消息
     */
    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    /**
     * 校验NotBlank
     *
     * @param value 值
     * @param message 消息
     */
    private static void requireNotBlank(String value, String message) {
        require(value != null && !value.isBlank(), message);
    }

    /**
     * 校验Contains
     *
     * @param value 值
     * @param expected 参数
     * @param message 消息
     */
    private static void requireContains(String value, String expected, String message) {
        require(value != null && value.contains(expected), message);
    }

    /**
     * 休眠
     *
     * @param millis 参数
     */
    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("podman regression interrupted", ex);
        }
    }

    /**
     * 获取后缀
     *
     * @return 结果字符串
     */
    private static String suffix() {
        return Long.toString(System.currentTimeMillis(), 36)
                + Integer.toString(ThreadLocalRandom.current().nextInt(0x1000), 36);
    }

    private static final class PodmanFixture {

        private final String suffix = suffix();

        private final String image;

        private final String containerName = "easyshell-jsch-" + this.suffix;

        private final String renamedName = this.containerName + "-renamed";

        private final String secondContainerName = this.containerName + "-rmf";

        private final String resourceContainerName = this.containerName + "-resource";

        private final String logContainerName = this.containerName + "-log";

        private final String volumeName = this.containerName + "-volume";

        private final String hostname = "jsch-host-" + this.suffix;

        private final String envValue = "env value " + this.suffix;

        private final String labelValue = "label value " + this.suffix;

        private final String execToken = "jsch-exec-" + this.suffix;

        private final String logToken = "jsch-log-" + this.suffix;

        private final String commitRepository = "easyshell-jsch-commit-" + this.suffix;

        private final String commitComment = "jsch podman commit comment " + this.suffix;

        private final String commitImage = this.commitRepository + ":test";

        private final String tagImage = "easyshell-jsch-tag-" + this.suffix + ":test";

        private final String savePath;

        private String containerId;

        private String activeContainerName;

        /**
         * 构造PodmanFixture实例
         *
         * @param image 图片
         * @param client 客户端
         */
        private PodmanFixture(String image, ShellSSHClient client) {
            this.image = image;
            if (client.isWindows()) {
                String home = client.getUserHome();
                if (!home.endsWith("\\")) {
                    home = home + "\\";
                }
                this.savePath = home + "easyshell jsch podman " + this.suffix + ".tar";
            } else {
                this.savePath = "/tmp/easyshell jsch podman " + this.suffix + ".tar";
            }
        }
    }
}
