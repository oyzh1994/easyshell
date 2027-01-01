package cn.oyzh.easyshell.qa.nosql.full;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.ShellDataExport;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.scenario.ScenarioAssert;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import org.junit.AssumptionViolatedException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;

/**
 * 非 SQL 完整矩阵公共脚手架。
 *
 * <p>连接配置来自真实导出的连接文件（默认桌面导出文件，可用
 * {@code -Deasyshell.conn} 覆盖）；从中按 type 选出真实连接对象作为模板，
 * 端点/凭据再用 -D 覆盖到当前可执行的真服务容器，其余参数（超时、字符集、
 * 类型等）保留导出文件原值。这样既能证明「使用了真实连接数据」，又能把测试
 * 指向本次可连通的服务。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public final class NoSqlFullSupport {

    private NoSqlFullSupport() {
    }

    /** 默认导出连接文件。 */
    public static final String DEFAULT_CONNECT_FILE = "/Users/oyzh/Desktop/EasyShell-连接-2026-12-15.json";

    /** 协议标识。 */
    public static final String REDIS = "redis";
    public static final String VALKEY = "valkey";
    public static final String TENDIS = "tendis";
    public static final String KVROCKS = "kvrocks";
    public static final String GARNET = "garnet";
    public static final String ZK = "zk";
    public static final String MONGO = "mongo";
    public static final String ETCDV3 = "etcdv3";

    /**
     * 读取导出文件里的全部连接（走产品自身的反序列化入口）。
     */
    public static List<ShellConnect> loadExports() throws Exception {
        String file = System.getProperty("easyshell.conn", DEFAULT_CONNECT_FILE);
        Path path = Path.of(file);
        if (!Files.exists(path)) {
            throw new AssumptionViolatedException("导出连接文件不存在: " + file);
        }
        ShellDataExport data = ShellDataExport.fromJSON(Files.readString(path));
        if (data.getConnects() == null || data.getConnects().isEmpty()) {
            throw new IllegalStateException("导出文件未解析出任何连接: " + file);
        }
        return data.getConnects();
    }

    /**
     * 按 type 找到第一个真实连接作为模板（证明导出数据被使用）。
     */
    public static ShellConnect template(List<ShellConnect> connects, String type) {
        return connects.stream()
                .filter(c -> type.equalsIgnoreCase(c.getType()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("导出文件缺少 type=" + type + " 的连接"));
    }

    /**
     * 基于导出模板构造连接：保留导出参数，端点/凭据用 -D 覆盖（默认当前真服务容器）。
     */
    private static ShellConnect build(ShellConnect tpl, String[] host, String[] user, String[] password, String[] authDb) {
        ShellConnect connect = new ShellConnect();
        connect.copy(tpl);
        connect.setHost(System.getProperty(host[0], host[1]));
        connect.setUser(System.getProperty(user[0], user[1]));
        connect.setPassword(System.getProperty(password[0], password[1]));
        if (authDb != null) {
            connect.setMongoAuthDatabase(System.getProperty(authDb[0], authDb[1]));
        }
        connect.setConnectTimeOut(tpl.getConnectTimeOut() == null ? 5 : tpl.getConnectTimeOut());
        return connect;
    }

    /** Redis 真服务连接（模板取自导出文件，端点默认 qa-redis）。 */
    public static ShellConnect redis(List<ShellConnect> connects) {
        return build(template(connects, "Redis"),
                new String[]{"redis.host", "127.0.0.1:16379"},
                new String[]{"redis.user", "admin"},
                new String[]{"redis.password", "123456"}, null);
    }

    /** Valkey 真服务连接（模板取自导出文件，端点默认 qa-valkey）。 */
    public static ShellConnect valkey(List<ShellConnect> connects) {
        return build(template(connects, "Valkey"),
                new String[]{"valkey.host", "127.0.0.1:16380"},
                new String[]{"valkey.user", "admin"},
                new String[]{"valkey.password", "123456"}, null);
    }

    /** Tendis 真服务连接（模板取自导出文件，端点默认本地端口转发 16381）。 */
    public static ShellConnect tendis(List<ShellConnect> connects) {
        ShellConnect connect = build(template(connects, "Tendis"),
                new String[]{"tendis.host", "127.0.0.1:16381"},
                new String[]{"tendis.user", ""},
                new String[]{"tendis.password", "123456"}, null);
        connect.setReadonly(false);
        return connect;
    }

    /** Garnet 真服务连接（模板取自导出文件，端点默认本地端口转发 16383）。 */
    public static ShellConnect garnet(List<ShellConnect> connects) {
        ShellConnect connect = build(template(connects, "Garnet"),
                new String[]{"garnet.host", "127.0.0.1:16383"},
                new String[]{"garnet.user", ""},
                new String[]{"garnet.password", "123456"}, null);
        connect.setReadonly(false);
        return connect;
    }

    /** KVRocks 真服务连接（模板取自导出文件，端点默认本地端口转发 16382）。 */
    public static ShellConnect kvrocks(List<ShellConnect> connects) {
        ShellConnect connect = build(template(connects, "KVRocks"),
                new String[]{"kvrocks.host", "127.0.0.1:16382"},
                new String[]{"kvrocks.user", ""},
                new String[]{"kvrocks.password", "123456"}, null);
        connect.setReadonly(false);
        return connect;
    }

    /** ZK 真服务连接（模板取自导出文件，端点默认 qa-zk）。 */
    public static ShellConnect zk(List<ShellConnect> connects) {
        ShellConnect connect = build(template(connects, "ZK"),
                new String[]{"zk.host", "127.0.0.1:2181"},
                new String[]{"zk.user", ""},
                new String[]{"zk.password", ""}, null);
        connect.setReadonly(false);
        return connect;
    }

    /** Mongo 真服务连接（模板取自导出文件，端点默认 qa-mongo）。 */
    public static ShellConnect mongo(List<ShellConnect> connects) {
        return build(template(connects, "MongoDB"),
                new String[]{"mongo.host", "127.0.0.1:27017"},
                new String[]{"mongo.user", "admin"},
                new String[]{"mongo.password", "mongo@2026"},
                new String[]{"mongo.authDatabase", "admin"});
    }

    /** 端点连通性探测。 */
    public static boolean reachable(String hostPort) {
        String[] parts = hostPort.split(":");
        if (parts.length < 2) {
            return false;
        }
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress(parts[0], Integer.parseInt(parts[parts.length - 1])), 1000);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    /** 断言并记录（允许受检异常）。 */
    public static void check(String driver, CoverageMatrix matrix,
                             String scenario, String step, ScenarioAssert.ThrowingRunnable body) {
        ScenarioAssert.checkThrows(driver, matrix, scenario, step, body);
    }

    /** 显式跳过。 */
    public static void skip(String driver, CoverageMatrix matrix, String scenario, String step, String reason) {
        ScenarioAssert.skip(driver, matrix, scenario, step, reason);
    }

    /** 相等断言（字符串化）。 */
    public static void eq(Object expected, Object actual, String message) {
        ScenarioAssert.equals(expected, actual, message);
    }

    /** 随机后缀。 */
    public static String suffix() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    /** 空值安全字符串。 */
    public static String str(Object value) {
        return Objects.toString(value, "");
    }

    /** 启动 FX toolkit（终端面板需要）。 */
    public static void ensureFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /** 在 FX 线程执行终端求值，返回输出字符串；命令异常直接抛出。 */
    public static String eval(java.util.concurrent.Callable<TerminalExecuteResult> task) {
        TerminalExecuteResult result = runOnFx(task);
        if (result == null) {
            throw new AssertionError("终端求值返回 null");
        }
        if (result.getException() != null) {
            throw new AssertionError("终端命令异常", result.getException());
        }
        return str(result.getResult());
    }

    /** 输出矩阵并断言无 FAIL。 */
    public static void finishMatrix(String label, CoverageMatrix matrix) {
        System.out.println(matrix.render());
        org.junit.Assert.assertFalse(label + " 存在失败: " + matrix.failureSummary(), matrix.hasFailure());
    }
}
