package cn.oyzh.easyshell.controller.etcdv3.node;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.DisabledTextField;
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
 * etcdv3键添加业务
 *
 * @author oyzh
 * @since 2026-12-25
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "etcdv3/node/shellEtcdV3AddKey.fxml"
)
/**
 * Etcd V 3 Add Key 控制器。
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3AddKeyController extends StageController {

    /**
     * 父目录组件
     */
    @FXML
    private FXVBox parentPrefixBox;

    /**
     * 父目录前缀
     */
    @FXML
    private DisabledTextField parentPrefix;

    /**
     * 键路径
     */
    @FXML
    private ClearableTextField keyPath;

    /**
     * 租约存活时间（秒）
     */
    @FXML
    private NumberTextField ttl;

    /**
     * 键值数据
     */
    @FXML
    private Editor keyData;

    /**
     * 键路径预览
     */
    @FXML
    private DisabledTextField keyPathPreview;

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 完整键名
     */
    private String fullKey;

    /**
     * 是否只读模式
     *
     * @return 结果
     */
    private boolean readonly() {
        return this.client != null && this.client.getShellConnect().isReadonly();
    }

    /**
     * 刷新键路径预览
     *
     * @return 完整键名
     */
    private String flushPreview() {
        this.fullKey = ShellEtcdV3Util.resolveKey(this.parentPrefix.getText(), this.keyPath.getText());
        this.keyPathPreview.setText(this.fullKey);
        return this.fullKey;
    }

    /**
     * 添加etcdv3键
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
        String key = this.flushPreview();
        if (StringUtil.isEmpty(key)) {
            MessageBox.warn(ShellI18nHelper.etcdv3KeyEmpty(), this.getWindow());
            this.keyPath.requestFocus();
            return;
        }
        // 键以 "/" 结尾时键树无法正常展示，这里直接拦截
        if (key.endsWith("/")) {
            MessageBox.warn(ShellI18nHelper.etcdv3KeyPathInvalid(), this.getWindow());
            this.keyPath.requestFocus();
            return;
        }
        String ttlText = this.ttl.getTextTrim();
        Long parsedTtl = StringUtil.isNotBlank(ttlText) ? this.ttl.getLongValue() : 0L;
        long ttlValue = parsedTtl == null ? 0 : parsedTtl;
        if (ttlValue < 0) {
            MessageBox.warn(ShellI18nHelper.etcdv3TtlInvalid(), this.getWindow());
            this.ttl.requestFocus();
            return;
        }
        final long finalTtl = ttlValue;
        String text = this.keyData.getText();
        byte[] value = text == null ? new byte[0] : text.getBytes(StandardCharsets.UTF_8);
        StageManager.showMask(this.getWindow(), () -> {
            try {
                // 已存在的键不允许覆盖，避免误改线上数据
                if (this.client.get(key) != null) {
                    FXUtil.runWait(() -> {
                        MessageBox.warn(ShellI18nHelper.etcdv3KeyExists(key), this.getWindow());
                        this.keyPath.requestFocus();
                    });
                    return;
                }
                String leaseId = null;
                if (finalTtl > 0) {
                    ShellEtcdV3Lease lease = this.client.grantLease(finalTtl);
                    leaseId = lease.getId();
                }
                this.client.put(key, value, leaseId);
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
                this.keyData.setText(jsonStr);
                this.keyData.setUserData("text");
            } else if (text.contains("{") || text.contains("[") || "text".equals(this.keyData.getUserData())) {
                String jsonStr = JSONUtil.toPretty(text);
                this.keyData.setText(jsonStr);
                this.keyData.setUserData("json");
            }
        } catch (Exception ignore) {
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 键路径变化时刷新预览
        this.keyPath.addTextChangeListener((observable, oldValue, newValue) -> this.flushPreview());
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        this.client = this.getProp("client");
        String prefix = this.getProp("prefix");
        if (StringUtil.isNotBlank(prefix)) {
            this.parentPrefixBox.setVisible(true);
            this.parentPrefixBox.setManaged(true);
            this.parentPrefix.setText(prefix);
        } else {
            // 根上下文没有父目录，整块隐藏，避免仅隐藏文本框后标签残留重叠
            this.parentPrefixBox.setVisible(false);
            this.parentPrefixBox.setManaged(false);
        }
        this.flushPreview();
        this.keyPath.requestFocus();
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        super.onWindowShown(event);
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.etcdv3NewKeyTitle();
    }

    @Override
    public void destroy() {
        this.keyData.destroy();
        super.destroy();
    }
}