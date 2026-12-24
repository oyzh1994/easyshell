package cn.oyzh.easyshell.duckdb;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.fx.db.conn.DBConnManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * DuckDB 连接管理器。
 * <p>
 * 独立于通用 JDBC 兼容模式：单文件（或内存）连接。文件库打开前校验路径与
 * 按需创建策略；只读连接通过 {@code duckdb.read_only=true} 打开，文件缺失时
 * 直接报错而不会生成空库。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellDuckdbConnManager extends DBConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellDuckdbConnConfig config = this.duckdbConfig();
        if (!config.isMemory()) {
            String filePath = config.getFilePath();
            if (filePath == null || filePath.isBlank()) {
                throw new ShellException("DuckDB database file path is empty");
            }
            Path path = Path.of(filePath);
            if (Files.exists(path)) {
                if (!Files.isRegularFile(path)) {
                    throw new ShellException("DuckDB database path is not a file: " + path);
                }
            } else {
                if (config.isReadOnly() || !config.isCreateIfMissing()) {
                    throw new ShellException("DuckDB database file not found: " + path);
                }
                Path parent = path.getParent();
                if (parent != null) {
                    try {
                        Files.createDirectories(parent);
                    } catch (IOException ex) {
                        throw new ShellException("DuckDB database directory create failed: " + parent, ex);
                    }
                }
            }
        }
        Properties props = ShellDuckdbHelper.connectionProperties(config);
        return this.openConnection(config.getUrl(), props);
    }

    /**
     * 获取 DuckDB 连接配置
     *
     * @return 连接配置
     */
    public ShellDuckdbConnConfig duckdbConfig() {
        if (!(this.config instanceof ShellDuckdbConnConfig duckdbConfig)) {
            throw new IllegalStateException("DuckDB connection config is not initialized");
        }
        return duckdbConfig;
    }

    @Override
    public String getConnectionString() {
        return this.duckdbConfig().getUrl();
    }

    @Override
    public boolean isValid(Connection connection) throws SQLException {
        try {
            if (connection == null || connection.isClosed()) {
                return false;
            }
            int timeout = this.getConfig() == null ? 1 : Math.max(1, this.getConnectTimeout());
            return connection.isValid(timeout);
        } catch (Exception ex) {
            return false;
        }
    }
}