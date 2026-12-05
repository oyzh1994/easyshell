package cn.oyzh.easyshell.test;

import java.security.*;
import java.util.Base64;

/**
 * 生成 JSch 兼容的 Ed25519 密钥对的测试工具
 *
 * @author oyzh
 * @since 2025-04-03
 */
public class JSchEd25519Generator {
    /**
     * 程序入口
     *
     * @param args 参数
     * @throws Exception 异常
     */
    public static void main(String[] args) throws Exception {
        // 生成密钥对（需Java 15+或BouncyCastle）
        KeyPairGenerator kpg = KeyPairGenerator.getInstance("Ed25519");
        KeyPair keyPair = kpg.generateKeyPair();

        // 生成OpenSSH公钥
        String publicKey = "ssh-ed25519 " + 
            Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());

        // 生成PKCS#8格式私钥（JSch兼容）
        String privateKey = "-----BEGIN PRIVATE KEY-----\n" +
            Base64.getMimeEncoder(64, new byte[]{'\n'}).encodeToString(
                keyPair.getPrivate().getEncoded()
            ) + "\n-----END PRIVATE KEY-----";

        System.out.println("Public Key:\n" + publicKey);
        System.out.println("\nPrivate Key (PKCS#8):\n" + privateKey);
    }
}
