package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.LLMApiType;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;

/**
 * LLM api类型下拉框
 *
 * @author oyzh
 * @since 2026-10-31
 */
public class LLMApiTypeComboBox extends FXComboBox<LLMApiType> {

    /**
     * 构造LLMApiTypeComboBox实例
     */
    public LLMApiTypeComboBox() {
        this.getItems().setAll(LLMApiType.values());
        this.getSelectionModel().select(LLMApiType.OPENAI);
    }

    /**
     * 获取Selected类型
     *
     * @return 获取到的Selected类型
     */
    public LLMApiType getSelectedType() {
        return this.getValue();
    }

    /**
     * 设置Api类型
     *
     * @param apiType api类型
     */
    public void setApiType(int apiType) {
        LLMApiType[] types = LLMApiType.values();
        if (apiType >= 0 && apiType < types.length) {
            this.getSelectionModel().select(types[apiType]);
        }
    }

}
