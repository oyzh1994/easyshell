package cn.oyzh.easyshell.http.script;

import cn.oyzh.easyshell.http.domain.ShellHttpEnvironment;
import cn.oyzh.easyshell.http.domain.ShellHttpRequest;
import cn.oyzh.easyshell.http.ShellHttpResponse;
import cn.oyzh.easyshell.http.ShellHttpWorkspace;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HTTP 请求脚本执行上下文。
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellHttpScriptContext {

    private final ShellHttpWorkspace workspace;

    private final ShellHttpRequest request;

    private final ShellHttpEnvironment environment;

    private final Map<String, String> variables = new HashMap<>();

    private final List<TestResult> testResults = new ArrayList<>();

    private ShellHttpResponse response;

    /**
     * 构造ShellHttpScriptContext实例
     *
     * @param workspace 参数
     * @param request 请求
     * @param environment 参数
     */
    public ShellHttpScriptContext(ShellHttpWorkspace workspace, ShellHttpRequest request,
                                  ShellHttpEnvironment environment) {
        this.workspace = workspace;
        this.request = request;
        this.environment = environment;
    }

    /**
     * 获取Workspace
     *
     * @return 获取到的Workspace
     */
    public ShellHttpWorkspace getWorkspace() {
        return workspace;
    }

    /**
     * 获取请求
     *
     * @return 获取到的请求
     */
    public ShellHttpRequest getRequest() {
        return request;
    }

    /**
     * 获取Environment
     *
     * @return 获取到的Environment
     */
    public ShellHttpEnvironment getEnvironment() {
        return environment;
    }

    /**
     * 获取Variables
     *
     * @return 获取到的Variables
     */
    public Map<String, String> getVariables() {
        return variables;
    }

    /**
     * 获取响应
     *
     * @return 获取到的响应
     */
    public ShellHttpResponse getResponse() {
        return response;
    }

    /**
     * 设置响应
     *
     * @param response 响应
     */
    public void setResponse(ShellHttpResponse response) {
        this.response = response;
    }

    /**
     * 获取TestResults
     *
     * @return 获取到的TestResults
     */
    public List<TestResult> getTestResults() {
        return testResults;
    }

    /**
     * 添加Test结果
     *
     * @param name 名称
     * @param passed 参数
     * @param message 消息
     */
    public void addTestResult(String name, boolean passed, String message) {
        this.testResults.add(new TestResult(name, passed, message));
    }

    /**
     * 测试结果
     *
     * @param name    名称
     * @param passed  是否通过
     * @param message 信息
     */
    public record TestResult(String name, boolean passed, String message) {
    }
}
