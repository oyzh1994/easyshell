package cn.oyzh.easyshell.dragonfly;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadLocalUtil;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.CollectionUtil;
import redis.clients.jedis.Connection;
import redis.clients.jedis.ConnectionPool;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * dragonfly连接池管理器。
 * <p>
 * 基于 Jedis 8 的 {@link ConnectionPool}/{@link Connection}（JedisPool/Jedis 已废弃），
 * 按「连接所在的库」复用连接，避免每次取连接都执行 SELECT。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyConnManager {

    /**
     * 连接名称
     */
    private String connectName;

    /**
     * 连接池
     */
    private ConnectionPool pool;

    /**
     * 最大池上限
     * 默认16
     */
    private byte maxPoolSize = 16;

    /**
     * 初始池大小
     * 默认3
     */
    private byte initPoolSize = 3;

    /**
     * 资源集合
     */
    private final List<ShellDragonflyConn> resources = new CopyOnWriteArrayList<>();

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    public String getConnectName() {
        return connectName;
    }

    /**
     * 设置连接名称
     *
     * @param connectName 连接名称
     */
    public void setConnectName(String connectName) {
        this.connectName = connectName;
    }

    /**
     * 获取连接池
     *
     * @return 连接池
     */
    public ConnectionPool getPool() {
        return pool;
    }

    /**
     * 设置连接池
     *
     * @param pool 连接池
     */
    public void setPool(ConnectionPool pool) {
        this.pool = pool;
    }

    /**
     * 获取最大池上限
     *
     * @return 最大池上限
     */
    public byte getMaxPoolSize() {
        return maxPoolSize;
    }

    /**
     * 设置最大池上限
     *
     * @param maxPoolSize 最大池上限
     */
    public void setMaxPoolSize(byte maxPoolSize) {
        this.maxPoolSize = maxPoolSize;
    }

    /**
     * 获取初始池大小
     *
     * @return 初始池大小
     */
    public byte getInitPoolSize() {
        return initPoolSize;
    }

    /**
     * 设置初始池大小
     *
     * @param initPoolSize 初始池大小
     */
    public void setInitPoolSize(byte initPoolSize) {
        this.initPoolSize = initPoolSize;
    }

    /**
     * 连接池是否可用
     *
     * @return 结果
     */
    public boolean isActive() {
        return this.pool != null && !this.pool.isClosed();
    }

    /**
     * 初始化资源
     */
    public void initResource() {
        if (this.pool == null) {
            return;
        }
        try {
            // 创建数个待备用的连接
            for (int i = 0; i < this.initPoolSize; i++) {
                Connection connection = this.pool.getResource();
                this.resources.add(new ShellDragonflyConn(connection, 0));
            }
        } catch (Throwable ex) {
            JulLog.warn("Unexpected error in ShellDragonflyConnManager.", ex);
            JulLog.warn("init dragonfly resources error", ex);
        }
    }

    /**
     * 获取连接
     *
     * @param dbIndex 数据库索引
     * @return 连接
     */
    public Connection getConnection(int dbIndex) {
        try {
            // 先从已有连接里面找同一库且空闲的
            // 「判断空闲 → 标记使用」必须在同一把锁内完成：否则两个线程可能同时挑中同一个连接，
            // 而 Jedis 的 Connection 不是线程安全的，共用会串包（不能只在锁内做过滤、锁外做标记）
            if (CollectionUtil.isNotEmpty(this.resources)) {
                synchronized (this.resources) {
                    for (ShellDragonflyConn resource : this.resources) {
                        if (!resource.isUsing() && resource.getDB() == dbIndex) {
                            resource.setUsing(true);
                            return resource.getConnection();
                        }
                    }
                }
            }
            // 没有可用连接则新建
            if (this.pool == null) {
                return null;
            }
            Connection connection = this.pool.getResource();
            try {
                // 切换到目标库
                if (dbIndex != 0) {
                    connection.select(dbIndex);
                }
            } catch (RuntimeException ex) {
                this.pool.returnBrokenResource(connection);
                throw ex;
            }
            ShellDragonflyConn conn = new ShellDragonflyConn(connection, dbIndex);
            conn.setUsing(true);
            synchronized (this.resources) {
                this.resources.add(conn);
            }
            return connection;
        } finally {
            ThreadLocalUtil.setVal("connectName", this.connectName);
        }
    }

    /**
     * 返还连接
     *
     * @param connection 连接
     */
    public void returnConnection(Connection connection) {
        if (connection == null) {
            return;
        }
        // 寻找连接，标记为未使用
        ShellDragonflyConn conn = this.findConnection(connection);
        if (conn != null) {
            conn.setUsing(false);
        }
        // 如果没有超过限制，则不回收
        if (this.resources.size() <= this.maxPoolSize) {
            return;
        }
        if (conn != null) {
            this.resources.remove(conn);
            // 异步回收
            ThreadUtil.start(() -> this.doReturnResource(connection));
        }
    }

    /**
     * 校正连接所在的库
     *
     * @param connection 连接
     * @param dbIndex    库索引
     */
    public void setConnectionDb(Connection connection, int dbIndex) {
        ShellDragonflyConn conn = this.findConnection(connection);
        if (conn != null) {
            conn.setDB(dbIndex);
        }
    }

    /**
     * 查找连接
     *
     * @param connection 连接
     * @return 连接包装对象
     */
    private ShellDragonflyConn findConnection(Connection connection) {
        for (ShellDragonflyConn conn : this.resources) {
            if (conn.getConnection() == connection) {
                return conn;
            }
        }
        return null;
    }

    /**
     * 执行返回连接
     *
     * @param connection 连接
     */
    private void doReturnResource(Connection connection) {
        if (connection == null || this.pool == null) {
            return;
        }
        try {
            this.pool.returnResource(connection);
        } catch (Exception ex) {
            JulLog.warn("Unexpected error in ShellDragonflyConnManager.", ex);
            JulLog.warn("doReturnResource error", ex);
        }
    }

    /**
     * 销毁
     */
    public void destroy() {
        // 清理一般连接
        if (CollectionUtil.isNotEmpty(this.resources)) {
            for (ShellDragonflyConn value : new CopyOnWriteArrayList<>(this.resources)) {
                this.doReturnResource(value.getConnection());
            }
            this.resources.clear();
        }
        // 关闭连接池
        if (this.pool != null) {
            try {
                if (!this.pool.isClosed()) {
                    this.pool.close();
                }
            } catch (Exception ex) {
                JulLog.warn("close dragonfly pool error", ex);
            }
            this.pool = null;
        }
    }
}
