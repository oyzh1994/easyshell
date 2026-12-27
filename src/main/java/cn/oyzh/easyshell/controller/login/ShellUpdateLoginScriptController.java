package cn.oyzh.easyshell.controller.login;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.text.field.HighlightTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.regex.Pattern;

/**
 * 修改登录脚本业务
 *
 * @author oyzh
 * @since 2026-12-21
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "login/shellUpdateLoginScript.fxml"
)
/**
 * Update Login Script 控制器。
 *
 * @author oyzh
 * @since 2026-12-22
 */
public class ShellUpdateLoginScriptController extends StageController {

    /**
     * 匹配特征
     */
    @FXML
    private HighlightTextField pattern;

    /**
     * 发送内容
     */
    @FXML
    private FXTextArea content;

    /**
     * 发送后回车
     */
    @FXML
    private FXToggleSwitch sendEnter;

    /**
     * 登录脚本
     */
    private ShellLoginScript script;

    /**
     * 修改登录脚本
     */
    @FXML
    private void update() {
        if (!this.validatePattern()) {
            return;
        }
        try {
            this.script.setPattern(this.pattern.getText());
            this.script.setRegex(this.pattern.isRegex());
            this.script.setMatchCase(this.pattern.isMatchCase());
            this.script.setWholeWord(this.pattern.isWholeWord());
            this.script.setContent(this.content.getText());
            this.script.setSendEnter(this.sendEnter.isSelected());
            this.setProp("loginScript", this.script);
            this.closeWindow();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 校验正则表达式
     *
     * @return 是否有效
     */
    private boolean validatePattern() {
        if (!this.pattern.isRegex()) {
            return true;
        }
        String text = this.pattern.getText();
        if (StringUtil.isBlank(text)) {
            return true;
        }
        try {
            Pattern.compile(text);
            return true;
        } catch (Exception ex) {
            MessageBox.warn(ShellI18nHelper.loginScriptInvalidRegex(), this.getWindow());
            return false;
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.script = this.getProp("loginScript");
        this.pattern.setText(this.script.getPattern());
        this.pattern.setRegex(this.script.isRegex());
        this.pattern.setMatchCase(this.script.isMatchCase());
        this.pattern.setWholeWord(this.script.isWholeWord());
        this.content.setText(this.script.getContent());
        this.sendEnter.setSelected(this.script.isSendEnter());
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    public String getViewTitle() {
        return ShellI18nHelper.updateLoginScript();
    }
}
