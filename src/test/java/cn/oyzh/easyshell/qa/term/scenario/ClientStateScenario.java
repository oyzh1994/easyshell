package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;

/**
 * 通用场景：客户端初始状态与 ShellBaseClient 默认契约。
 *
 * <p>未 start 的客户端必须处于 NOT_INITIALIZED、未连接、已关闭、非连接中，
 * 状态属性可用；状态枚举 isConnected 语义与 ZK 状态映射对全部协议一致。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class ClientStateScenario implements TermScenario {

    private static final String NAME = "client-state";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        TermAssert.check(driver, matrix, NAME, "idle-state", () -> {
            ShellBaseClient client = driver.newClient();
            TermAssert.equals(ShellConnState.NOT_INITIALIZED, client.getState(), "初始状态错误");
            TermAssert.isTrue(!client.isConnected(), "未连接客户端 isConnected 应为 false");
            TermAssert.isTrue(client.isClosed(), "未连接客户端 isClosed 应为 true");
            TermAssert.isTrue(!client.isConnecting(), "未连接客户端 isConnecting 应为 false");
            TermAssert.isTrue(client.stateProperty() != null, "状态属性不应为空");
            TermAssert.isTrue(client.getShellConnect() != null, "连接配置不应为空");
        });

        TermAssert.check(driver, matrix, NAME, "state-enum", () -> {
            TermAssert.isTrue(ShellConnState.CONNECTED.isConnected(), "CONNECTED 应为已连接");
            TermAssert.isTrue(ShellConnState.RECONNECTED.isConnected(), "RECONNECTED 应为已连接");
            TermAssert.isTrue(!ShellConnState.NOT_INITIALIZED.isConnected(), "NOT_INITIALIZED 应为未连接");
            TermAssert.isTrue(!ShellConnState.CONNECTING.isConnected(), "CONNECTING 应为未连接");
            TermAssert.isTrue(!ShellConnState.INTERRUPTED.isConnected(), "INTERRUPTED 应为未连接");
            TermAssert.equals(ShellConnState.CONNECTED,
                    ShellConnState.valueOfZK(org.apache.zookeeper.Watcher.Event.KeeperState.SyncConnected),
                    "ZK SyncConnected 映射错误");
            TermAssert.equals(ShellConnState.INTERRUPTED,
                    ShellConnState.valueOfZK(org.apache.zookeeper.Watcher.Event.KeeperState.Disconnected),
                    "ZK Disconnected 映射错误");
            TermAssert.equals(ShellConnState.CLOSED,
                    ShellConnState.valueOfZK(org.apache.zookeeper.Watcher.Event.KeeperState.Expired),
                    "ZK Expired 映射错误");
        });
    }
}
