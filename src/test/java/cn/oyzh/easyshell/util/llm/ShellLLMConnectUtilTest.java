package cn.oyzh.easyshell.util.llm;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.store.ShellConnectStore;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * ShellLLMConnectUtilTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellLLMConnectUtilTest {

    /**
     * 不支持的连接类型不进入大模型连接筛选列表。
     */
    @Test
    public void excludesUnsupportedConnectTypes() {
        for (String type : List.of(
                ShellPrototype.RDP,
                ShellPrototype.VNC,
                ShellPrototype.TELNET,
                ShellPrototype.SERIAL,
                ShellPrototype.RLOGIN)) {
            assertFalse(type, ShellLLMConnectUtil.supports(this.connect(type)));
        }
        assertFalse(ShellLLMConnectUtil.supports(null));
    }

    /**
     * 支持大模型的协议连接应包含在筛选列表。
     */
    @Test
    public void includesSupportedConnectTypes() {
        for (String type : List.of(
                ShellPrototype.SSH,
                ShellPrototype.MYSQL,
                ShellPrototype.POSTGRESQL,
                ShellPrototype.REDIS,
                ShellPrototype.ZOOKEEPER,
                ShellPrototype.ETCD,
                ShellPrototype.MQTT,
                ShellPrototype.S3,
                ShellPrototype.IPMI,
                ShellPrototype.MONGO,
                ShellPrototype.HTTP,
                ShellPrototype.SFTP,
                ShellPrototype.FTP,
                ShellPrototype.SMB,
                ShellPrototype.WEBDAV,
                ShellPrototype.LOCAL,
                ShellPrototype.WSL,
                ShellPrototype.RSH,
                ShellPrototype.MOSH,
                ShellPrototype.HSQLDB,
                ShellPrototype.DERBY,
                ShellPrototype.QUESTDB,
                ShellPrototype.CRATEDB,
                ShellPrototype.TDENGINE,
                ShellPrototype.CLICKHOUSE)) {
            assertTrue(type, ShellLLMConnectUtil.supports(this.connect(type)));
            assertTrue(type, ShellConnectStore.isLLMSupported(this.connect(type)));
        }
    }

    /**
     * 创建指定类型的连接。
     *
     * @param type 类型
     * @return 连接
     */
    private ShellConnect connect(String type) {
        ShellConnect connect = new ShellConnect();
        connect.setType(type);
        return connect;
    }
}
