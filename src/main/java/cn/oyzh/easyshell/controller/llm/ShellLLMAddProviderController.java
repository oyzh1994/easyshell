package cn.oyzh.easyshell.controller.llm;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.exception.ExceptionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.llm.LLMApiTypeComboBox;
import cn.oyzh.easyshell.fx.llm.LLMModelTextField;
import cn.oyzh.easyshell.fx.llm.LLMProviderTemplateTextField;
import cn.oyzh.easyshell.llm.LLMApiType;
import cn.oyzh.easyshell.llm.provider.LLMProvider;
import cn.oyzh.easyshell.llm.provider.LLMProviderFetchUtil;
import cn.oyzh.easyshell.store.llm.LLMProviderStore;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.gui.text.field.PasswordTextField;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controller.StageController;
import cn.oyzh.fx.plus.controls.button.FXButton;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.FXStageStyle;
import cn.oyzh.fx.plus.window.StageAttribute;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;
import javafx.stage.Modality;
import javafx.stage.WindowEvent;

import java.util.List;

/**
 * Add LLM provider.
 *
 * @author oyzh
 * @since 2026-10-31
 */
@StageAttribute(
        stageStyle = FXStageStyle.EXTENDED,
        modality = Modality.APPLICATION_MODAL,
        value = FXConst.FXML_PATH + "llm/shellLLMAddProvider.fxml"
)
/**
 * LLM Add Provider 控制器。
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class ShellLLMAddProviderController extends StageController {

    @FXML
    private LLMProviderTemplateTextField template;

    @FXML
    private ClearableTextField name;

    @FXML
    private ClearableTextField baseUrl;

    @FXML
    private PasswordTextField sk;

    @FXML
    private LLMApiTypeComboBox apiType;

    @FXML
    private LLMModelTextField model;

    @FXML
    private FXButton fetchModelButton;

    private final LLMProviderStore providerStore = LLMProviderStore.INSTANCE;

    /**
     * 执行fetchModels处理
     */
    @FXML
    private void fetchModels() {
        if (!this.baseUrl.validate()) {
            return;
        }
        LLMApiType type = this.apiType.getSelectedType();
        if (type == null) {
            return;
        }
        this.fetchModelButton.disable();
        LLMProviderFetchUtil.fetch(
                this.baseUrl.getTextTrim(),
                this.sk.getPassword(),
                type,
                this::applyFetchedModels,
                this::showFetchModelsFailure,
                () -> this.fetchModelButton.enable()
        );
    }

    /**
     * 应用FetchedModels
     *
     * @param models 参数
     */
    private void applyFetchedModels(List<String> models) {
        if (CollectionUtil.isEmpty(models)) {
            MessageBox.warn(I18nResourceBundle.i18nStringWithDefault("shell.llm.fetchModelsEmpty", "No models found"), this.getWindow());
            return;
        }
        this.model.setModels(models);
        this.model.requestFocus();
        MessageBox.okToast(I18nResourceBundle.i18nStringWithDefault("shell.llm.fetchModelsSuccess", "Model list updated"), this.getWindow());
    }

    /**
     * 执行showFetchModelsFailure处理
     *
     * @param ex 异常
     */
    private void showFetchModelsFailure(Exception ex) {
        String message = I18nResourceBundle.i18nStringWithDefault("shell.llm.fetchModelsFail", "Failed to fetch models");
        String detail = ExceptionUtil.getMessage(ex);
        if (StringUtil.isNotBlank(detail)) {
            message += ": " + detail;
        }
        MessageBox.warn(message, this.getWindow());
    }

    /**
     * 添加
     */
    @FXML
    private void add() {
        if (!this.name.validate() || !this.baseUrl.validate() || !this.apiType.validate() || !this.model.validate()) {
            return;
        }
        LLMApiType type = this.apiType.getSelectedType();
        if (type == null) {
            return;
        }
        if (type != LLMApiType.OLLAMA && !this.sk.validate()) {
            return;
        }
        try {
            String name = this.name.getTextTrim();
            String baseUrl = this.baseUrl.getTextTrim();
            String sk = this.sk.getPassword();
            List<String> models = this.model.getModelsForSave();
            LLMProvider provider = new LLMProvider();
            provider.setName(name);
            provider.setBaseUrl(baseUrl);
            provider.setSk(sk);
            provider.setApiType(type.ordinal());
            provider.setModels(models);
            provider.setDefaultModel(this.model.getEffectiveDefaultModel());
            if (this.providerStore.insert(provider)) {
                this.setProp("provider", provider);
                MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                this.closeWindow();
            } else {
                MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void onWindowShown(WindowEvent event) {
        super.onWindowShown(event);
        this.stage.switchOnTab();
        this.stage.hideOnEscape();
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.template.selectedItemChanged(template -> {
            if (template != null) {
                this.baseUrl.setText(template.getBaseUrl());
                this.apiType.getSelectionModel().select(template.getApiType());
            }
        });
    }

    @Override
    public String getViewTitle() {
        return I18nHelper.addProvider();
    }
}
