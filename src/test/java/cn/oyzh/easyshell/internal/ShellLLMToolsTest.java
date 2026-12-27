package cn.oyzh.easyshell.internal;

import cn.oyzh.common.dto.Project;
import cn.oyzh.easyshell.ShellConst;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.tool.LLMToolScope;
import cn.oyzh.easyshell.local.ShellLocalExecutionLLMTools;
import cn.oyzh.easyshell.local.ShellLocalLLMTools;
import cn.oyzh.easyshell.ssh.ShellSSHLLMTools;
import dev.langchain4j.agent.tool.Tool;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * ShellLLMToolsTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-01
 */
public class ShellLLMToolsTest {

    /**
     * 执行returnsProjectJdkInformation处理
     */
    @Test
    public void returnsProjectAndJdkInformation() {
        ShellLLMTools tools = new ShellLLMTools();
        Project project = Project.load();

        String projectInfo = tools.getProjectInfo();
        String projectVersion = tools.getProjectVersion();
        String jdkVersion = tools.getJdkVersion();
        String projectPaths = tools.getProjectPaths();

        assertTrue(projectInfo.contains(project.getName()));
        assertTrue(projectInfo.contains(project.getVersion()));
        assertTrue(projectVersion.contains(project.getVersion()));
        assertTrue(jdkVersion.contains(Runtime.version().toString()));
        assertTrue(projectPaths.contains(ShellConst.getStorePath()));
        assertTrue(projectPaths.contains("llmToolAuditFile"));
    }

    /**
     * 执行returnsCapabilitiesSystem消息处理
     */
    @Test
    public void returnsCapabilitiesAndSystemMessage() {
        ShellLLMTools tools = new ShellLLMTools();

        String capabilities = tools.getApplicationCapabilities();
        String systemMessage = tools.systemMessage(LLMExecutionMode.APPROVE);

        assertTrue(capabilities.contains("terminalProtocols"));
        assertTrue(capabilities.contains("llmFeatures"));
        assertTrue(systemMessage.contains("EasyShell"));
        assertTrue(systemMessage.contains("start_x_server"));
        assertFalse(systemMessage.contains("local_execute_command_direct"));
    }

    /**
     * 执行parsesSafe类型OptionsWithoutPersisting连接处理
     *
     * @throws Exception 异常
     */
    @Test
    public void parsesSafeTypeOptionsWithoutPersistingConnection() throws Exception {
        ShellLLMTools tools = new ShellLLMTools();
        Method applyTypeOptions = ShellLLMTools.class.getDeclaredMethod(
                "applyTypeOptions", ShellConnect.class, String.class, String.class, String.class);
        applyTypeOptions.setAccessible(true);

        ShellConnect connection = new ShellConnect();
        applyTypeOptions.invoke(tools, connection, "zookeeper", "",
                "{\"sessionTimeoutMinutes\":45,\"zkCompatibility\":1,\"saslAuth\":true,"
                        + "\"backspaceType\":2,\"altSendsEscape\":true}");

        assertEquals(Integer.valueOf(45), connection.getSessionTimeOut());
        assertEquals(Integer.valueOf(1), connection.getCompatibility());
        assertEquals(Integer.valueOf(2), connection.getBackspaceType());
        assertTrue(connection.isSASLAuth());
        assertTrue(connection.isAltSendsEscape());
    }

    /**
     * 执行executesLocalCommandsDirectly处理
     */
    @Test
    public void executesLocalCommandsDirectly() {
        try (ShellLocalExecutionLLMTools tools = new ShellLocalExecutionLLMTools()) {
            String result = tools.executeCommand("echo hello");

            assertTrue(result.contains("exitCode: 0"));
            assertTrue(result.contains("hello"));
        }
    }

    /**
     * 执行builtInExecutionScopesAreSeparated处理
     */
    @Test
    public void builtInExecutionScopesAreSeparated() {
        try (ShellLLMTools internal = new ShellLLMTools();
             ShellLocalExecutionLLMTools local = new ShellLocalExecutionLLMTools()) {
            assertEquals(LLMToolScope.INTERNAL, internal.scope());
            assertEquals(LLMToolScope.LOCAL_EXECUTION, local.scope());
            assertEquals(LLMToolScope.SESSION, new ShellLocalLLMTools().scope());
            assertEquals(LLMToolScope.SESSION, new ShellSSHLLMTools().scope());
            Set<String> internalNames = toolNames(ShellLLMTools.class);
            Set<String> localNames = toolNames(ShellLocalExecutionLLMTools.class);
            assertFalse(internalNames.contains("local_execute_command_direct"));
            assertFalse(internalNames.contains("local_execute_command_in_directory_direct"));
            assertTrue(localNames.contains("local_execute_command_direct"));
            assertTrue(localNames.contains("local_execute_command_in_directory_direct"));
            assertTrue(localNames.contains("local_get_public_ip"));
            String localMessage = local.systemMessage(LLMExecutionMode.APPROVE);
            assertTrue(localMessage.contains("local_get_public_ip"));
            assertTrue(localMessage.contains("不得猜测"));
        }
    }

    /**
     * 执行returnsStored数据SettingsSummaries处理
     */
    @Test
    public void returnsStoredDataAndSettingsSummaries() {
        ShellLLMTools tools = new ShellLLMTools();

        String dataSummary = tools.getStoredDataSummary();
        String settingsSummary = tools.getApplicationSettingsSummary();

        assertTrue(dataSummary.contains("connections:"));
        assertTrue(dataSummary.contains("llmSessions:"));
        assertTrue(settingsSummary.contains("llmThinkingLevel:"));
        assertTrue(settingsSummary.contains("x11Port:"));
    }

    /**
     * 执行returnsProtocol连接Theme字体数据库Information处理
     */
    @Test
    public void returnsProtocolConnectionThemeFontAndDatabaseInformation() {
        ShellLLMTools tools = new ShellLLMTools();

        String protocols = tools.listSupportedProtocols();
        String connections = tools.listSavedConnections(null, 10);
        String openConnections = tools.listOpenConnections(null, 10);
        String groups = tools.listGroups(null, 10);
        String snippets = tools.listSnippets(null, 10);
        String keys = tools.listSavedKeys(null, 10);
        String queries = tools.listQueries(null, 10);
        String fileFavorites = tools.listFileFavorites(null, 10);
        String redisFavorites = tools.listRedisFavorites(null, 10);
        String zkFavorites = tools.listZkFavorites(null, 10);
        String llmProviders = tools.listLlmProviders(null, 10);
        String llmSessions = tools.listLlmSessions(null, 10);
        String themes = tools.listThemes(null, 10);
        String fonts = tools.listFonts(null, 10);
        String database = tools.getDatabaseSupportInfo();
        String dependencies = tools.getDependencyVersions();

        assertTrue(protocols.contains("MySQL"));
        assertTrue(protocols.contains("S3/MinIO"));
        assertTrue(connections.contains("count:"));
        assertTrue(openConnections.contains("count: 0"));
        assertTrue(groups.contains("count:"));
        assertTrue(snippets.contains("count:"));
        assertTrue(keys.contains("count:"));
        assertTrue(queries.contains("count:"));
        assertTrue(fileFavorites.contains("count:"));
        assertTrue(redisFavorites.contains("count:"));
        assertTrue(zkFavorites.contains("count:"));
        assertTrue(llmProviders.contains("count:"));
        assertTrue(llmSessions.contains("count:"));
        assertTrue(themes.contains("count:"));
        assertTrue(fonts.contains("count:"));
        assertTrue(database.contains("mysql:"));
        assertTrue(dependencies.contains("javaFx:"));
        assertFalse(dependencies.contains("javaFx: -"));
        assertFalse(dependencies.contains("langChain4j: -"));
    }

    /**
     * 执行toolNamesAreUnique处理
     */
    @Test
    public void toolNamesAreUnique() {
        Set<String> names = new HashSet<>();
        int toolCount = 0;
        for (Method method : ShellLLMTools.class.getMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                toolCount++;
                assertTrue(names.add(tool.name()));
            }
        }
        assertEquals(toolCount, names.size());
        assertTrue(names.contains("get_project_version"));
        assertTrue(names.contains("get_jdk_version"));
        assertTrue(names.contains("get_stored_data_summary"));
        assertTrue(names.contains("get_snippet"));
        assertTrue(names.contains("get_query"));
        assertTrue(names.contains("list_file_favorites"));
        assertTrue(names.contains("list_redis_favorites"));
        assertTrue(names.contains("list_zk_favorites"));
        assertTrue(names.contains("list_llm_providers"));
        assertTrue(names.contains("list_llm_sessions"));
        assertFalse(names.contains("local_execute_command_direct"));
        assertFalse(names.contains("local_execute_command_in_directory_direct"));
        assertFalse(names.contains("delete_connection"));
        assertFalse(names.contains("delete_group"));
        assertFalse(names.contains("delete_snippet"));
        assertFalse(names.contains("delete_query"));
        assertFalse(names.contains("update_connection_credentials"));
    }

    /**
     * 执行internal会话LocalToolNamesAreUnique处理
     */
    @Test
    public void internalAndSessionLocalToolNamesAreUnique() {
        Set<String> names = new HashSet<>();
        for (Method method : ShellLLMTools.class.getMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue(names.add(tool.name()));
            }
        }
        for (Method method : ShellLocalLLMTools.class.getMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue(names.add(tool.name()));
            }
        }
        for (Method method : ShellLocalExecutionLLMTools.class.getMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                assertTrue(names.add(tool.name()));
            }
        }
    }

    /**
     * 获取toolNames
     *
     * @param type 类型
     * @return 结果字符串
     */
    private static Set<String> toolNames(Class<?> type) {
        Set<String> names = new HashSet<>();
        for (Method method : type.getMethods()) {
            Tool tool = method.getAnnotation(Tool.class);
            if (tool != null) {
                names.add(tool.name());
            }
        }
        return names;
    }
}
