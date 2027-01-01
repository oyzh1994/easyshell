package cn.oyzh.easyshell.redis;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.easyshell.resp.ShellRespProtocol;

/**
 * REDIS 协议客户端入口，公共实现复用 {@link ShellJedisRespClient}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRedisClientV2 extends ShellJedisRespClient {

    /**
     * 构造客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellRedisClientV2(ShellConnect shellConnect) {
        super(shellConnect, ShellRespProtocol.REDIS);
    }
}
