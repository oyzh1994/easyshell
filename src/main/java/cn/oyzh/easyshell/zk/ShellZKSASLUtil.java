package cn.oyzh.easyshell.zk;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.zk.ShellZKSASLConfig;

import javax.security.auth.login.AppConfigurationEntry;
import javax.security.auth.login.Configuration;
import java.security.Security;
import java.util.HashMap;
import java.util.Map;

/**
 * sasl工具类
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKSASLUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellZKSASLUtil() {
    }

    // /**
    //  * 连接存储
    //  */
    // private static final ShellConnectStore CONNECT_STORE = ShellConnectStore.INSTANCE;

    // /**
    //  * sasl配置存储
    //  */
    // private static final ShellZKSASLConfigStore CONFIG_STORE = ShellZKSASLConfigStore.INSTANCE;

    /**
     * 注册配置类
     */
    public static void registerConfiguration() {
        Security.setProperty("login.configuration.provider", ShellZKSASLConfiguration.class.getName());
    }

    /**
     * 移除sasl配置
     *
     * @param iid zk连接id
     * @see ShellConnect
     */
    public synchronized static void removeSasl(String iid) {
        if (Configuration.getConfiguration() instanceof ShellZKSASLConfiguration configuration) {
            configuration.removeAppConfigurationEntry(iid);
        }
    }

    /**
     * 是否开启sasl
     *
     * @param iid zk连接id
     * @param saslConfig sasl配置
     * @return 结果
     * @see ShellConnect
     */
    public static boolean isNeedSasl(String iid,ShellZKSASLConfig saslConfig) {
        if (StringUtil.isNotBlank(iid)
                && saslConfig != null
                && StringUtil.isNotBlank(saslConfig.getUserName())
                && StringUtil.isNotBlank(saslConfig.getPassword())
                && Configuration.getConfiguration() instanceof ShellZKSASLConfiguration) {
            addSaslEntry(iid, saslConfig);
            return true;
        }
        return false;
    }

    /**
     * 添加sasl配置
     *
     * @param iid        登录上下文名称
     * @param config     sasl配置
     */
    private static void addSaslEntry(String iid, ShellZKSASLConfig config) {
        if (Configuration.getConfiguration() instanceof ShellZKSASLConfiguration configuration) {
            Map<String, String> options = new HashMap<>();
            options.put("username", config.getUserName());
            options.put("password", config.getPassword());
            AppConfigurationEntry entry = new AppConfigurationEntry("org.apache.zookeeper.server.auth.DigestLoginModule", AppConfigurationEntry.LoginModuleControlFlag.REQUIRED, options);
            configuration.putAppConfigurationEntry(iid, entry);
        }
    }
}
