package cn.oyzh.easyshell.dragonfly;

import redis.clients.jedis.Connection;

/**
 * dragonfly连接。
 * <p>
 * Jedis 8 的 {@link Connection} 不再暴露当前库索引，因此这里显式记录连接所在的库，用于按库复用连接。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyConn {

    /**
     * 连接
     */
    private Connection connection;

    /**
     * 连接所在的库
     * 会话里执行SELECT后会跨线程回写，这里声明为volatile保证可见性
     */
    private volatile int db;

    /**
     * 是否使用中
     * 由连接池管理器跨线程读写，这里声明为volatile保证可见性
     */
    private volatile boolean using;

    /**
     * 构造方法
     *
     * @param connection 连接
     * @param db         连接所在的库
     */
    public ShellDragonflyConn(Connection connection, int db) {
        this.connection = connection;
        this.db = db;
    }

    /**
     * 获取数据库索引
     *
     * @return 数据库索引
     */
    public int getDB() {
        return this.db;
    }

    /**
     * 设置数据库索引
     *
     * @param db 数据库索引
     */
    public void setDB(int db) {
        this.db = db;
    }

    /**
     * 获取连接
     *
     * @return 连接
     */
    public Connection getConnection() {
        return connection;
    }

    /**
     * 设置连接
     *
     * @param connection 连接
     */
    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    /**
     * 是否使用中
     *
     * @return 结果
     */
    public boolean isUsing() {
        return using;
    }

    /**
     * 设置是否使用中
     *
     * @param using 是否使用中
     */
    public void setUsing(boolean using) {
        this.using = using;
    }
}
