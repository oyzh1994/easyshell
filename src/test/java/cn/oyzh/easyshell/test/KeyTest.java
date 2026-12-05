package cn.oyzh.easyshell.test;

import cn.oyzh.ssh.util.SSHKeyUtil;
import org.apache.commons.codec.binary.Base64;
import org.apache.sshd.common.config.keys.KeyUtils;
import org.apache.sshd.common.config.keys.writer.openssh.OpenSSHKeyPairResourceWriter;
import org.apache.sshd.common.keyprovider.KeyPairProvider;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyPair;

/**
 * SSH 密钥对生成与 OpenSSH 格式输出的测试
 *
 * @author oyzh
 * @since 2025-06-22
 */
public class KeyTest {

    /**
     * 执行test1处理
     *
     * @throws GeneralSecurityException 异常
     * @throws IOException 异常
     */
    @Test
    public void test1() throws GeneralSecurityException, IOException {
        KeyPair keyPair = KeyUtils.generateKeyPair(KeyPairProvider.SSH_ED25519, 256);

      String  publicKey = Base64.encodeBase64String(keyPair.getPublic().getEncoded());
        String  privateKey = Base64.encodeBase64String(keyPair.getPrivate().getEncoded());
        System.out.println(publicKey);
        System.out.println(privateKey);
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        OpenSSHKeyPairResourceWriter.INSTANCE
                .writePublicKey(keyPair.getPublic(), null, baos);

        ByteArrayOutputStream baos1 = new ByteArrayOutputStream();
        OpenSSHKeyPairResourceWriter.INSTANCE
                .writePrivateKey(keyPair, null,null, baos1);

        System.out.println(baos.toString());
        System.out.println(baos1.toString());

    }

    /**
     * 执行test2处理
     *
     * @throws Exception 异常
     */
    @Test
    public void test2() throws Exception {
        String[] res=  SSHKeyUtil.generateDsa(2048,"111");

        System.out.println(res[0]);
        System.out.println(res[1]);
    }
}
