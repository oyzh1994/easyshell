package cn.oyzh.easyshell.popups.zk;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.qrcode.QRCodeUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.zk.ShellZKNode;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.PopupController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.PopupAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.scene.image.ImageView;
import javafx.stage.WindowEvent;

import java.awt.image.BufferedImage;

/**
 * zk数据二维码业务
 *
 * @author oyzh
 * @since 2025-09-01
 */
@PopupAttribute(
        value = FXConst.POPUP_PATH + "zk/shellZKNodeQRCodePopup.fxml"
)
/**
 * ZK Node QR Code Popup 控制器。
 *
 * @author oyzh
 * @since 2025-09-05
 */
public class ShellZKNodeQRCodePopupController extends PopupController {

    /**
     * 二维码图片
     */
    @FXML
    private ImageView qrcode;

    @Override
    public void onWindowShowing(WindowEvent event) {
        super.onWindowShowing(event);
        this.initQRCode();
    }

    /**
     * 初始化二维码
     */
    private void initQRCode() {
        try {
            ShellZKNode zkNode = this.getProp("zkNode");
            String nodeData = this.getProp("nodeData");
            StringBuilder builder = new StringBuilder();
            builder.append(ShellI18nHelper.label(I18nHelper.nodePath(), zkNode.decodeNodePath()))
                    .append("\n")
                    .append(ShellI18nHelper.label(I18nHelper.nodeData(), nodeData));
            JulLog.info("generate qrcode begin.");
            int codeW = (int) NodeUtil.getWidth(this.qrcode);
            int codeH = (int) NodeUtil.getHeight(this.qrcode);
            BufferedImage source = QRCodeUtil.createImage(builder.toString(), "utf-8", codeW, codeH);
            this.qrcode.setImage(FXUtil.toImage(source));
        } catch (Exception ex) {
            this.closeWindow();
            JulLog.error("Exception caught", ex);
            JulLog.warn("initQRCode error, ex:{}", ex.getMessage());
            MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
        }
    }
}
