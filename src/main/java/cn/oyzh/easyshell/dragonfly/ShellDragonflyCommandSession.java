package cn.oyzh.easyshell.dragonfly;

import redis.clients.jedis.BuilderFactory;
import redis.clients.jedis.CommandArguments;
import redis.clients.jedis.CommandObject;
import redis.clients.jedis.Connection;
import redis.clients.jedis.Protocol;
import redis.clients.jedis.RedisClusterClient;
import redis.clients.jedis.args.Rawable;
import redis.clients.jedis.commands.ProtocolCommand;
import redis.clients.jedis.util.SafeEncoder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Dragonfly 命令会话。非集群模式下复用同一个连接，保证 MULTI、WATCH、SELECT 等连接状态命令的语义。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellDragonflyCommandSession implements AutoCloseable {

    /**
     * 客户端
     */
    private final ShellDragonflyClient client;

    /**
     * 连接（集群模式下为空）
     */
    private final Connection connection;

    /**
     * 集群客户端（单机模式下为空）
     */
    private final RedisClusterClient cluster;

    /**
     * 会话开始时的库索引
     */
    private final int initialDb;

    /**
     * 是否已关闭
     */
    private boolean closed;

    /**
     * 是否在事务中
     */
    private boolean transaction;

    /**
     * 是否在监听中
     */
    private boolean watching;

    /**
     * 当前库索引
     */
    private int currentDb;

    /**
     * 构造ShellDragonflyCommandSession实例
     *
     * @param client     客户端
     * @param connection 连接
     * @param initialDb  会话开始时的库索引
     * @param cluster    集群客户端
     */
    ShellDragonflyCommandSession(ShellDragonflyClient client, Connection connection, int initialDb, RedisClusterClient cluster) {
        this.client = client;
        this.connection = connection;
        this.cluster = cluster;
        this.initialDb = initialDb;
        this.currentDb = initialDb;
    }

    /**
     * 执行
     *
     * @param <T>     泛型类型
     * @param command 命令
     * @return 处理结果
     */
    public <T> T execute(CommandObject<T> command) {
        this.checkOpen();
        List<Rawable> arguments = new ArrayList<>();
        command.getArguments().forEach(arguments::add);
        String commandName = arguments.isEmpty() ? "" : text(arguments.getFirst());
        boolean startsTransaction = "multi".equalsIgnoreCase(commandName);
        boolean endsTransaction = "exec".equalsIgnoreCase(commandName) || "discard".equalsIgnoreCase(commandName);
        boolean startsWatch = "watch".equalsIgnoreCase(commandName);
        boolean endsWatch = "unwatch".equalsIgnoreCase(commandName) || endsTransaction;
        try {
            T response = this.cluster == null
                    ? this.connection.executeCommand(command)
                    : this.cluster.executeCommand(command);
            if (startsTransaction) {
                this.transaction = true;
            } else if (endsTransaction) {
                this.transaction = false;
            }
            if (startsWatch) {
                this.watching = true;
            } else if (endsWatch) {
                this.watching = false;
            }
            if (this.connection != null && "select".equalsIgnoreCase(commandName) && arguments.size() > 1) {
                this.currentDb = Integer.parseInt(text(arguments.get(1)));
            }
            return response;
        } catch (RuntimeException ex) {
            if (startsTransaction) {
                this.transaction = false;
            }
            throw ex;
        }
    }

    /**
     * 判断是否为Transaction
     *
     * @return 是否满足条件
     */
    public boolean isTransaction() {
        return this.transaction;
    }

    /**
     * 获取命令GetKeys
     *
     * @param command 命令
     * @return 结果字符串
     */
    public List<String> commandGetKeys(List<String> command) {
        ProtocolCommand commandType = () -> SafeEncoder.encode("COMMAND");
        CommandArguments arguments = new CommandArguments(commandType);
        arguments.add("GETKEYS");
        command.forEach(arguments::add);
        List<Object> response = this.execute(new CommandObject<>(arguments, BuilderFactory.ENCODED_OBJECT_LIST));
        return response.stream().map(String::valueOf).toList();
    }

    /**
     * 判断是否为集群
     *
     * @return 是否满足条件
     */
    public boolean isCluster() {
        return this.cluster != null;
    }

    /**
     * 获取文本
     *
     * @param argument 参数
     * @return 结果字符串
     */
    private static String text(Rawable argument) {
        return new String(argument.getRaw(), StandardCharsets.UTF_8);
    }

    /**
     * 检查Open
     */
    private void checkOpen() {
        if (this.closed) {
            throw new IllegalStateException("Dragonfly command session is closed");
        }
    }

    /**
     * 切换库
     *
     * @param dbIndex 库索引
     */
    private void selectDb(int dbIndex) {
        CommandArguments arguments = new CommandArguments(Protocol.Command.SELECT).add(dbIndex);
        this.execute(new CommandObject<>(arguments, BuilderFactory.STRING));
    }

    @Override
    public void close() {
        if (this.closed) {
            return;
        }
        try {
            if (this.transaction) {
                this.control("DISCARD");
            }
            if (this.watching) {
                this.control("UNWATCH");
            }
            if (this.connection != null && this.currentDb != this.initialDb) {
                this.selectDb(this.initialDb);
                this.currentDb = this.initialDb;
            }
        } finally {
            this.closed = true;
            if (this.connection != null) {
                // 连接回到池里前先校正它记录的库索引
                this.client.syncConnectionDb(this.connection, this.initialDb);
                this.client.releaseCommandResource(this.connection);
            }
        }
    }

    /**
     * 执行控件处理
     *
     * @param commandName 命令名称
     */
    private void control(String commandName) {
        ProtocolCommand command = () -> SafeEncoder.encode(commandName);
        this.execute(new CommandObject<>(new CommandArguments(command), BuilderFactory.RAW_OBJECT));
    }
}
