package cn.oyzh.easyshell.oceanbase;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.QaDefaults;
import cn.oyzh.easyshell.qa.record.AdvancedFilterScenario;
import cn.oyzh.easyshell.qa.record.ColumnMetadataScenario;
import cn.oyzh.easyshell.qa.record.CompositeRecordScenario;
import cn.oyzh.easyshell.qa.record.ConstraintEffectScenario;
import cn.oyzh.easyshell.qa.record.DataTypeScenario;
import cn.oyzh.easyshell.qa.record.DefaultValueScenario;
import cn.oyzh.easyshell.qa.record.DeleteScenario;
import cn.oyzh.easyshell.qa.record.FilterScenario;
import cn.oyzh.easyshell.qa.record.GeneratedColumnScenario;
import cn.oyzh.easyshell.qa.record.InsertScenario;
import cn.oyzh.easyshell.qa.record.MultiDeleteFailureScenario;
import cn.oyzh.easyshell.qa.record.NoPrimaryKeyScenario;
import cn.oyzh.easyshell.qa.record.OceanbaseRecordDriver;
import cn.oyzh.easyshell.qa.record.PagingScenario;
import cn.oyzh.easyshell.qa.record.RecordDriver;
import cn.oyzh.easyshell.qa.record.RecordScenario;
import cn.oyzh.easyshell.qa.record.TriggerEffectScenario;
import cn.oyzh.easyshell.qa.record.UpdateScenario;
import cn.oyzh.easyshell.qa.record.ViewScenario;
import org.junit.Assume;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * OceanBase 真库记录页 lane：真实连接 + 真实树节点 target。
 *
 * <p>会话打开 ANSI_QUOTES，使记录场景中的标准双引号标识符在 MySQL 兼容模式下同样生效。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class OceanbaseRecordLiveTest {

    private static final String HOST = property("oceanbase.host", "OCEANBASE_HOST", "127.0.0.1");
    private static final int PORT = Integer.parseInt(property("oceanbase.port", "OCEANBASE_PORT", "2881"));
    private static final String USER = property("oceanbase.user", "OCEANBASE_USER", "root@test");
    private static final String PASSWORD = property("oceanbase.password", "OCEANBASE_PASSWORD",
            QaDefaults.password("OCEANBASE"));
    private static final String DATABASE = "easyshell_oceanbase_record_live";

    /**
     * 启动 JavaFX 与驱动上下文。
     *
     * @throws Throwable 异常
     */
    @BeforeClass
    public static void setUp() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    /**
     * 运行 OceanBase 记录页真库场景矩阵。
     */
    @Test
    public void oceanbaseRecordScenarios() {
        Assume.assumeTrue("OceanBase endpoint is not reachable", isReachable(HOST, PORT));
        ShellOceanbaseClient client = null;
        try {
            client = open();
            prepare(client, DATABASE);
            OceanbaseRecordDriver driver = new OceanbaseRecordDriver(client, DATABASE);
            CoverageMatrix matrix = new CoverageMatrix();
            runScenarios(driver, matrix);
            System.out.println(matrix.render());
            assertFalse("存在失败的测试单元格:" + matrix.failureSummary(), matrix.hasFailure());
        } catch (Throwable ex) {
            throw new AssertionError("OceanBase 记录矩阵执行失败: " + ex, ex);
        } finally {
            if (client != null) {
                try {
                    client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + DATABASE + "`");
                } catch (Exception ignored) {
                    // 清理失败不掩盖测试结论。
                }
                client.close();
            }
        }
    }

    /**
     * 准备临时库与会话字符集。
     *
     * @param client   客户端
     * @param database 库名
     */
    private static void prepare(ShellOceanbaseClient client, String database) {
        client.executeSqlSimple(null, null, "DROP DATABASE IF EXISTS `" + database + "`");
        client.executeSqlSimple(null, null, "CREATE DATABASE `" + database + "` CHARACTER SET utf8mb4");
        client.executeSqlSimple(database, null, "SET SESSION sql_mode = CONCAT(@@sql_mode, ',ANSI_QUOTES')");
    }

    /**
     * 执行全部记录场景。
     *
     * @param driver 驱动
     * @param matrix 矩阵
     */
    private static void runScenarios(RecordDriver driver, CoverageMatrix matrix) {
        List<RecordScenario> scenarios = List.of(
                new ColumnMetadataScenario(),
                new DefaultValueScenario(),
                new GeneratedColumnScenario(),
                new ConstraintEffectScenario(),
                new TriggerEffectScenario(),
                new InsertScenario(),
                new DeleteScenario(),
                new MultiDeleteFailureScenario(),
                new UpdateScenario(),
                new NoPrimaryKeyScenario(),
                new DataTypeScenario(),
                new FilterScenario(),
                new AdvancedFilterScenario(),
                new PagingScenario(),
                new ViewScenario(),
                new CompositeRecordScenario());
        for (RecordScenario scenario : scenarios) {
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

    /**
     * 打开真实 OceanBase 客户端。
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellOceanbaseClient open() throws Throwable {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.OCEANBASE);
        connect.setHost(HOST + ":" + PORT);
        connect.setUser(USER);
        connect.setPassword(PASSWORD);
        connect.setDatabase("test");
        connect.setConnectTimeOut(120);
        ShellOceanbaseClient client = new ShellOceanbaseClient(connect);
        client.start(120000);
        assertTrue(client.isConnected());
        return client;
    }

    /**
     * 判断端点是否可达。
     *
     * @param host 主机
     * @param port 端口
     * @return 是否可达
     */
    private static boolean isReachable(String host, int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 读取配置项。
     *
     * @param property     系统属性
     * @param environment  环境变量
     * @param defaultValue 默认值
     * @return 配置值
     */
    private static String property(String property, String environment, String defaultValue) {
        return System.getProperty(property, System.getenv().getOrDefault(environment, defaultValue));
    }
}