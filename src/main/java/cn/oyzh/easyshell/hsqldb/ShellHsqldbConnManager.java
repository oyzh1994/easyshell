package cn.oyzh.easyshell.hsqldb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.util.Properties;

/**
 * Hsqldb 连接管理器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellHsqldbConnConfig hsqldbConfig = this.hsqldbConfig();

        Properties props = new Properties();
        props.putAll(ShellHsqldbHelper.parseEnvironment(hsqldbConfig.getEnv()));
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
        return this.openConnection(this.getConnectionString(), props);
    }

    /**
     * 获取 Hsqldb 连接配置。
     *
     * @return Hsqldb 连接配置
     */
    public ShellHsqldbConnConfig hsqldbConfig() {
        if (!(this.config instanceof ShellHsqldbConnConfig hsqldbConfig)) {
            throw new IllegalStateException("Hsqldb connection config is not initialized");
        }
        return hsqldbConfig;
    }

    /**
     * 文件模式下校验文件状态。
     *
     * @param file   数据库文件基名
     * @param config 配置
     */
    private void prepareFile(Path file, ShellHsqldbConnConfig config) {
        Path script = ShellHsqldbHelper.actualFile(file);
        Path properties = Path.of(file + ".properties");
        boolean scriptExists = Files.isRegularFile(script);
        if (scriptExists || Files.isRegularFile(properties)) {
            if (!Files.isDirectory(file.getParent())) {
                throw new IllegalArgumentException("Database directory does not exist: " + file.getParent());
            }
            if (!scriptExists) {
                // 仅残留 .properties/.log 等文件而缺少脚本，Hsqldb 会按已有库打开并报 FileNotFoundException
                if (!config.isReadOnly() && config.isCreateIfMissing() && ShellHsqldbHelper.canReinitialize(file)) {
                    ShellHsqldbHelper.resetInvalidDatabase(file);
                } else {
                    throw new IllegalArgumentException("Database script file is missing: " + script
                            + " (remove the leftover Hsqldb files or enable createIfMissing to initialize a new database)");
                }
            } else if (ShellHsqldbHelper.isInvalidScript(script)) {
                // 空脚本或未初始化的残缺脚本会被 Hsqldb 当作已有库打开并回写残缺内容，必须在交给驱动前处理
                if (!config.isReadOnly() && config.isCreateIfMissing() && ShellHsqldbHelper.canReinitialize(file)) {
                    ShellHsqldbHelper.resetInvalidDatabase(file);
                } else {
                    throw new IllegalArgumentException("Database script is empty or not an initialized Hsqldb database: " + script
                            + " (remove the file or enable createIfMissing to initialize a new database)");
                }
            } else {
                if (config.isReadOnly() && !Files.isReadable(script)) {
                    throw new IllegalArgumentException("Database file is not readable: " + script);
                }
                return;
            }
        }
        if (config.isReadOnly() || !config.isCreateIfMissing()) {
            throw new IllegalArgumentException("Database file does not exist: " + script
                    + " (enable createIfMissing or check the path)");
        }
        Path parent = file.getParent();
        if (parent != null) {
            if (!Files.exists(parent)) {
                try {
                    Files.createDirectories(parent);
                } catch (Exception ex) {
                    throw new IllegalArgumentException("Database directory can not be created: " + parent, ex);
                }
            }
            if (!Files.isDirectory(parent) || !Files.isWritable(parent)) {
                throw new IllegalArgumentException("Database directory is not writable: " + parent);
            }
        }
    }

    @Override
    public String getConnectionString() {
        ShellHsqldbConnConfig config = this.hsqldbConfig();
        if (config.isMemMode()) {
            return this.memConnectionString(config);
        }
        if (config.isTcpMode()) {
            return this.tcpConnectionString(config);
        }
        return this.fileConnectionString(config);
    }

    /**
     * 构造文件模式连接串。
     *
     * @param config 配置
     * @return 连接串
     */
    private String fileConnectionString(ShellHsqldbConnConfig config) {
        Path file = config.resolveFilePath();
        this.prepareFile(file, config);
        StringBuilder builder = new StringBuilder("jdbc:hsqldb:file:").append(file);
        if (config.isReadOnly()) {
            builder.append(";readonly=true");
        }
        if (!config.isCreateIfMissing()) {
            // 文件必须存在，避免路径拼写错误时静默创建空库
            builder.append(";ifexists=true");
        }
        return builder.toString();
    }

    /**
     * 构造内存模式连接串。
     *
     * @param config 配置
     * @return 连接串
     */
    private String memConnectionString(ShellHsqldbConnConfig config) {
        if (StringUtil.isBlank(config.getHost())) {
            throw new IllegalArgumentException("Memory database name is empty");
        }
        return "jdbc:hsqldb:mem:" + config.getHost().trim();
    }

    /**
     * 构造远程模式连接串。
     *
     * @param config 配置
     * @return 连接串
     */
    private String tcpConnectionString(ShellHsqldbConnConfig config) {
        if (StringUtil.isBlank(config.getHost())) {
            throw new IllegalArgumentException("Hsqldb server host is empty");
        }
        if (StringUtil.isBlank(config.getDatabase())) {
            throw new IllegalArgumentException("Hsqldb database name is empty");
        }
        StringBuilder builder = new StringBuilder(config.isUseSSL() ? "jdbc:hsqldb:hsqls://" : "jdbc:hsqldb:hsql://")
                .append(config.getHost().trim());
        if (config.getPort() != null && config.getPort() > 0) {
            builder.append(':').append(config.getPort());
        }
        builder.append('/').append(config.getDatabase().trim());
        return builder.toString();
    }
}
