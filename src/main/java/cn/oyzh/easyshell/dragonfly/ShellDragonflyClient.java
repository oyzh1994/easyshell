package cn.oyzh.easyshell.dragonfly;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.easyshell.resp.ShellRespProtocol;

/**
 * DRAGONFLY 协议客户端入口，公共实现复用 {@link ShellJedisRespClient}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellDragonflyClient extends ShellJedisRespClient {

    /**
     * 构造客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellDragonflyClient(ShellConnect shellConnect) {
        super(shellConnect, ShellRespProtocol.DRAGONFLY);
    }

    /**
     * 获取 Dragonfly 实际服务端版本号
     *
     * @return Dragonfly 版本号
     */
    public String getDragonflyVersion() {
        String version = this.infoProp().getProp("server", "dragonfly_version");
        return version == null || version.isBlank() ? this.getActualVersion() : version;
    }
}
