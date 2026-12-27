package cn.oyzh.easyshell.test.llm;

import cn.oyzh.easyshell.ssh.ShellSSHClient;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/**
 * SSHTools 测试类。
 *
 * @author oyzh
 * @since 2026-10-30
 */
public class SSHTools {

    private ShellSSHClient client;

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellSSHClient client) {
        this.client = client;
    }

    /**
     * 执行命令
     *
     * @param command 命令
     * @return 结果字符串
     */
    @Tool("执行ssh命令")
    public String execCommand(
            @P("命令") String command) {

        return this.client.exec(command);
    }
}
