package cn.oyzh.easyshell.kividb;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.easyshell.resp.ShellRespProtocol;

/**
 * KiviDB 协议客户端入口，公共实现复用 {@link ShellJedisRespClient}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKiviDBClient extends ShellJedisRespClient {

    /**
     * 构造客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellKiviDBClient(ShellConnect shellConnect) {
        super(shellConnect, ShellRespProtocol.KIVIDB);
    }
}
