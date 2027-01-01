package cn.oyzh.easyshell.resp;

import java.util.List;

/**
 * RESP 命令会话公共接口。
 * <p>
 * 屏蔽 Jedis 与 Valkey 驱动的底层连接/协议命令对象差异，供终端和 LLM 工具公共调用。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public interface ShellRespCommandSession extends AutoCloseable {

    /**
     * 执行命令
     *
     * @param args         完整命令参数
     * @param keyPositions 键参数下标
     * @return 原始响应
     */
    Object execute(List<String> args, List<Integer> keyPositions);

    /**
     * 获取命令涉及的键
     *
     * @param command 完整命令参数
     * @return 键列表
     */
    List<String> commandGetKeys(List<String> command);

    /**
     * 是否在事务中
     *
     * @return 结果
     */
    boolean isTransaction();

    /**
     * 是否为集群模式
     *
     * @return 结果
     */
    boolean isCluster();

    @Override
    void close();
}
