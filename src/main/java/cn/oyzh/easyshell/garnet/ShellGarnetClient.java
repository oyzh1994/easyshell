package cn.oyzh.easyshell.garnet;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.easyshell.resp.ShellRespProtocol;

/**
 * GARNET 协议客户端入口，公共实现复用 {@link ShellJedisRespClient}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetClient extends ShellJedisRespClient {

    /**
     * 构造客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellGarnetClient(ShellConnect shellConnect) {
        super(shellConnect, ShellRespProtocol.GARNET);
    }
}
