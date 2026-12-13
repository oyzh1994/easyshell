package cn.oyzh.easyshell.qa.term;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.fx.tty.TtyStreamConnector;

/**
 * 终端协议测试矩阵：协议适配器。
 *
 * <p>把 6 种交互式终端协议（ssh / telnet / rlogin / rsh / serial / mosh）的
 * 连接构造、客户端工厂、终端连接器构造以及协议能力收敛到一个接口，让上层场景
 * 可以用与协议无关的写法描述行为。新增协议只需实现本接口并注册到矩阵运行器，
 * 所有通用场景自动复用。</p>
 *
 * <p>能力开关用于区分「产品缺陷」与「协议能力限制」：不适用的场景显式记 SKIP，
 * 不做静默跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public interface TermDriver extends AutoCloseable {

    /**
     * 协议标识（矩阵列名）。
     *
     * @return 标识
     */
    String id();

    /**
     * ShellConnect 的 type 值。
     *
     * @return 类型字符串
     */
    String type();

    /**
     * 新建测试连接配置。
     *
     * @return 连接配置
     */
    ShellConnect newConnect();

    /**
     * 通过产品工厂新建客户端。
     *
     * @return 客户端
     */
    ShellBaseClient newClient();

    /**
     * 期望的客户端实现类。
     *
     * @return 客户端类
     */
    Class<? extends ShellBaseClient> clientClass();

    /**
     * 期望的终端连接器名称。
     *
     * @return 名称
     */
    String ttyName();

    /**
     * 新建终端连接器。
     *
     * @param client 客户端
     * @return 连接器
     * @throws Exception 构造异常
     */
    TtyStreamConnector newConnector(ShellBaseClient client) throws Exception;

    /**
     * 该连接的类型判定是否符合本协议。
     *
     * @param connect 连接配置
     * @return 符合返回 true
     */
    boolean matchesType(ShellConnect connect);

    /**
     * 交互式提示认证的行结束符。返回 null 表示该协议不通过提示词注入凭据。
     *
     * @return 行结束符或 null
     */
    default String authLineEnding() {
        return null;
    }

    /**
     * 是否支持 OSC 工作目录上报。
     */
    default boolean supportsOsc() {
        return false;
    }

    /**
     * 是否支持远端命令 PATH 注入。
     */
    default boolean supportsExec() {
        return false;
    }

    /**
     * 是否支持服务端信息（磁盘/Docker/进程）解析。
     */
    default boolean supportsServerParser() {
        return false;
    }

    /**
     * 是否支持 rsh 伪终端握手与尺寸调整。
     */
    default boolean supportsRshPty() {
        return false;
    }

    /**
     * 是否支持串口数据队列。
     */
    default boolean supportsSerialData() {
        return false;
    }

    /**
     * 是否支持 mosh 按键映射。
     */
    default boolean supportsMoshKeys() {
        return false;
    }

    /**
     * 关闭资源（协议适配器默认无资源）。
     */
    @Override
    default void close() {
        // 默认无资源
    }
}
