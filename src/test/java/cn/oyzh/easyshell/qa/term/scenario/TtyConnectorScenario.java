package cn.oyzh.easyshell.qa.term.scenario;

import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.term.TermAssert;
import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;
import cn.oyzh.fx.tty.TtyStreamConnector;
import com.jediterm.core.util.TermSize;

/**
 * 通用场景：终端连接器构造、名称、连接状态与尺寸设置。
 *
 * <p>通过每个协议自己的 TtyConnector 实现验证 getName / isConnected /
 * terminalSizeProperty 链路，避免只测协议客户端却漏掉终端侧适配。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class TtyConnectorScenario implements TermScenario {

    private static final String NAME = "tty-connector";

    @Override
    public String name() {
        return NAME;
    }

    @Override
    public void run(TermDriver driver, CoverageMatrix matrix) {
        TermAssert.check(driver, matrix, NAME, "connector-basics", () -> {
            ShellBaseClient client = driver.newClient();
            TtyStreamConnector connector = driver.newConnector(client);
            TermAssert.equals(driver.ttyName(), connector.getName(), "连接器名称错误");
            TermAssert.isTrue(!connector.isConnected(), "未连接连接器 isConnected 应为 false");
            TermAssert.equals(0, connector.waitFor(), "waitFor 应为 0");
        });

        TermAssert.check(driver, matrix, NAME, "connector-resize", () -> {
            ShellBaseClient client = driver.newClient();
            TtyStreamConnector connector = driver.newConnector(client);
            TermSize size = new TermSize(120, 40);
            connector.resize(size);
            TermAssert.equals(size, connector.getTermSize(), "终端尺寸未写入属性");
            TermAssert.equals(120, connector.getTermSize().getColumns(), "列数错误");
            TermAssert.equals(40, connector.getTermSize().getRows(), "行数错误");
        });
    }
}
