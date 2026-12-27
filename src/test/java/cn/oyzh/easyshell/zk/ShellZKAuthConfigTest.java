package cn.oyzh.easyshell.zk;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.zk.ShellZKSASLConfig;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

/**
 * ShellZKAuthConfigTest 测试类。
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellZKAuthConfigTest {

    @Test
    public void saslPrefersConnectUserAndPassword() {
        ShellZKSASLConfig archive = new ShellZKSASLConfig();
        archive.setIid("zk-1");
        archive.setType("Digest");
        archive.setUserName("old_user");
        archive.setPassword("old_password");
        ShellConnect connect = new ShellConnect();
        connect.setZkAuthMethod(ShellConnect.ZK_AUTH_SASL);
        connect.setUser("new_user");
        connect.setPassword("new_password");
        connect.setSaslConfig(archive);

        ShellZKSASLConfig resolved = connect.zkSaslConfig();

        assertEquals("new_user", resolved.getUserName());
        assertEquals("new_password", resolved.getPassword());
        assertNull(resolved.getType());
        assertEquals("Digest", archive.getType());
        assertEquals("old_user", archive.getUserName());
        assertEquals("old_password", archive.getPassword());
    }

    @Test
    public void saslFallsBackToArchivedConfigWhenConnectCredentialsMissing() {
        ShellZKSASLConfig archive = new ShellZKSASLConfig();
        archive.setIid("zk-1");
        archive.setType("Digest");
        archive.setUserName("old_user");
        archive.setPassword("old_password");
        ShellConnect connect = new ShellConnect();
        connect.setZkAuthMethod(ShellConnect.ZK_AUTH_SASL);
        connect.setSaslConfig(archive);

        ShellZKSASLConfig resolved = connect.zkSaslConfig();

        assertSame(archive, resolved);
        assertEquals("old_user", resolved.getUserName());
        assertEquals("old_password", resolved.getPassword());
        assertEquals("Digest", resolved.getType());
    }

    @Test
    public void legacySaslFlagFallsBackToArchivedConfig() {
        ShellZKSASLConfig archive = new ShellZKSASLConfig();
        archive.setIid("zk-1");
        archive.setType("Digest");
        archive.setUserName("old_user");
        archive.setPassword("old_password");
        ShellConnect connect = new ShellConnect();
        connect.setSaslAuth(true);
        connect.setSaslConfig(archive);

        ShellZKSASLConfig resolved = connect.zkSaslConfig();

        assertSame(archive, resolved);
        assertEquals(ShellConnect.ZK_AUTH_SASL, connect.zkAuthMethod());
    }

    @Test
    public void digestDoesNotUseSaslConfig() {
        ShellZKSASLConfig archive = new ShellZKSASLConfig();
        archive.setUserName("old_user");
        archive.setPassword("old_password");
        ShellConnect connect = new ShellConnect();
        connect.setZkAuthMethod(ShellConnect.ZK_AUTH_DIGEST);
        connect.setUser("digest_user");
        connect.setPassword("digest_password");
        connect.setSaslConfig(archive);

        assertNull(connect.zkSaslConfig());
    }
}
