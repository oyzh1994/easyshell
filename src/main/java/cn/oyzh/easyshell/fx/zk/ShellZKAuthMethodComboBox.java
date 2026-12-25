package cn.oyzh.easyshell.fx.zk;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * ZooKeeper 认证方式下拉框
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellZKAuthMethodComboBox extends FXComboBox<String> {

    @Override
    public void initNode() {
        this.addItem("Digest");
        this.addItem("SASL");
        super.initNode();
    }

    /**
     * 获取认证方式
     *
     * @return 认证方式
     */
    public String getAuthMethod() {
        return "SASL".equalsIgnoreCase(this.getSelectedItem())
                ? ShellConnect.ZK_AUTH_SASL
                : ShellConnect.ZK_AUTH_DIGEST;
    }

    /**
     * 选中认证方式
     *
     * @param method 认证方式
     */
    public void selectAuthMethod(String method) {
        this.select(ShellConnect.ZK_AUTH_SASL.equalsIgnoreCase(method) ? "SASL" : "Digest");
    }

    /**
     * 是否sasl认证
     *
     * @return 结果
     */
    public boolean isSaslAuth() {
        return ShellConnect.ZK_AUTH_SASL.equals(this.getAuthMethod());
    }
}
