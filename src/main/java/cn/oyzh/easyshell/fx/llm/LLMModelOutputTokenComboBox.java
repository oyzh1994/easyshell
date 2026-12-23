package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.easyshell.llm.model.LLMModelOutputTokenUtil;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import javafx.scene.control.ListCell;

/**
 * 自定义模型输出Token选择框。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class LLMModelOutputTokenComboBox extends FXComboBox<Integer> {

    /**
     * 构造LLMModelOutputTokenComboBox实例
     */
    public LLMModelOutputTokenComboBox() {
        this.setCellFactory(list -> new OutputTokenCell());
        this.setButtonCell(new OutputTokenCell());
        this.getItems().setAll(LLMModelOutputTokenUtil.OPTIONS);
        this.setTokens(LLMModelOutputTokenUtil.DEFAULT_TOKENS);
    }

    /**
     * 获取SelectedTokens
     *
     * @return 获取到的SelectedTokens
     */
    public int getSelectedTokens() {
        Integer value = this.getValue();
        return value == null ? LLMModelOutputTokenUtil.DEFAULT_TOKENS : value;
    }

    /**
     * 设置Tokens
     *
     * @param tokens 参数
     */
    public void setTokens(int tokens) {
        int normalized = LLMModelOutputTokenUtil.normalize(tokens);
        this.getSelectionModel().select(normalized);
        this.setValue(normalized);
    }

    private static final class OutputTokenCell extends ListCell<Integer> {

        @Override
        protected void updateItem(Integer item, boolean empty) {
            super.updateItem(item, empty);
            this.setText(empty || item == null
                    ? null : LLMModelOutputTokenUtil.label(item));
        }
    }
}
