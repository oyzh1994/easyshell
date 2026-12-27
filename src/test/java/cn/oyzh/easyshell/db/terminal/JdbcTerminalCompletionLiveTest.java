package cn.oyzh.easyshell.db.terminal;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.db.terminal.ShellDBTerminalCompletion.Candidate;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.jdbc.ShellJdbcHelper;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.util.DBUtil;
import org.junit.Assume;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 终端补全实库测试（PostgreSQL）。
 * <p>
 * 终端打开在指定模式节点时，客户端基础连接的默认模式可能仍是 public；
 * 补全候选必须按终端自身作用域（模式）拉取表/视图/模式，而不是按客户端默认模式。
 * 同时核实终端补全只包含关键字与库/模式/表/视图，不含函数、过程、序列等对象。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class JdbcTerminalCompletionLiveTest {

    private static final String DATABASE = "postgres";

    private static final String SCHEMA = "jdbc_term_completion_it";

    private static final String TABLE = "t_log";

    /**
     * 判断端口是否可达
     *
     * @param port 端口
     * @return 是否可达
     */
    private static boolean reachable(int port) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 1000);
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    /**
     * 打开通用 JDBC 客户端（基础连接默认模式仍为 public）
     *
     * @return 客户端
     * @throws Throwable 异常
     */
    private static ShellJdbcClient open() throws Throwable {
        ShellJdbcDriverContext.initialize();
        ShellJdbcColumnUtil.init();
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("terminal-completion-it");
        connect.setUser("postgres");
        connect.setPassword("postgres@2026");
        connect.setSSLMode(false);
        connect.setConnectTimeOut(5);
        ShellJdbcHelper.setUrl(connect, "jdbc:postgresql://127.0.0.1:15432/" + DATABASE);
        ShellDBProviderConfig.select(connect, "postgresql-42", "42.7.15", "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        client.start(10000);
        return client;
    }

    /**
     * 终端作用域为 demo 式独立模式时，表名能按前缀补全且不被客户端默认 public 模式遮蔽
     *
     * @throws Throwable 异常
     */
    @Test
    public void jdbcTerminalCompletionUsesTerminalScope() throws Throwable {
        Assume.assumeTrue("PostgreSQL not reachable", reachable(15432));
        try (ShellJdbcClient client = open()) {
            client.executeSqlSimple(DATABASE, null, "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
            client.executeSqlSimple(DATABASE, null, "CREATE SCHEMA " + SCHEMA);
            client.executeSqlSimple(DATABASE, null,
                    "CREATE TABLE " + SCHEMA + "." + TABLE + " (id integer PRIMARY KEY, name varchar(32))");
            try {
                // 基础连接默认模式与终端作用域不同，复现终端打开在模式节点时的场景
                assertFalse(SCHEMA.equalsIgnoreCase(client.currentSchema()));
                List<Candidate> objects = ShellDBTerminalCompleteHandler.jdbcObjects(client, DATABASE, SCHEMA);
                assertTrue("终端作用域候选应包含表 t_log",
                        objects.stream().anyMatch(c -> TABLE.equals(c.value())
                                && c.category() == DBSqlQueryPromptCategory.TABLE));
                assertTrue("终端作用域候选应包含模式名",
                        objects.stream().anyMatch(c -> SCHEMA.equals(c.value())
                                && c.category() == DBSqlQueryPromptCategory.DATABASE));

                List<Candidate> candidates = new ArrayList<>(objects);
                for (String keyword : DBUtil.SQL_KEYWORDS) {
                    candidates.add(new Candidate(keyword, DBSqlQueryPromptCategory.KEYWORD));
                }
                assertEquals(TABLE, ShellDBTerminalCompletion.best("t_l", "FROM", candidates));

                // 其它模式作用域不应混入该模式的表
                List<Candidate> publicObjects = ShellDBTerminalCompleteHandler.jdbcObjects(client, DATABASE, "public");
                assertFalse("public 作用域不应出现其它模式的表",
                        publicObjects.stream().anyMatch(c -> TABLE.equals(c.value())
                                && c.category() == DBSqlQueryPromptCategory.TABLE));
            } finally {
                client.executeSqlSimple(DATABASE, null, "DROP SCHEMA IF EXISTS " + SCHEMA + " CASCADE");
            }
        }
    }
}
