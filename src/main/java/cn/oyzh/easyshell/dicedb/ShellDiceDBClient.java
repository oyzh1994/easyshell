package cn.oyzh.easyshell.dicedb;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.resp.ShellJedisRespClient;
import cn.oyzh.easyshell.resp.ShellRespProtocol;

/**
 * DiceDB 协议客户端入口，公共实现复用 {@link ShellJedisRespClient}。
 * <p>
 * DiceDB 1.0 提供 Valkey/Redis 兼容命令集与完整 INFO/COMMAND 元数据，协议层仅保留入口。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellDiceDBClient extends ShellJedisRespClient {

    /**
     * 构造客户端
     *
     * @param shellConnect 连接信息
     */
    public ShellDiceDBClient(ShellConnect shellConnect) {
        super(shellConnect, ShellRespProtocol.DICEDB);
    }
}
