package cn.oyzh.easyshell.llm.session;

import cn.oyzh.easyshell.llm.tool.LLMTools;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * LLM会话绑定的Tab
 *
 * @author oyzh
 * @since 2026-10-30
 */
public class LLMSessionTab {

    /**
     * Tab id
     */
    private String id;

    /**
     * Tab名称
     */
    private String name;

    /**
     * 关联的连接id
     */
    private String connectId;

    private String type;

    private String host;

    private Integer port;

    private String user;

    /**
     * 会话函数
     */
    private Supplier<? extends LLMTools> toolsFunc;

    /**
     * 构造LLMSessionTab实例
     */
    public LLMSessionTab() {
    }

    /**
     * 构造LLMSessionTab实例
     *
     * @param id 标识
     * @param name 名称
     */
    public LLMSessionTab(String id, String name) {
        this.id = id;
        this.name = name;
    }

    /**
     * 获取Tab id
     *
     * @return Tab id
     */
    public String getId() {
        return id;
    }

    /**
     * 设置Tab id
     *
     * @param id Tab id
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取Tab名称
     *
     * @return Tab名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置Tab名称
     *
     * @param name Tab名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取关联的连接id
     *
     * @return 连接id
     */
    public String getConnectId() {
        return connectId;
    }

    /**
     * 设置关联的连接id
     *
     * @param connectId 连接id
     */
    public void setConnectId(String connectId) {
        this.connectId = connectId;
    }

    /**
     * 获取类型
     *
     * @return 获取到的类型
     */
    public String getType() {
        return type;
    }

    /**
     * 设置类型
     *
     * @param type 类型
     */
    public void setType(String type) {
        this.type = type;
    }

    /**
     * 获取主机
     *
     * @return 获取到的主机
     */
    public String getHost() {
        return host;
    }

    /**
     * 设置主机
     *
     * @param host 主机
     */
    public void setHost(String host) {
        this.host = host;
    }

    /**
     * 获取端口
     *
     * @return 获取到的端口
     */
    public Integer getPort() {
        return port;
    }

    /**
     * 设置端口
     *
     * @param port 端口
     */
    public void setPort(Integer port) {
        this.port = port;
    }

    /**
     * 获取用户
     *
     * @return 获取到的用户
     */
    public String getUser() {
        return user;
    }

    /**
     * 设置用户
     *
     * @param user 用户
     */
    public void setUser(String user) {
        this.user = user;
    }

    /**
     * 获取ToolsFunc
     *
     * @return 获取到的ToolsFunc
     */
    public Supplier<? extends LLMTools> getToolsFunc() {
        return toolsFunc;
    }

    /**
     * 设置ToolsFunc
     *
     * @param toolsFunc toolsFunc
     */
    public void setToolsFunc(Supplier<? extends LLMTools> toolsFunc) {
        this.toolsFunc = toolsFunc;
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof LLMSessionTab that)) {
            return false;
        }
        return Objects.equals(this.id, that.id) && Objects.equals(this.name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id, this.name);
    }

    @Override
    public String toString() {
        return this.name == null ? "" : this.name;
    }
}
