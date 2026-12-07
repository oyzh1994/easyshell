package cn.oyzh.easyshell.fx.key;
import java.util.Locale;

import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * shell密钥长度选择框
 *
 * @author oyzh
 * @since 2025-04-03
 */
public class ShellKeyLengthComboBox extends FXComboBox<Integer> {

    /**
     * 初始化密钥长度选项
     *
     * @param keyType 密钥类型
     */
    public void init(String keyType) {
        this.clearItems();
        if (keyType == null) {
            return;
        }
        switch (keyType.toUpperCase(Locale.ROOT)) {
            case "RSA":
                this.addItem(1024);
                this.addItem(2048);
                this.addItem(3072);
                this.addItem(4096);
                this.addItem(8192);
                this.select(1);
                break;
            case "ED25519":
                this.addItem(256);
                this.select(0);
                break;
            case "ECDSA":
                this.addItem(256);
                this.addItem(384);
                this.addItem(521);
                this.select(0);
                break;
            case "DSA":
                this.addItem(1024);
                this.select(0);
                break;
        }
    }
}
