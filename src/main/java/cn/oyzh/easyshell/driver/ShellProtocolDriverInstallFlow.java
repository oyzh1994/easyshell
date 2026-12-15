package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverPackageInstaller;
import cn.oyzh.common.driver.DriverVersions;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;

import java.util.function.Consumer;

/**
 * 协议驱动安装 / 升级的公共收尾流程。
 *
 * <p>一键升级与安装页都会落盘驱动包；真正让它生效还要把守卫结论清掉、把新 jar 接进
 * 应用类路径、写默认版本记录，并告诉调用方是否换了实际生效的那一套（换套需要重启）。
 * 这些步骤收在一处，避免驱动列表的快捷升级漏掉某一步。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class ShellProtocolDriverInstallFlow {

    /**
     * 协议驱动安装结果。
     *
     * @param installed 安装器结果
     * @param switched  是否从另一套已生效版本切换过来（需要重启才真正换 jar）
     */
    public record Result(DriverPackageInstaller.Installed installed, boolean switched) {

        /**
         * 新安装的版本号。
         *
         * @return 版本号
         */
        public String version() {
            return this.installed == null ? null : this.installed.version();
        }
    }

    /**
     * 构造ShellProtocolDriverInstallFlow实例
     */
    private ShellProtocolDriverInstallFlow() {
    }

    /**
     * 安装或升级协议驱动并让它生效。
     *
     * @param protocol 协议驱动
     * @param version  目标版本
     * @param progress 下载进度回调，可为 null
     * @return 安装结果与是否发生版本切换
     * @throws Exception 下载、校验或写入失败
     */
    public static Result install(DriverPackage protocol, String version,
                                 Consumer<String> progress) throws Exception {
        if (protocol == null) {
            throw new IllegalArgumentException("protocol driver is required");
        }
        String protocolKey = protocol.getProtocols().isEmpty()
                ? protocol.getId() : protocol.getProtocols().getFirst();
        String previousActive = ShellProtocolDriverRegistry.INSTANCE.activeVersion(protocolKey);
        DriverPackageInstaller.Installed installed =
                ShellProtocolDriverRegistry.INSTANCE.install(protocol, version, progress);
        // 装完驱动要让连接前的校验重新判定，否则本次会话仍用旧结论
        ShellProtocolDriverGuard.forget(protocolKey);
        for (String item : protocol.getProtocols()) {
            ShellProtocolDriverGuard.forget(item);
        }
        // 协议业务代码在编译期就引用了这些类库，jar 必须接进应用类路径才用得上
        ShellDriverClassLoaders.append(protocol);
        // 自检刚装好的这套 jar：能脱离构建类路径加载出入口类，才算装对了
        ShellDriverClassLoaders.DriverJarCheck check =
                ShellDriverClassLoaders.selfCheck(protocol);
        if (!check.loadable()) {
            JulLog.warn("protocol driver self-check after install: " + check.describe());
        }
        // 协议类库一个 JVM 只装得下一套：装了哪个版本，它就是默认要用的那个
        // （同协议的多条驱动线只留这一条记录，否则重启后又变回另一条线）
        ShellProtocolDriverRegistry.INSTANCE.setDefaultVersion(protocol, installed.version());
        boolean switched = StringUtil.isNotBlank(previousActive)
                && DriverVersions.compare(previousActive, installed.version()) != 0;
        return new Result(installed, switched);
    }
}
