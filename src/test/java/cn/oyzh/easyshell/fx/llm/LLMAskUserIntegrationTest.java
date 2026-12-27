package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.internal.LLMAskUserTools;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.easyshell.llm.LLMMessageType;
import cn.oyzh.easyshell.llm.tool.LLMAskUserBridge;
import cn.oyzh.easyshell.llm.tool.LLMAskUserRequest;
import cn.oyzh.easyshell.llm.tool.LLMAskUserStep;
import cn.oyzh.easyshell.llm.tool.LLMToolAccessMode;
import cn.oyzh.easyshell.llm.tool.LLMToolRuntimePolicy;
import cn.oyzh.easyshell.llm.tool.LLMToolScope;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 询问用户功能的集成测试：工具调用、策略暴露与消息持久化降级。
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class LLMAskUserIntegrationTest {

    private LLMAskUserBridge bridge;

    @Before
    public void setUp() {
        this.bridge = LLMAskUserBridge.get();
        this.bridge.cancelAll();
        this.bridge.setDispatcher(Runnable::run);
    }

    @After
    public void tearDown() {
        this.bridge.cancelAll();
        this.bridge.setPresenter(null);
        this.bridge.setDispatcher(null);
    }

    @Test
    public void askUserToolReturnsPickedOption() {
        this.bridge.setPresenter(request -> this.bridge.answer(request, "PostgreSQL"));
        LLMAskUserTools tools = new LLMAskUserTools();
        String result = tools.askUser("选数据库", List.of("MySQL", "PostgreSQL"), true);
        assertEquals("User selected: PostgreSQL", result);
        assertEquals(LLMToolScope.INTERACTION, tools.scope());
    }

    @Test
    public void askUserStepsToolReturnsAllAnswers() {
        this.bridge.setPresenter(request -> {
            for (int i = 0; i < request.stepCount(); i++) {
                this.bridge.answerStep(request, i, "选项" + (i + 1), null);
            }
            this.bridge.complete(request);
        });
        LLMAskUserTools tools = new LLMAskUserTools();
        String result = tools.askUserSteps(List.of(
                LLMAskUserStep.of("环境", List.of("选项1", "选项2"), true),
                LLMAskUserStep.of("数据库", List.of("选项1"), false),
                LLMAskUserStep.of("部署方式", List.of("选项1"), true)));
        assertTrue(result.contains("User answered 3 questions:"));
        assertTrue(result.contains("A: 选项1"));
        assertTrue(result.contains("A: 选项2"));
        assertTrue(result.contains("A: 选项3"));
    }

    @Test
    public void askUserStepsExposesStructuredSchema() {
        boolean found = false;
        for (dev.langchain4j.agent.tool.ToolSpecification spec :
                dev.langchain4j.agent.tool.ToolSpecifications.toolSpecificationsFrom(
                        new LLMAskUserTools())) {
            if ("ask_user_steps".equals(spec.name())) {
                found = true;
                String schema = spec.parameters().toString();
                assertTrue(schema.contains("steps"));
                assertTrue(schema.contains("allowCustomInput"));
                assertTrue(schema.contains("question"));
            }
        }
        assertTrue(found);
    }

    @Test
    public void interactionScopeExposedInAllAccessModes() {
        Map<String, LLMToolScope> scopes = Map.of("ask_user", LLMToolScope.INTERACTION);
        for (LLMToolAccessMode mode : LLMToolAccessMode.values()) {
            LLMToolRuntimePolicy policy = new LLMToolRuntimePolicy(
                    LLMExecutionMode.APPROVE, mode, null, "", scopes);
            assertTrue("INTERACTION should be exposed in " + mode,
                    policy.exposes(LLMToolScope.INTERACTION));
            assertTrue("ask_user should be allowed in " + mode,
                    policy.check("ask_user", LLMToolScope.INTERACTION).allowed());
        }
    }

    @Test
    public void interactionScopeBlockedOnlyInSuggestMode() {
        LLMToolRuntimePolicy policy = new LLMToolRuntimePolicy(
                LLMExecutionMode.SUGGEST, LLMToolAccessMode.SESSION_WITH_LOCAL,
                null, "", Map.of());
        assertTrue(!policy.exposes(LLMToolScope.INTERACTION));
        assertTrue(!policy.check("ask_user", LLMToolScope.INTERACTION).allowed());
    }

    @Test
    public void askUserMessageConvertsToPersistedText() {
        LLMAskUserRequest request = new LLMAskUserRequest(
                "选数据库", List.of("MySQL", "PostgreSQL"), true);
        request.answer("MySQL");
        LLMMessage message = LLMMessage.askUser(request);
        assertEquals(LLMMessageType.ASK_USER, message.getType());
        assertTrue(message.isAskUser());

        LLMMessage persisted = message.toPersistedAskUserMessage();
        assertNotNull(persisted);
        assertEquals(LLMMessageType.USER, persisted.getType());
        assertEquals("问题：选数据库\n回答：MySQL", persisted.getMessage());
    }

    @Test
    public void unansweredAskUserMessageNotPersisted() {
        LLMAskUserRequest request = new LLMAskUserRequest("问题", List.of("A"), true);
        request.cancel();
        LLMMessage message = LLMMessage.askUser(request);
        // 已取消（未回答）的询问不应写入历史
        assertEquals(null, message.toPersistedAskUserMessage());
    }
}
