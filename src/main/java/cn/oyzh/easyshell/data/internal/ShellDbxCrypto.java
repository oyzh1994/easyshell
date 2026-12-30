package cn.oyzh.easyshell.data.internal;

import com.alibaba.fastjson2.JSONObject;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;

/**
 * DBX 加密配置解密（PBKDF2-HMAC-SHA256 100000 次迭代 + AES-256-GCM）
 *
 * @author oyzh
 * @since 2026-12-30
 */
final class ShellDbxCrypto {

    private static final String ENCRYPTED_FORMAT = "dbx-encrypted";

    private static final String KDF_ALGORITHM = "PBKDF2WithHmacSHA256";

    private static final String CIPHER_ALGORITHM = "AES/GCM/NoPadding";

    private static final int PBKDF2_ITERATIONS = 100_000;

    private static final int KEY_BITS = 256;

    private static final int GCM_TAG_BITS = 128;

    private ShellDbxCrypto() {
    }

    static boolean isEncryptedEnvelope(JSONObject object) {
        if (object == null) {
            return false;
        }
        if (!ENCRYPTED_FORMAT.equals(object.getString("format"))) {
            return false;
        }
        Integer version = object.getInteger("version");
        return version != null && version == 1;
    }

    static String decrypt(JSONObject envelope, String passphrase) throws ShellConfigImportException {
        if (envelope == null) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        Integer version = envelope.getInteger("version");
        if (version == null || version != 1) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        String saltText = envelope.getString("salt");
        String ivText = envelope.getString("iv");
        String dataText = envelope.getString("data");
        if (isBlank(saltText) || isBlank(ivText) || isBlank(dataText)) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        if (passphrase == null || passphrase.isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.PASSPHRASE_REQUIRED);
        }
        try {
            byte[] salt = Base64.getDecoder().decode(saltText.trim());
            byte[] iv = Base64.getDecoder().decode(ivText.trim());
            byte[] data = Base64.getDecoder().decode(dataText.trim());
            PBEKeySpec keySpec = new PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS);
            SecretKeyFactory factory = SecretKeyFactory.getInstance(KDF_ALGORITHM);
            byte[] keyBytes = factory.generateSecret(keySpec).getEncoded();
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(keyBytes, "AES"),
                    new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plainBytes = cipher.doFinal(data);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.WRONG_PASSPHRASE, ex);
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
