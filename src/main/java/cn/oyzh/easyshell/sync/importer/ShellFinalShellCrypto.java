package cn.oyzh.easyshell.sync.importer;

import cn.oyzh.common.util.StringUtil;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.DESKeySpec;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Random;

/**
 * FinalShell 连接密码加解密
 *
 * @author oyzh
 * @since 2026-12-30
 */
final class ShellFinalShellCrypto {

    /**
     * 密钥派生常量
     */
    private static final long KEY_NUMBER = 3680984568597093857L;

    private ShellFinalShellCrypto() {
    }

    /**
     * 解密 FinalShell 连接密码
     *
     * @param cipherText Base64 密文
     * @return 明文密码，无法解密时返回空字符串
     */
    static String decryptPassword(String cipherText) {
        if (StringUtil.isBlank(cipherText)) {
            return "";
        }
        try {
            byte[] buf = Base64.getDecoder().decode(cipherText.trim());
            if (buf.length <= 8) {
                return "";
            }
            byte[] head = new byte[8];
            System.arraycopy(buf, 0, head, 0, head.length);
            byte[] data = new byte[buf.length - head.length];
            System.arraycopy(buf, head.length, data, 0, data.length);
            byte[] key = randomKey(head);
            DESKeySpec keySpec = new DESKeySpec(key);
            SecretKeyFactory keyFactory = SecretKeyFactory.getInstance("DES");
            SecretKey secretKey = keyFactory.generateSecret(keySpec);
            Cipher cipher = Cipher.getInstance("DES");
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new SecureRandom());
            return new String(cipher.doFinal(data), StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return "";
        }
    }

    /**
     * 加密密码（测试与兼容校验用）
     *
     * @param plainText 明文
     * @param head      8 字节随机头
     * @return Base64 密文
     */
    static String encryptPassword(String plainText, byte[] head) throws Exception {
        byte[] key = randomKey(head);
        DESKeySpec keySpec = new DESKeySpec(key);
        SecretKeyFactory keyFactory = SecretKeyFactory.getInstance("DES");
        SecretKey secretKey = keyFactory.generateSecret(keySpec);
        Cipher cipher = Cipher.getInstance("DES");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, new SecureRandom());
        byte[] data = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        byte[] buf = new byte[head.length + data.length];
        System.arraycopy(head, 0, buf, 0, head.length);
        System.arraycopy(data, 0, buf, head.length, data.length);
        return Base64.getEncoder().encodeToString(buf);
    }

    private static byte[] randomKey(byte[] head) throws Exception {
        long ks = KEY_NUMBER / (long) new Random((long) head[5]).nextInt(127);
        Random random = new Random(ks);
        int t = head[0];
        for (int i = 0; i < t; ++i) {
            random.nextLong();
        }
        long n = random.nextLong();
        Random r2 = new Random(n);
        long[] values = new long[]{(long) head[4], r2.nextLong(), (long) head[7], (long) head[3],
                r2.nextLong(), (long) head[1], random.nextLong(), (long) head[2]};
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(bos);
        for (long value : values) {
            dos.writeLong(value);
        }
        dos.close();
        return MessageDigest.getInstance("MD5").digest(bos.toByteArray());
    }
}
