package cn.oyzh.easyshell.tabs.memcached.node;

import cn.oyzh.fx.plus.controls.hex.HexStatusLabel;
import cn.oyzh.fx.plus.controls.hex.HexView;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.fxml.FXML;

/**
 * memcached键hex组件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeyHexTabController extends SubTabController {

    /**
     * hex视图组件
     */
    @FXML
    private HexView hexView;

    /**
     * hex状态组件
     */
    @FXML
    private HexStatusLabel statusLabel;

    /**
     * 初始化hex
     */
    public void initHex() {
        try {
            byte[] data = this.parent().valueBytes();
            if (data != null) {
                this.hexView.enable();
                this.hexView.openBytes(data);
                this.statusLabel.init(this.hexView);
            } else {
                this.hexView.close();
                this.hexView.disable();
                this.statusLabel.stop();
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public ShellMemcachedKeyTabController parent() {
        return (ShellMemcachedKeyTabController) super.parent();
    }

    @Override
    public void destroy() {
        this.hexView.destroy();
        this.statusLabel.destroy();
        super.destroy();
    }
}