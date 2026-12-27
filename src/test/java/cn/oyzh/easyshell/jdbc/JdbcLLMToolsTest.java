package cn.oyzh.easyshell.jdbc;

import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import dev.langchain4j.agent.tool.Tool;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 通用 JDBC 兼容模式 LLM 工具纯单元测试。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class JdbcLLMToolsTest {

    /**
     * 工具清单应包含连接信息、执行与只读元数据工具。
     */
    @Test
    public void toolNamesDeclared() {
        Set<String> names = new HashSet<>();
        for (Method method : ShellJdbcLLMTools.class.getDeclaredMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                names.add(tool.name());
            }
        }
        List<String> expected = List.of(
                "jdbc_get_database_info",
                "jdbc_get_current_scope",
                "jdbc_get_server_version",
                "jdbc_execute_sql",
                "jdbc_execute_sql_raw",
                "jdbc_list_scopes",
                "jdbc_list_tables",
                "jdbc_list_views",
                "jdbc_show_create_table",
                "jdbc_show_create_view",
                "jdbc_list_indexes",
                "jdbc_explain_sql");
        for (String name : expected) {
            assertTrue("缺少工具: " + name, names.contains(name));
        }
        assertEquals(expected.size(), names.size());
    }

    /**
     * 未绑定客户端时提示资源可读、工具明确返回不可用。
     */
    @Test
    public void unboundClientIsUnavailable() {
        ShellJdbcLLMTools tools = new ShellJdbcLLMTools();
        String message = tools.systemMessage(LLMExecutionMode.SUGGEST);
        assertTrue("系统提示应包含实际数据库类型检测说明", message.contains("jdbc_get_database_info"));
        assertTrue("系统提示应包含数据库类型关键词", message.contains("数据库类型"));
        String unavailable = "Database client is unavailable.";
        assertEquals(unavailable, tools.getDatabaseInfo());
        assertEquals(unavailable, tools.executeSql(null, "SELECT 1"));
    }

    /**
     * 系统提示携带连接名与驱动线，且未连接时不主动建连。
     */
    @Test
    public void systemMessageIncludesConnectionContext() {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.JDBC);
        connect.setName("llm-jdbc-test");
        ShellJdbcHelper.setUrl(connect, "jdbc:mysql://127.0.0.1:1/demo");
        ShellDBProviderConfig.select(connect, "mysql-6-or-later", "26.10.0", "remote");
        ShellJdbcClient client = new ShellJdbcClient(connect);
        ShellJdbcLLMTools tools = new ShellJdbcLLMTools();
        tools.setClient(client);
        String message = tools.systemMessage(LLMExecutionMode.SUGGEST);
        assertTrue("系统提示应包含连接名", message.contains("connectionName=llm-jdbc-test"));
        assertTrue("系统提示应提示先检测实际数据库类型", message.contains("jdbc_get_database_info"));
    }
}
