package cn.oyzh.easyshell.access;

import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnConfig;
import cn.oyzh.easyshell.jdbc.ShellJdbcConnManager;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Microsoft Access 连接管理器。
 * <p>
 * 单文件连接：首次打开时校验路径、按需创建父目录与库文件并打开 UCanAccess 连接；
 * 连接失效后由父类 {@code DBConnManager} 检测并回调本类重建连接。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellAccessConnManager extends ShellJdbcConnManager {

    @Override
    public Connection initConnection(String name, String user, String password) throws Exception {
        ShellAccessConnConfig config = this.accessConfig();
        String filePath = config.getFilePath();
        if (filePath == null || filePath.isBlank()) {
            throw new ShellException("Access database file path is empty");
        }
        Path path = Path.of(filePath);
        boolean created = false;
        if (Files.exists(path)) {
            if (!Files.isRegularFile(path)) {
                throw new ShellException("Access database path is not a file: " + path);
            }
        } else {
            if (!config.isCreateIfMissing()) {
                throw new ShellException("Access database file not found: " + path);
            }
            Path parent = path.getParent();
            if (parent != null) {
                try {
                    Files.createDirectories(parent);
                } catch (IOException ex) {
                    throw new ShellException("Access database directory create failed: " + parent, ex);
                }
            }
            created = true;
        }
        String url = ShellAccessHelper.connectionUrl(config, created);
        Properties props = new Properties();
        return this.openConnection(url, props);
    }

    /**
     * 获取 Access 连接配置
     *
     * @return 连接配置
     */
    public ShellAccessConnConfig accessConfig() {
        ShellJdbcConnConfig config = this.jdbcConfig();
        if (!(config instanceof ShellAccessConnConfig accessConfig)) {
            throw new IllegalStateException("Access connection config is not initialized");
        }
        return accessConfig;
    }

    @Override
    public String getConnectionString() {
        return this.jdbcConfig().getUrl();
    }

    /**
     * UCanAccess 在部分不可恢复错误后会关闭底层 HSQLDB 会话，
     * 此时 {@link Connection#isValid(int)} 会抛出连接已关闭异常而不是返回 false。
     * 将异常按连接失效处理，交由 {@code DBConnManager} 重建连接。
     */
    @Override
    public boolean isValid(Connection connection) throws SQLException {
        try {
            if (connection == null || connection.isClosed()) {
                return false;
            }
            int timeout = this.getConfig() == null ? 1 : Math.max(1, this.getConnectTimeout());
            if (!connection.isValid(timeout)) {
                return false;
            }
            // UCanAccess 内部会话被关闭后包装连接仍报告 isClosed=false / isValid=true，
            // 只有真正访问元数据或执行语句时才抛出 connection exception: closed；
            // 这里用一次轻量元数据探测识别不可恢复的已关闭连接，交由 DBConnManager 重建。
            try (java.sql.ResultSet ignored = connection.getMetaData()
                    .getTables(null, null, "__easyshell_access_probe__", new String[]{"TABLE"})) {
                return true;
            }
        } catch (Exception ex) {
            return false;
        }
    }
}
