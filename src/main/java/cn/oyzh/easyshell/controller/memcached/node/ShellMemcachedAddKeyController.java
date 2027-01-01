package cn.oyzh.easyshell.controller.memcached.node;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.memcached.ShellMemcachedUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.nio.charset.StandardCharsets;

/**
 * memcached键添加业务
 *
 * @author oyzh
 * @since 2027-01-01
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "memcached/node/shellMemcachedAddKey.fxml"
)
public class ShellMemcachedAddKeyController extends StageController {

    /**
     * 键名
     */
    @FXML
    private ClearableTextField keyPath;

    /**
     * 标志位
     */
    @FXML
    private NumberTextField flags;

    /**
     * 过期时间（秒，0表示永不过期）
     */
    @FXML
    private NumberTextField ttl;

    /**
     * 键值数据
     */
    @FXML
    private Editor keyData;

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 是否只读模式
     *
     * @return 结果
     */
    private boolean readonly() {
        return this.client != null && this.client.getShellConnect().isReadonly();
    }

    /**
     * 添加memcached键
     */
    @FXML
    private void addKey() {
        if (this.readonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        if (!this.keyPath.validate()) {
            this.keyPath.requestFocus();
            return;
        }
        String key = this.keyPath.getTextTrim();
        if (StringUtil.isEmpty(key)) {
            MessageBox.warn(ShellI18nHelper.memcachedKeyEmpty(), this.getWindow());
            this.keyPath.requestFocus();
            return;
        }
        try {
            ShellMemcachedUtil.validateKey(key);
        } catch (Exception ex) {
            MessageBox.warn(ShellI18nHelper.memcachedKeyInvalid(), this.getWindow());
            this.keyPath.requestFocus();
            return;
        }
        Long flagsValue = this.flags.getLongValue();
        int finalFlags = flagsValue == null ? 0 : (int) Math.max(0, Math.min(flagsValue, Integer.MAX_VALUE));
        Long ttlValue = this.ttl.getLongValue();
        long parsedTtl = ttlValue == null ? 0 : ttlValue;
        if (parsedTtl < 0 || parsedTtl > Integer.MAX_VALUE) {
            MessageBox.warn(ShellI18nHelper.memcachedTtlInvalid(), this.getWindow());
            this.ttl.requestFocus();
            return;
        }
        final int finalTtl = (int) parsedTtl;
        String text = this.keyData.getText();
        byte[] value = text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                // 已存在的键不允许覆盖，避免误改线上数据
                if (this.client.get(key) != null) {
                    FXUtil.runWait(() -> {
                        MessageBox.warn(ShellI18nHelper.memcachedKeyExists(key), this.getWindow());
                        this.keyPath.requestFocus();
                    });
                    return;
                }
                boolean added = this.client.add(key, value, finalFlags, finalTtl);
                if (!added) {
                    FXUtil.runWait(() -> {
                        MessageBox.warn(ShellI18nHelper.memcachedKeyExists(key), this.getWindow());
                        this.keyPath.requestFocus();
                    });
                    return;
                }
                FXUtil.runWait(() -> {
                    this.setProp("addedKey", key);
                    this.closeWindow();
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 粘贴数据
     */
    @FXML
    private void pasteData() {
        this.keyData.paste();
        this.keyData.requestFocus();
    }

    /**
     * 清空数据
     */
    @FXML
    private void clearData() {
        this.keyData.clear();
        this.keyData.requestFocus();
    }

    /**
     * 解析为json
     */
    @FXML
    private void parseToJson() {
        String text = this.keyData.getTextTrim();
        try {
            if ("json".equals(this.keyData.getUserData())) {
                String jsonStr = JSONUtil.toJson(text);
                this.keyData.text(jsonStr);
                this.keyData.setUserData("text");
            } else if (text.contains("{") || text.contains("[") || "text".equals(this.keyData.getUserData())) {
                String jsonStr = JSONUtil.toPretty(text);
                this.keyData.text(jsonStr);
                this.keyData.setUserData("json");
            }
        } catch (Exception ignore) {
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.client = this.getProp("client");
        this.keyPath.requestFocus();
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.memcachedNewKeyTitle();
    }

    @Override
    public void destroy() {
        this.keyData.destroy();
        super.destroy();
    }
}
