package cn.oyzh.easyshell.qa;

import cn.oyzh.easyshell.qa.term.TermDriver;
import cn.oyzh.easyshell.qa.term.TermScenario;
import cn.oyzh.easyshell.qa.term.driver.MoshTermDriver;
import cn.oyzh.easyshell.qa.term.driver.RloginTermDriver;
import cn.oyzh.easyshell.qa.term.driver.RshTermDriver;
import cn.oyzh.easyshell.qa.term.driver.SerialTermDriver;
import cn.oyzh.easyshell.qa.term.driver.SshTermDriver;
import cn.oyzh.easyshell.qa.term.driver.TelnetTermDriver;
import cn.oyzh.easyshell.qa.term.scenario.AuthPromptScenario;
import cn.oyzh.easyshell.qa.term.scenario.ClientStateScenario;
import cn.oyzh.easyshell.qa.term.scenario.ConnectTypeScenario;
import cn.oyzh.easyshell.qa.term.scenario.ExecCommandScenario;
import cn.oyzh.easyshell.qa.term.scenario.MoshKeyScenario;
import cn.oyzh.easyshell.qa.term.scenario.OscWorkDirScenario;
import cn.oyzh.easyshell.qa.term.scenario.RshPtyScenario;
import cn.oyzh.easyshell.qa.term.scenario.SerialDataScenario;
import cn.oyzh.easyshell.qa.term.scenario.ServerParserScenario;
import cn.oyzh.easyshell.qa.term.scenario.TtyConnectorScenario;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;

/**
 * 终端协议测试矩阵运行器。
 *
 * <p>遍历「已接入协议 × 已注册场景」：ssh、telnet、rlogin、rsh、serial、mosh
 * 共用一组通用场景（类型分派、客户端状态、连接器契约），各自再叠加协议专有场景
 * （OSC 工作目录、命令注入、服务端解析、提示认证、rsh pty、串口队列、mosh 按键）。
 * 协议不具备的能力显式记录 SKIP，结果汇总成覆盖矩阵，杜绝静默跳过。</p>
 *
 * <p>新增协议：在 {@link #drivers()} 注册；新增场景：在 {@link #scenarios()} 注册。
 * 两者自动组合，无需为每个协议单独写测试类。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class TerminalProtocolMatrixTest {

    /**
     * 启动 JavaFX toolkit：mosh 按键映射构造 KeyEvent、连接器尺寸属性依赖 JavaFX 运行时。
     */
    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 已接入的协议驱动。
     *
     * @return 驱动列表
     */
    private static List<TermDriver> drivers() {
        return List.of(
                new SshTermDriver(),
                new TelnetTermDriver(),
                new RloginTermDriver(),
                new RshTermDriver(),
                new SerialTermDriver(),
                new MoshTermDriver());
    }

    /**
     * 已注册的场景。
     *
     * @return 场景列表
     */
    private static List<TermScenario> scenarios() {
        return List.of(
                new ConnectTypeScenario(),
                new ClientStateScenario(),
                new TtyConnectorScenario(),
                new AuthPromptScenario(),
                new OscWorkDirScenario(),
                new ExecCommandScenario(),
                new ServerParserScenario(),
                new RshPtyScenario(),
                new SerialDataScenario(),
                new MoshKeyScenario());
    }

    /**
     * 运行整个矩阵并断言无失败单元格。
     */
    @Test
    public void runTerminalProtocolMatrix() {
        CoverageMatrix matrix = new CoverageMatrix();
        for (TermDriver driver : this.drivers()) {
            try {
                for (TermScenario scenario : this.scenarios()) {
                    this.runScenario(scenario, driver, matrix);
                }
            } finally {
                driver.close();
            }
        }
        String report = matrix.render("Terminal protocol QA coverage matrix");
        System.out.println(report);
        assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
    }

    /**
     * 运行单个场景，失败不影响后续场景。
     */
    private void runScenario(TermScenario scenario, TermDriver driver, CoverageMatrix matrix) {
        int before = matrix.failureCount();
        try {
            scenario.run(driver, matrix);
        } catch (AssertionError ex) {
            if (matrix.failureCount() == before) {
                matrix.record(scenario.name(), driver.id(), CoverageMatrix.Status.FAIL,
                        String.valueOf(ex.getMessage()));
            }
        } catch (Exception ex) {
            matrix.record(scenario.name(), driver.id(), CoverageMatrix.Status.FAIL,
                    "场景异常: " + ex);
        }
    }
}
