package cn.oyzh.easyshell.derby;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Map;
import java.util.Properties;

/**
 * Derby 连接管理器。
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class ShellDerbyConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellDerbyConnConfig derbyConfig = this.derbyConfig();

        Properties props = new Properties();
        props.putAll(ShellDerbyHelper.parseEnvironment(derbyConfig.getEnv()));
        props.remove("url_mode");
        props.remove("urlMode");
        props.remove("schema");
        props.remove("create_if_missing");
        props.remove("createIfMissing");
        props.remove("read_only");
        props.remove("readOnly");
        if (user != null) {
            props.setProperty("user", user);
        }
        if (password != null) {
            props.setProperty("password", password);
        }
        for (Map.Entry<Object, Object> entry : props.entrySet()) {
            JulLog.info("derby connect prop: {}={}", entry.getKey(), entry.getValue());
        }
        return this.openConnection(this.getConnectionString(), props);
    }

    /**
     * 获取 Derby 连接配置。
     *
     * @return Derby 连接配置
     */
    public ShellDerbyConnConfig derbyConfig() {
        if (!(this.config instanceof ShellDerbyConnConfig derbyConfig)) {
            throw new IllegalStateException("Derby connection config is not initialized");
        }
        return derbyConfig;
    }

    /**
     * 准备嵌入式模式下的数据库目录。
     *
     * <p>Derby 的 {@code create=true} 要求目标目录尚不存在：目录已存在时，
     * 只有本身是 Derby 数据库目录（包含 service.properties）才可直接打开；
     * 若用户勾选不存在时创建且目录为空目录，则移除空目录交给 Derby 重建；
     * 其它情况明确报错，避免直接暴露 Derby 的 XBM0J 底层异常。</p>
     *
     * @param directory 数据库目录
     * @param config    配置
     * @return 目录是否已经是 Derby 数据库
     */
    private boolean prepareDirectory(Path directory, ShellDerbyConnConfig config) {
        if (Files.exists(directory)) {
            if (!Files.isDirectory(directory)) {
                throw new IllegalArgumentException("Derby database path is not a directory: " + directory);
            }
            if (ShellDerbyHelper.isDatabaseDirectory(directory)) {
                return true;
            }
            if (config.isCreateIfMissing() && !config.isReadOnly()
                    && directory.getParent() != null
                    && ShellDerbyHelper.isEmptyDirectory(directory)) {
                try {
                    Files.delete(directory);
                    return false;
                } catch (IOException ex) {
                    throw new IllegalArgumentException("Derby database directory exists and cannot be removed for creation: "
                            + directory + " (" + ex.getMessage() + ")", ex);
                }
            }
            throw new IllegalArgumentException("Derby database directory exists but is not a Derby database: "
                    + directory + " (missing " + ShellDerbyHelper.SERVICE_PROPERTIES
                    + "; choose a non-existent path to create a new database)");
        }
        if (config.isReadOnly() || !config.isCreateIfMissing()) {
            throw new IllegalArgumentException("Derby database directory does not exist: " + directory
                    + " (enable createIfMissing or check the path)");
        }
        Path parent = directory.getParent();
        if (parent != null && Files.exists(parent) && !Files.isWritable(parent)) {
            throw new IllegalArgumentException("Derby database directory is not writable: " + parent);
        }
        return false;
    }

    @Override
    public String getConnectionString() {
        ShellDerbyConnConfig config = this.derbyConfig();
        if (config.isMemMode()) {
            return this.memConnectionString(config);
        }
        if (config.isTcpMode()) {
            return this.tcpConnectionString(config);
        }
        return this.fileConnectionString(config);
    }

    /**
     * 构造嵌入式模式连接串（数据库为本地目录）。
     *
     * @param config 配置
     * @return 连接串
     */
    private String fileConnectionString(ShellDerbyConnConfig config) {
        Path directory = config.resolveFilePath();
        boolean existingDatabase = this.prepareDirectory(directory, config);
        StringBuilder builder = new StringBuilder("jdbc:derby:").append(directory);
        if (!existingDatabase && config.isCreateIfMissing()) {
            builder.append(";create=true");
        }
        return builder.toString();
    }

    /**
     * 构造内存模式连接串（jdbc:derby:memory:name）。
     *
     * @param config 配置
     * @return 连接串
     */
    private String memConnectionString(ShellDerbyConnConfig config) {
        if (StringUtil.isBlank(config.getHost())) {
            throw new IllegalArgumentException("Memory database name is empty");
        }
        StringBuilder builder = new StringBuilder("jdbc:derby:memory:").append(config.getHost().trim());
        if (config.isCreateIfMissing()) {
            builder.append(";create=true");
        }
        return builder.toString();
    }

    /**
     * 构造网络模式连接串（jdbc:derby://host:port/database）。
     *
     * @param config 配置
     * @return 连接串
     */
    private String tcpConnectionString(ShellDerbyConnConfig config) {
        if (StringUtil.isBlank(config.getHost())) {
            throw new IllegalArgumentException("Derby server host is empty");
        }
        if (StringUtil.isBlank(config.getDatabase())) {
            throw new IllegalArgumentException("Derby database name is empty");
        }
        StringBuilder builder = new StringBuilder("jdbc:derby://")
                .append(config.getHost().trim());
        if (config.getPort() != null && config.getPort() > 0) {
            builder.append(':').append(config.getPort());
        }
        builder.append('/').append(config.getDatabase().trim());
        if (config.isUseSSL()) {
            builder.append(";ssl=basic");
        }
        if (config.isCreateIfMissing()) {
            builder.append(";create=true");
        }
        return builder.toString();
    }
}
