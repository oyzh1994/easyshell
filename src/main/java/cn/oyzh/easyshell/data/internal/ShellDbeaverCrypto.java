package cn.oyzh.easyshell.data.internal;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/**
 * DBeaver credentials-config.json 密码解密（AES-128-CBC，前 16 字节为 IV）
 *
 * @author oyzh
 * @since 2026-12-30
 */
final class ShellDbeaverCrypto {

    private static final byte[] AES_KEY = new byte[]{
            (byte) 0xBA, (byte) 0xBB, 0x4A, (byte) 0x9F, 0x77, 0x4A, (byte) 0xB8, 0x53,
            (byte) 0xC9, 0x6C, 0x2D, 0x65, 0x3D, (byte) 0xFE, 0x54, 0x4A
    };

    private ShellDbeaverCrypto() {
    }

    /**
     * 解密 DBeaver 凭证文件，失败或格式不符时返回 null
     */
    static JSONObject decryptCredentials(byte[] data) {
        if (data == null || data.length <= 16) {
            return null;
        }
        try {
            byte[] iv = Arrays.copyOfRange(data, 0, 16);
            byte[] encrypted = Arrays.copyOfRange(data, 16, data.length);
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(AES_KEY, "AES"), new IvParameterSpec(iv));
            byte[] plain = cipher.doFinal(encrypted);
            String text = new String(plain, StandardCharsets.UTF_8).trim();
            if (text.startsWith("\uFEFF")) {
                text = text.substring(1).trim();
            }
            Object parsed = JSON.parse(text);
            return parsed instanceof JSONObject object ? object : null;
        } catch (Exception ex) {
            return null;
        }
    }
}
