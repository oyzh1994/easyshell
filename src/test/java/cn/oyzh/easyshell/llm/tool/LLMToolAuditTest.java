package cn.oyzh.easyshell.llm.tool;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.session.LLMSessionContext;
import cn.oyzh.easyshell.local.ShellLocalExecutionLLMTools;
import com.alibaba.fastjson2.JSONObject;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.invocation.InvocationContext;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolExecution;
import dev.langchain4j.service.tool.ToolExecutionResult;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * LLMToolAuditTest 测试类。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public class LLMToolAuditTest {

    /**
     * 执行aiServicesHookRecordsArguments结果处理
     *
     * @throws Exception 异常
     */
    @Test
    public void aiServicesHookRecordsArgumentsAndResult() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        RecordingTool tool = new RecordingTool();
        LLMToolAudit audit = new LLMToolAudit(file, List.of(tool), "session-1", "tab-1",
                "provider-1", "model-1", LLMExecutionMode.APPROVE);
        audit.registerSessionContext("ssh", "10.0.0.12", "root");
        audit.registerToolAccessMode(LLMToolAccessMode.COMPLETE);
        Assistant assistant = AiServices.builder(Assistant.class)
                .chatModel(new ForcedToolChatModel())
                .tools(tool)
                .afterToolExecution(audit::record)
                .build();

        assertEquals("done", assistant.chat("run"));

        JSONObject record = readSingleRecord(file);
        assertEquals("record", record.getString("toolName"));
        assertEquals(RecordingTool.class.getName(), record.getString("toolClass"));
        assertEquals("SESSION", record.getString("toolScope"));
        assertEquals("session-1", record.getString("sessionId"));
        assertEquals("tab-1", record.getString("sessionTabId"));
        assertEquals("ssh", record.getString("sessionTabType"));
        assertEquals("10.0.0.12", record.getString("connectionHost"));
        assertEquals("root", record.getString("connectionUser"));
        assertEquals("provider-1", record.getString("provider"));
        assertEquals("model-1", record.getString("model"));
        assertEquals("APPROVE", record.getString("executionMode"));
        assertEquals("COMPLETE", record.getString("toolAccessMode"));
        assertFalse(record.getBooleanValue("blockedByScope"));
        assertEquals("recorded: hello", record.getString("result"));
        assertFalse(record.getBooleanValue("failed"));
        assertTrue(record.getBooleanValue("argumentsRedacted"));
        assertFalse(record.getString("arguments").contains("secret-value"));
        assertTrue(record.getString("arguments").contains("***"));
    }

    /**
     * 执行redactsNestedSensitiveArguments处理
     *
     * @throws Exception 异常
     */
    @Test
    public void redactsNestedSensitiveArguments() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        LLMToolAudit audit = new LLMToolAudit(file, List.of(new RecordingTool()), null, null,
                null, null, null);
        String arguments = """
                {"name":"demo","password":"p1","nested":{"apiKey":"ak-1","private_key":"pk-1"},
                 "items":[{"token":"token-1"}],"authHeader":"Bearer abc","redisKey":"keep"}
                """;

        audit.record(execution("record", arguments, success("ok")));

        JSONObject record = readSingleRecord(file);
        JSONObject redacted = JSONUtil.parseObject(record.getString("arguments"));
        assertEquals("***", redacted.getString("password"));
        assertEquals("***", redacted.getJSONObject("nested").getString("apiKey"));
        assertEquals("***", redacted.getJSONObject("nested").getString("private_key"));
        assertEquals("***", redacted.getJSONArray("items").getJSONObject(0).getString("token"));
        assertEquals("***", redacted.getString("authHeader"));
        assertEquals("keep", redacted.getString("redisKey"));
        assertTrue(record.getBooleanValue("argumentsRedacted"));
    }

    /**
     * 执行recordsFailedExecution处理
     *
     * @throws Exception 异常
     */
    @Test
    public void recordsFailedExecution() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        LLMToolAudit audit = new LLMToolAudit(file, List.of(new RecordingTool()), null, null,
                null, null, null);

        ToolExecutionResult result = ToolExecutionResult.builder()
                .isError(true)
                .resultText("permission denied")
                .build();
        audit.record(execution("record", "{\"value\":\"x\"}", result));

        JSONObject record = readSingleRecord(file);
        assertTrue(record.getBooleanValue("failed"));
        assertEquals("permission denied", record.getString("result"));
    }

    /**
     * 执行marksRuntimePolicyDenialAsBlocked处理
     *
     * @throws Exception 异常
     */
    @Test
    public void marksRuntimePolicyDenialAsBlocked() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        try (ShellLocalExecutionLLMTools tools = new ShellLocalExecutionLLMTools()) {
            LLMToolAudit audit = new LLMToolAudit(file, List.of(tools),
                    null, null, null, null, LLMExecutionMode.APPROVE);
            ToolExecutionResult result = ToolExecutionResult.builder()
                    .isError(true)
                    .resultText(LLMToolRuntimePolicy.BLOCKED_PREFIX
                            + "local execution is outside the current SSH target")
                    .build();

            audit.record(execution("local_execute_command_direct",
                    "{\"command\":\"id\"}", result));
        }

        JSONObject record = readSingleRecord(file);
        assertTrue(record.getBooleanValue("blockedByScope"));
        assertTrue(record.getBooleanValue("failed"));
        assertEquals("local execution is outside the current SSH target",
                record.getString("blockReason"));
    }

    /**
     * 执行recordsHiddenTool尝试FromHallucinatedToolStrategy处理
     *
     * @throws Exception 异常
     */
    @Test
    public void recordsHiddenToolAttemptFromHallucinatedToolStrategy() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        try (ShellLocalExecutionLLMTools tools = new ShellLocalExecutionLLMTools()) {
            LLMToolAudit audit = new LLMToolAudit(file, List.of(tools),
                    "session-1", "tab-1", "provider-1", "model-1",
                    LLMExecutionMode.APPROVE);
            audit.registerToolAccessMode(LLMToolAccessMode.SESSION_WITH_LOCAL);
            audit.registerSessionContext("SSH", "10.0.0.12", "root");
            LLMToolRuntimePolicy policy = new LLMToolRuntimePolicy(
                    LLMExecutionMode.APPROVE,
                    LLMToolAccessMode.SESSION_WITH_LOCAL,
                    new LLMSessionContext("tab-1", "server-a", "SSH",
                            "10.0.0.12", 22, "root"),
                    "安装 Docker",
                    LLMToolRegistry.scopes(List.of(tools)));
            ToolExecutionRequest request = ToolExecutionRequest.builder()
                    .id("hidden-local-1")
                    .name("local_execute_command_direct")
                    .arguments("{\"command\":\"id\"}")
                    .build();

            ToolExecutionResultMessage result = LLMToolRegistry.protectHallucinatedStrategy(
                            LLMToolNameStrategy.create(List.of()), policy, audit)
                    .apply(request);

            assertTrue(result.isError());
            assertTrue(result.text().startsWith(LLMToolRuntimePolicy.BLOCKED_PREFIX));
        }

        JSONObject record = readSingleRecord(file);
        assertTrue(record.getBooleanValue("blockedByScope"));
        assertEquals("local_execute_command_direct", record.getString("toolName"));
        assertTrue(record.getString("blockReason").contains("current bound target"));
    }

    /**
     * 执行recordsLocalExecution作用域处理
     *
     * @throws Exception 异常
     */
    @Test
    public void recordsLocalExecutionScope() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        try (ShellLocalExecutionLLMTools tools = new ShellLocalExecutionLLMTools()) {
            LLMToolAudit audit = new LLMToolAudit(file, List.of(tools), null, null,
                    null, null, null);
            audit.record(execution("local_execute_command_direct",
                    "{\"command\":\"pwd\"}", success("ok")));
        }

        JSONObject record = readSingleRecord(file);
        assertEquals("LOCAL_EXECUTION", record.getString("toolScope"));
    }

    /**
     * 执行records作用域BlockedInvocationWithoutExecutingTool处理
     *
     * @throws Exception 异常
     */
    @Test
    public void recordsScopeBlockedInvocationWithoutExecutingTool() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        try (ShellLocalExecutionLLMTools tools = new ShellLocalExecutionLLMTools()) {
            LLMToolAudit audit = new LLMToolAudit(file, List.of(tools),
                    "session-1", "tab-1", "provider-1", "model-1", LLMExecutionMode.APPROVE);
            audit.registerSessionContext("ssh", "10.0.0.12", "root");
            audit.registerToolAccessMode(LLMToolAccessMode.SESSION_ONLY);

            audit.recordBlocked("local_execute_command_direct",
                    "SESSION_ONLY excludes local execution.");
        }

        JSONObject record = readSingleRecord(file);
        assertTrue(record.getBooleanValue("blockedByScope"));
        assertEquals("LOCAL_EXECUTION", record.getString("toolScope"));
        assertEquals("SESSION_ONLY", record.getString("toolAccessMode"));
        assertTrue(record.getString("blockReason").contains("excludes local execution"));
    }

    /**
     * 执行redactsSensitive文本WhenArgumentsAreNotJSON处理
     *
     * @throws Exception 异常
     */
    @Test
    public void redactsSensitiveTextWhenArgumentsAreNotJson() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        LLMToolAudit audit = new LLMToolAudit(file, List.of(new RecordingTool()), null, null,
                null, null, null);

        audit.record(execution("record", "password=secret-value token: token-value normal=1", success("ok")));

        JSONObject record = readSingleRecord(file);
        String arguments = record.getString("arguments");
        assertFalse(arguments.contains("secret-value"));
        assertFalse(arguments.contains("token-value"));
        assertTrue(arguments.contains("password=***"));
        assertTrue(arguments.contains("normal=1"));
        assertTrue(record.getBooleanValue("argumentsRedacted"));
    }

    /**
     * 执行truncatesLongArgumentsResults处理
     *
     * @throws Exception 异常
     */
    @Test
    public void truncatesLongArgumentsAndResults() throws Exception {
        Path file = Files.createTempFile("llm-tool-audit-", ".jsonl");
        LLMToolAudit audit = new LLMToolAudit(file, List.of(new RecordingTool()), null, null,
                null, null, null);
        String longValue = "x".repeat(LLMToolAudit.MAX_TEXT_LENGTH + 100);
        String arguments = JSONUtil.toJson(java.util.Map.of("value", longValue));

        audit.record(execution("record", arguments, success(longValue)));

        JSONObject record = readSingleRecord(file);
        assertTrue(record.getBooleanValue("argumentsTruncated"));
        assertTrue(record.getBooleanValue("resultTruncated"));
        assertEquals(arguments.length(), record.getIntValue("argumentsLength"));
        assertEquals(longValue.length(), record.getIntValue("resultLength"));
        assertTrue(record.getString("arguments").endsWith("[truncated]"));
        assertTrue(record.getString("result").endsWith("[truncated]"));
    }

    /**
     * 读取Single记录
     *
     * @param file 文件
     * @return 处理结果
     * @throws Exception 异常
     */
    private static JSONObject readSingleRecord(Path file) throws Exception {
        List<String> lines = Files.readAllLines(file);
        assertEquals(1, lines.size());
        return JSONUtil.parseObject(lines.getFirst());
    }

    /**
     * 获取execution
     *
     * @param name 名称
     * @param arguments 参数
     * @param result 结果
     * @return 处理结果
     */
    private static ToolExecution execution(String name, String arguments, ToolExecutionResult result) {
        ToolExecutionRequest request = ToolExecutionRequest.builder()
                .id("call-1")
                .name(name)
                .arguments(arguments)
                .build();
        InvocationContext context = InvocationContext.builder()
                .interfaceName("TestAssistant")
                .methodName("chat")
                .chatMemoryId("context-session")
                .build();
        return ToolExecution.builder()
                .request(request)
                .result(result)
                .invocationContext(context)
                .build();
    }

    /**
     * 获取success
     *
     * @param text 文本
     * @return 处理结果
     */
    private static ToolExecutionResult success(String text) {
        return ToolExecutionResult.builder()
                .resultText(text)
                .build();
    }

    private interface Assistant {

        /**
         * 获取chat
         *
         * @param message 消息
         * @return 结果字符串
         */
        String chat(String message);
    }

    public static class RecordingTool {

        /**
         * 获取记录
         *
         * @param value 值
         * @param password 密码
         * @return 结果字符串
         */
        @Tool(name = "record", value = "Record the supplied value")
        public String record(@P(name = "value", value = "Value to record") String value,
                             @P(name = "password", value = "Optional password") String password) {
            return "recorded: " + value;
        }
    }

    private static class ForcedToolChatModel implements ChatModel {

        @Override
        public ChatResponse doChat(ChatRequest request) {
            if (request.messages().stream().anyMatch(ToolExecutionResultMessage.class::isInstance)) {
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from("done"))
                        .build();
            }
            ToolExecutionRequest toolRequest = ToolExecutionRequest.builder()
                    .id("call-1")
                    .name("record")
                    .arguments("{\"value\":\"hello\",\"password\":\"secret-value\"}")
                    .build();
            return ChatResponse.builder()
                    .aiMessage(AiMessage.from(toolRequest))
                    .build();
        }
    }
}
