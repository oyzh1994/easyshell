package cn.oyzh.easyshell.controller.memcached.node;

import cn.oyzh.common.Const;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.thread.RenderService;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.Date;

/**
 * memcached TTL设置业务（对齐redis的TTL设置交互：-1永不过期，0立即过期/删除键，大于0设置过期时间）
 *
 * @author oyzh
 * @since 2027-01-01
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "memcached/node/shellMemcachedKeyTTL.fxml"
)
public class ShellMemcachedKeyTTLController extends StageController {

    /**
     * 当前窗口显示时间
     */
    private Long showTime;

    /**
     * ttl
     */
    @FXML
    private NumberTextField ttl;

    /**
     * 到期预览
     */
    @FXML
    private FXLabel expirePreview;

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 键
     */
    private String key;

    /**
     * 打开窗口时的TTL（用于重置）
     */
    private Long originalTtl;

    /**
     * 设置TTL
     */
    @FXML
    private void ttlSetting() {
        Number ttlNumber = this.ttl.getValue();
        if (ttlNumber == null) {
            MessageBox.warn(ShellI18nHelper.memcachedTtlInvalid(), this.getWindow());
            return;
        }
        long ttlValue = ttlNumber.longValue();
        if (ttlValue < -1) {
            MessageBox.warn(ShellI18nHelper.memcachedTtlInvalid(), this.getWindow());
            return;
        }
        if (this.client.getShellConnect().isReadonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        // 0表示立刻过期（删除键），与redis语义保持一致
        if (ttlValue == 0 && !MessageBox.confirm(ShellI18nHelper.memcachedTtlExpireConfirm(), this.getWindow())) {
            return;
        }
        RenderService.submit(() -> {
            try {
                boolean deleted = false;
                if (ttlValue == 0) {
                    // 立即过期：删除键
                    deleted = this.client.delete(this.key);
                    if (!deleted) {
                        throw new ShellException(ShellI18nHelper.memcachedKeyNotFound(this.key));
                    }
                } else if (ttlValue == -1) {
                    // 永不过期
                    boolean touched = this.client.touch(this.key, 0);
                    if (!touched) {
                        throw new ShellException(ShellI18nHelper.memcachedKeyNotFound(this.key));
                    }
                } else {
                    // 设置新的过期时间
                    if (ttlValue > Integer.MAX_VALUE) {
                        throw new ShellException(ShellI18nHelper.memcachedTtlInvalid());
                    }
                    boolean touched = this.client.touch(this.key, (int) ttlValue);
                    if (!touched) {
                        throw new ShellException(ShellI18nHelper.memcachedKeyNotFound(this.key));
                    }
                }
                boolean finalDeleted = deleted;
                FXUtil.runWait(() -> {
                    this.setProp("ttl", finalDeleted ? 0 : (int) ttlValue);
                    MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                    this.closeWindow();
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 永不过期
     */
    @FXML
    private void persistKey() {
        this.ttl.setValue(-1L);
    }

    /**
     * 过期时间设为1天
     */
    @FXML
    private void expireAt1D() {
        this.ttl.setValue(24 * 3600);
    }

    /**
     * 过期时间设为1小时
     */
    @FXML
    private void expireAt1H() {
        this.ttl.setValue(3600);
    }

    /**
     * 过期时间设为1分钟
     */
    @FXML
    private void expireAt1M() {
        this.ttl.setValue(60);
    }

    /**
     * 过期时间追加1分钟
     */
    @FXML
    private void appendWith1M() {
        long ttl = this.ttl.getLongValue();
        if (ttl <= -1) {
            this.expireAt1M();
        } else {
            this.ttl.setValue(ttl + 60);
        }
    }

    /**
     * 过期时间追加1小时
     */
    @FXML
    private void appendWith1H() {
        long ttl = this.ttl.getLongValue();
        if (ttl <= -1) {
            this.expireAt1H();
        } else {
            this.ttl.setValue(ttl + 3600);
        }
    }

    /**
     * 过期时间追加1天
     */
    @FXML
    private void appendWith1D() {
        long ttl = this.ttl.getLongValue();
        if (ttl <= -1) {
            this.expireAt1D();
        } else {
            this.ttl.setValue(ttl + 24 * 3600);
        }
    }

    /**
     * 重置TTL为打开窗口时的值
     */
    @FXML
    private void resetTTL() {
        this.ttl.setValue(this.originalTtl == null ? -1L : this.originalTtl);
    }

    @Override
    protected void bindListeners() {
        this.ttl.addTextChangeListener((observable, oldValue, newValue) -> {
            long ttl = this.ttl.getLongValue();
            if (ttl <= -1) {
                this.expirePreview.text(I18nHelper.neverExpire());
            } else if (ttl == 0) {
                this.expirePreview.text("—");
            } else {
                this.expirePreview.text(Const.DATE_TIME_FORMAT.format(new Date(this.showTime + ttl * 1000)));
            }
        });
        super.bindListeners();
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.showTime = System.currentTimeMillis();
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
        this.client = this.getProp("client");
        this.key = this.getProp("key");
        Long ttl = this.getProp("ttl");
        this.originalTtl = ttl;
        if (ttl == null || ttl <= -1) {
            this.ttl.setValue(-1);
            this.expirePreview.text(I18nHelper.neverExpire());
        } else {
            this.ttl.setValue(ttl);
            this.expirePreview.text(Const.DATE_TIME_FORMAT.format(new Date(System.currentTimeMillis() + ttl * 1000)));
        }
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.memcachedKeyTtlUpdateTitle();
    }
}
