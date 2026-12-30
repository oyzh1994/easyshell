package cn.oyzh.easyshell.data.internal;

import cn.oyzh.common.util.StringUtil;
import com.sun.jna.platform.win32.Crypt32;
import com.sun.jna.platform.win32.Kernel32;
import com.sun.jna.platform.win32.WinCrypt;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * MobaXterm 密码解密
 * <p>
 * 未设置主密码时使用可逆混淆算法（SessionP 或系统信息派生密钥）；
 * 设置主密码后使用 AES-256-CFB8，密钥来自 SHA-512(主密码) 前 32 字节或注册表中经 DPAPI 保护的主密钥哈希。
 *
 * @author oyzh
 * @since 2026-12-30
 */
final class ShellMobaXtermCrypto {

    /**
     * 混淆算法初始密钥
     */
    private static final String DEFAULT_KEY = "0d5e9n1348/U2+67";

    /**
     * 混淆算法字符集
     */
    private static final String KEY_ALPHABET = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz+/";

    /**
     * DPAPI blob 版本与提供者 GUID 头
     */
    private static final byte[] DPAPI_HEADER = new byte[]{0x01, 0x00, 0x00, 0x00,
            (byte) 0xD0, (byte) 0x8C, (byte) 0x9D, (byte) 0xDF, 0x01, 0x15, (byte) 0xD1, 0x11,
            (byte) 0x8C, 0x7A, 0x00, (byte) 0xC0, 0x4F, (byte) 0xC2, (byte) 0x97, (byte) 0xEB};

    private ShellMobaXtermCrypto() {
    }

    /**
     * 是否 Windows 系统
     *
     * @return 结果
     */
    static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
    }

    /**
     * 当前系统用户名
     *
     * @return 用户名
     */
    static String systemUserName() {
        return System.getProperty("user.name", "");
    }

    /**
     * 当前系统主机名
     *
     * @return 主机名
     */
    static String systemHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception ex) {
            return "";
        }
    }

    /**
     * 生成混淆算法密钥
     *
     * @param sysUser   系统用户名
     * @param sysHost   系统主机名
     * @param sessionP  SessionP（无连接上下文时使用）
     * @param connUser  连接用户名（注册表密码时传入）
     * @param connHost  连接主机（注册表密码时传入）
     * @return 密钥，无法生成时返回 null
     */
    static byte[] obfuscationKey(String sysUser, String sysHost, String sessionP, String connUser, String connHost) {
        byte[][] keySpace = new byte[4][];
        if (connUser != null && connHost != null) {
            byte[] s1 = repeatToLimit(concat(ascii(sysUser), ascii(sysHost)));
            byte[] s2 = repeatToLimit(concat(ascii(connUser), ascii(connHost)));
            if (s1 == null || s2 == null) {
                return null;
            }
            keySpace[0] = upper(s1);
            keySpace[1] = upper(s2);
            keySpace[2] = lower(s1);
            keySpace[3] = lower(s2);
        } else {
            byte[] s = repeatToLimit(ascii(sessionP));
            if (s == null) {
                return null;
            }
            keySpace[0] = upper(s);
            keySpace[1] = upper(s);
            keySpace[2] = lower(s);
            keySpace[3] = lower(s);
        }
        byte[] key = ascii(DEFAULT_KEY);
        for (int i = 0; i < key.length; i++) {
            byte b = keySpace[(i + 1) % keySpace.length][i];
            if (indexOf(key, b) < 0 && KEY_ALPHABET.indexOf(b) >= 0) {
                key[i] = b;
            }
        }
        return key;
    }

    /**
     * 解密混淆模式的密码密文
     *
     * @param cipher 密文
     * @param key    混淆密钥
     * @return 明文密码，解密失败返回 null
     */
    static String decryptObfuscated(String cipher, byte[] key) {
        if (StringUtil.isBlank(cipher) || key == null) {
            return null;
        }
        List<Byte> bytes = new ArrayList<>();
        for (byte c : ascii(cipher.trim())) {
            if (indexOf(key, c) >= 0) {
                bytes.add(c);
            }
        }
        if (bytes.isEmpty() || bytes.size() % 2 != 0) {
            return null;
        }
        byte[] rolling = key.clone();
        byte[] plain = new byte[bytes.size() / 2];
        for (int i = 0; i < bytes.size(); i += 2) {
            int low = indexOf(rolling, bytes.get(i));
            rolling = rotateRight(rolling);
            int high = indexOf(rolling, bytes.get(i + 1));
            rolling = rotateRight(rolling);
            if (low < 0 || high < 0) {
                return null;
            }
            plain[i / 2] = (byte) ((high << 4) + low);
        }
        return decodePrintable(plain);
    }

    /**
     * 由主密码派生 AES 密钥
     *
     * @param passphrase 主密码
     * @return 32 字节密钥
     */
    static byte[] masterKeyFromPassword(String passphrase) {
        if (passphrase == null) {
            return null;
        }
        try {
            byte[] hash = MessageDigest.getInstance("SHA-512").digest(passphrase.getBytes(StandardCharsets.UTF_8));
            byte[] key = new byte[32];
            System.arraycopy(hash, 0, key, 0, key.length);
            return key;
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 通过 Windows DPAPI 解开注册表/配置中的主密钥哈希
     *
     * @param base64Blob 主密钥哈希密文（Base64）
     * @param sessionP   DPAPI 熵值 SessionP
     * @return 32 字节 AES 密钥，失败返回 null
     */
    static byte[] masterKeyFromDpapi(String base64Blob, String sessionP) {
        if (!isWindows() || StringUtil.isBlank(base64Blob)) {
            return null;
        }
        try {
            byte[] decoded = Base64.getDecoder().decode(base64Blob.trim());
            byte[] full = new byte[DPAPI_HEADER.length + decoded.length];
            System.arraycopy(DPAPI_HEADER, 0, full, 0, DPAPI_HEADER.length);
            System.arraycopy(decoded, 0, full, DPAPI_HEADER.length, decoded.length);
            byte[] entropy = sessionP == null ? new byte[0] : ascii(sessionP);
            byte[] clear = dpapiUnprotect(full, entropy);
            if (clear == null) {
                return null;
            }
            String hashText = new String(clear, StandardCharsets.US_ASCII).trim();
            byte[] hash = Base64.getDecoder().decode(hashText);
            if (hash.length < 32) {
                return null;
            }
            byte[] key = new byte[32];
            System.arraycopy(hash, 0, key, 0, key.length);
            return key;
        } catch (Throwable ex) {
            return null;
        }
    }

    /**
     * 解密 AES-256-CFB8 密码密文
     *
     * @param key           32 字节密钥
     * @param cipherBase64  Base64 密文
     * @return 明文密码，失败返回 null
     */
    static String decryptAes(byte[] key, String cipherBase64) {
        if (key == null || key.length < 32 || StringUtil.isBlank(cipherBase64)) {
            return null;
        }
        try {
            byte[] cipherBytes = Base64.getDecoder().decode(cipherBase64.trim());
            return decodePrintable(aesCfb8(key, cipherBytes, Cipher.DECRYPT_MODE));
        } catch (Exception ex) {
            return null;
        }
    }

    /**
     * 加密 AES-256-CFB8 密码（测试用）
     *
     * @param key   32 字节密钥
     * @param plain 明文
     * @return Base64 密文
     */
    static String encryptAes(byte[] key, String plain) throws Exception {
        byte[] data = aesCfb8(key, plain.getBytes(StandardCharsets.UTF_8), Cipher.ENCRYPT_MODE);
        return Base64.getEncoder().encodeToString(data);
    }

    private static byte[] aesCfb8(byte[] key, byte[] data, int mode) throws Exception {
        byte[] keyBytes = new byte[32];
        System.arraycopy(key, 0, keyBytes, 0, keyBytes.length);
        Cipher ecb = Cipher.getInstance("AES/ECB/NoPadding");
        ecb.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"));
        byte[] iv = ecb.doFinal(new byte[16]);
        Cipher cipher = Cipher.getInstance("AES/CFB8/NoPadding");
        cipher.init(mode, new SecretKeySpec(keyBytes, "AES"), new IvParameterSpec(iv));
        return cipher.doFinal(data);
    }

    private static byte[] dpapiUnprotect(byte[] data, byte[] entropy) {
        WinCrypt.DATA_BLOB in = new WinCrypt.DATA_BLOB(data);
        WinCrypt.DATA_BLOB entropyBlob = entropy.length == 0 ? null : new WinCrypt.DATA_BLOB(entropy);
        WinCrypt.DATA_BLOB out = new WinCrypt.DATA_BLOB();
        if (!Crypt32.INSTANCE.CryptUnprotectData(in, null, entropyBlob, null, null, 0, out)) {
            return null;
        }
        try {
            return out.pbData.getByteArray(0, out.cbData);
        } finally {
            Kernel32.INSTANCE.LocalFree(out.pbData);
        }
    }

    private static String decodePrintable(byte[] data) {
        String text = null;
        try {
            text = StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(data)).toString();
        } catch (CharacterCodingException ignored) {
            try {
                text = Charset.forName("GBK").newDecoder()
                        .onMalformedInput(CodingErrorAction.REPORT)
                        .onUnmappableCharacter(CodingErrorAction.REPORT)
                        .decode(ByteBuffer.wrap(data)).toString();
            } catch (CharacterCodingException ex) {
                return null;
            }
        }
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c < 0x20 || c == 0x7F) {
                return null;
            }
        }
        return text;
    }

    private static byte[] repeatToLimit(byte[] source) {
        if (source.length == 0) {
            return null;
        }
        byte[] result = source;
        while (result.length < 20) {
            result = concat(result, result);
        }
        return result;
    }

    private static byte[] concat(byte[] a, byte[] b) {
        byte[] result = new byte[a.length + b.length];
        System.arraycopy(a, 0, result, 0, a.length);
        System.arraycopy(b, 0, result, a.length, b.length);
        return result;
    }

    private static byte[] ascii(String value) {
        return (value == null ? "" : value).getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] upper(byte[] source) {
        byte[] result = source.clone();
        for (int i = 0; i < result.length; i++) {
            if (result[i] >= 'a' && result[i] <= 'z') {
                result[i] -= 32;
            }
        }
        return result;
    }

    private static byte[] lower(byte[] source) {
        byte[] result = source.clone();
        for (int i = 0; i < result.length; i++) {
            if (result[i] >= 'A' && result[i] <= 'Z') {
                result[i] += 32;
            }
        }
        return result;
    }

    private static byte[] rotateRight(byte[] key) {
        byte[] result = new byte[key.length];
        result[0] = key[key.length - 1];
        System.arraycopy(key, 0, result, 1, key.length - 1);
        return result;
    }

    private static int indexOf(byte[] data, byte value) {
        for (int i = 0; i < data.length; i++) {
            if (data[i] == value) {
                return i;
            }
        }
        return -1;
    }
}
