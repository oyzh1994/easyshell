package cn.oyzh.easyshell.resp;

import redis.clients.jedis.BuilderFactory;
import redis.clients.jedis.CommandArguments;
import redis.clients.jedis.CommandObject;
import redis.clients.jedis.Connection;
import redis.clients.jedis.Protocol;
import redis.clients.jedis.RedisClusterClient;
import redis.clients.jedis.commands.ProtocolCommand;
import redis.clients.jedis.util.SafeEncoder;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Resp 命令会话。非集群模式下复用同一个连接，保证 MULTI、WATCH、SELECT 等连接状态命令的语义。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public final class ShellJedisCommandSession implements ShellRespCommandSession {

    /**
     * 客户端
     */
    private final ShellJedisRespClient client;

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
     * 构造ShellJedisCommandSession实例
     *
     * @param client     客户端
     * @param connection 连接
     * @param initialDb  会话开始时的库索引
     * @param cluster    集群客户端
     */
    ShellJedisCommandSession(ShellJedisRespClient client, Connection connection, int initialDb, RedisClusterClient cluster) {
        this.client = client;
        this.connection = connection;
        this.cluster = cluster;
        this.initialDb = initialDb;
        this.currentDb = initialDb;
    }

    /**
     * 执行命令
     *
     * @param args         完整命令参数
     * @param keyPositions 键参数下标
     * @return 处理结果
     */
    @Override
    public Object execute(List<String> args, List<Integer> keyPositions) {
        this.checkOpen();
        if (args == null || args.isEmpty() || args.getFirst().isBlank()) {
            throw new IllegalArgumentException("No command entered");
        }
        String commandName = args.getFirst();
        ProtocolCommand commandType = () -> SafeEncoder.encode(commandName);
        CommandArguments arguments = new CommandArguments(commandType);
        for (int index = 1; index < args.size(); index++) {
            if (keyPositions != null && keyPositions.contains(index)) {
                arguments.key(args.get(index));
            } else {
                arguments.add(args.get(index));
            }
        }
        CommandObject<Object> command = new CommandObject<>(arguments, BuilderFactory.RAW_OBJECT);
        boolean startsTransaction = "multi".equalsIgnoreCase(commandName);
        boolean endsTransaction = "exec".equalsIgnoreCase(commandName) || "discard".equalsIgnoreCase(commandName);
        boolean startsWatch = "watch".equalsIgnoreCase(commandName);
        boolean endsWatch = "unwatch".equalsIgnoreCase(commandName) || endsTransaction;
        try {
            Object response = this.cluster == null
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
            if (this.connection != null && "select".equalsIgnoreCase(commandName) && args.size() > 1) {
                this.currentDb = Integer.parseInt(args.get(1));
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
     * 获取命令涉及的键
     *
     * @param command 命令参数
     * @return 键列表
     */
    @Override
    public List<String> commandGetKeys(List<String> command) {
        ProtocolCommand commandType = () -> SafeEncoder.encode("COMMAND");
        CommandArguments arguments = new CommandArguments(commandType);
        arguments.add("GETKEYS");
        command.forEach(arguments::add);
        List<Object> response = this.executeRawCommand(new CommandObject<>(arguments, BuilderFactory.ENCODED_OBJECT_LIST));
        return response == null ? List.of() : response.stream().map(String::valueOf).toList();
    }

    /**
     * 执行内部固定命令对象
     *
     * @param command 命令对象
     * @param <T>     泛型
     * @return 响应
     */
    private <T> T executeRawCommand(CommandObject<T> command) {
        this.checkOpen();
        return this.cluster == null
                ? this.connection.executeCommand(command)
                : this.cluster.executeCommand(command);
    }

    /**
     * 判断是否为Transaction
     *
     * @return 是否满足条件
     */
    @Override
    public boolean isTransaction() {
        return this.transaction;
    }


    /**
     * 判断是否为集群
     *
     * @return 是否满足条件
     */
    @Override
    public boolean isCluster() {
        return this.cluster != null;
    }

    /**
     * 检查Open
     */
    private void checkOpen() {
        if (this.closed) {
            throw new IllegalStateException("Resp command session is closed");
        }
    }

    /**
     * 切换库
     *
     * @param dbIndex 库索引
     */
    private void selectDb(int dbIndex) {
        CommandArguments arguments = new CommandArguments(Protocol.Command.SELECT).add(dbIndex);
        this.executeRawCommand(new CommandObject<>(arguments, BuilderFactory.STRING));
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
        this.executeRawCommand(new CommandObject<>(new CommandArguments(command), BuilderFactory.RAW_OBJECT));
    }
}
