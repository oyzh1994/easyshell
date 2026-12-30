package cn.oyzh.easyshell.sync.importer;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Navicat NCX 密码解密（Navicat 12+ AES-128-CBC 与 Navicat 11 Blowfish 兼容模式）
 *
 * @author oyzh
 * @since 2026-12-30
 */
final class ShellNavicatCrypto {

    private static final byte[] AES_KEY = "libcckeylibcckey".getBytes(StandardCharsets.US_ASCII);

    private static final byte[] AES_IV = "libcciv libcciv ".getBytes(StandardCharsets.US_ASCII);

    private static final byte[] BLOWFISH_SEED = "3DC5CA39".getBytes(StandardCharsets.US_ASCII);

    private ShellNavicatCrypto() {
    }

    /**
     * 解密 NCX 密码字段；解密失败时返回空串，避免将密文误作密码使用
     */
    static String decryptPassword(String hexText) {
        if (hexText == null || hexText.trim().isEmpty()) {
            return "";
        }
        String clean = hexText.trim();
        if (clean.length() == 0 || clean.length() % 2 != 0) {
            return "";
        }
        for (int i = 0; i < clean.length(); i++) {
            if (Character.digit(clean.charAt(i), 16) < 0) {
                return "";
            }
        }
        byte[] bytes = new byte[clean.length() / 2];
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) Integer.parseInt(clean.substring(i * 2, i * 2 + 2), 16);
        }
        if (bytes.length % 16 == 0) {
            String aesPlain = tryAesDecrypt(bytes);
            if (aesPlain != null) {
                return aesPlain;
            }
        }
        String blowfishPlain = tryBlowfishDecrypt(bytes);
        return blowfishPlain == null ? "" : blowfishPlain;
    }

    private static String tryAesDecrypt(byte[] bytes) {
        try {
            Cipher cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(AES_KEY, "AES"), new IvParameterSpec(AES_IV));
            byte[] plain = cipher.doFinal(bytes);
            return decodePrintable(plain);
        } catch (Exception ex) {
            return null;
        }
    }

    private static String tryBlowfishDecrypt(byte[] bytes) {
        try {
            byte[] sha1 = MessageDigest.getInstance("SHA-1").digest(BLOWFISH_SEED);
            SecretKeySpec key = new SecretKeySpec(sha1, "Blowfish");
            Cipher decryptor = Cipher.getInstance("Blowfish/ECB/NoPadding");
            decryptor.init(Cipher.DECRYPT_MODE, key);
            Cipher encryptor = Cipher.getInstance("Blowfish/ECB/NoPadding");
            encryptor.init(Cipher.ENCRYPT_MODE, key);
            byte[] iv = new byte[8];
            Arrays.fill(iv, (byte) 0xFF);
            byte[] cv = encryptor.doFinal(iv);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            int fullBlocks = bytes.length / 8;
            for (int i = 0; i < fullBlocks; i++) {
                byte[] block = Arrays.copyOfRange(bytes, i * 8, i * 8 + 8);
                byte[] decrypted = decryptor.doFinal(block);
                byte[] nextCv = new byte[8];
                for (int j = 0; j < 8; j++) {
                    out.write(decrypted[j] ^ cv[j]);
                    nextCv[j] = (byte) (cv[j] ^ block[j]);
                }
                cv = nextCv;
            }
            int tail = bytes.length % 8;
            if (tail > 0) {
                byte[] stream = encryptor.doFinal(cv);
                for (int i = 0; i < tail; i++) {
                    out.write(bytes[fullBlocks * 8 + i] ^ stream[i]);
                }
            }
            return decodePrintable(out.toByteArray());
        } catch (Exception ex) {
            return null;
        }
    }

    private static String decodePrintable(byte[] bytes) throws CharacterCodingException {
        String text = StandardCharsets.UTF_8.newDecoder()
                .onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT)
                .decode(ByteBuffer.wrap(bytes)).toString();
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (Character.isISOControl(ch)) {
                return null;
            }
        }
        return text;
    }
}
