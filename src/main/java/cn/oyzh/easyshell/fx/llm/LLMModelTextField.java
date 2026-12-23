package cn.oyzh.easyshell.fx.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Searchable LLM model selector.
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class LLMModelTextField extends SelectTextFiled<String> {

    private List<String> models = List.of();

    @Override
    protected boolean onTextChanged(String newValue) {
        if (!super.onTextChanged(newValue)) {
            return false;
        }
        this.applyFilter(newValue);
        return true;
    }

    /**
     * Set the complete model list while preserving the current selection when possible.
     *
     * @param models model names
     */
    public void setModels(List<String> models) {
        String current = this.getSelectedModel();
        this.setModels(models, current != null && this.containsModel(models, current) ? current : null);
    }

    /**
     * 判断模型列表中是否包含指定模型
     *
     * @param models 模型列表
     * @param model  模型
     * @return 是否包含
     */
    private boolean containsModel(List<String> models, String model) {
        if (models == null || StringUtil.isBlank(model)) {
            return false;
        }
        for (String item : models) {
            if (item != null && item.trim().equals(model.trim())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Set the complete model list and select one model as the default.
     *
     * @param models        model names
     * @param selectedModel preferred default model
     */
    public void setModels(List<String> models, String selectedModel) {
        Set<String> uniqueModels = new LinkedHashSet<>();
        if (models != null) {
            for (String model : models) {
                if (StringUtil.isNotBlank(model)) {
                    uniqueModels.add(model.trim());
                }
            }
        }
        this.models = List.copyOf(uniqueModels);
        this.setItemList(this.models);
        // 手动输入的模型不在列表中也必须保留，避免编辑供应商时默认模型被清空或替换成首个模型
        String text = StringUtil.isNotBlank(selectedModel)
                ? selectedModel.trim()
                : this.models.isEmpty() ? "" : this.models.getFirst();
        if (!Objects.equals(this.getText(), text)) {
            this.skin().setTexting();
            this.setText(text);
        }
    }

    /**
     * Returns the complete model list, independent of the currently visible selection.
     *
     * @return model names
     */
    public List<String> getModels() {
        return this.models;
    }

    /**
     * Returns the text currently selected by the user.
     *
     * @return selected model, or {@code null}
     */
    public String getSelectedModel() {
        String selected = this.getTextTrim();
        return StringUtil.isBlank(selected) ? null : selected;
    }

    /**
     * 获取待保存的模型列表：已加载模型列表加上手动输入的模型
     *
     * @return 模型列表
     */
    public List<String> getModelsForSave() {
        String selected = this.getSelectedModel();
        if (selected == null || this.models.contains(selected)) {
            return this.models;
        }
        List<String> merged = new ArrayList<>(this.models);
        merged.add(selected);
        return List.copyOf(merged);
    }

    /**
     * Returns the effective default model: manually entered or selected model first, otherwise the first loaded model.
     *
     * @return effective default model, or {@code null}
     */
    public String getEffectiveDefaultModel() {
        String selected = this.getSelectedModel();
        if (selected != null) {
            return selected;
        }
        return this.models.isEmpty() ? null : this.models.getFirst();
    }

    /**
     * 应用Filter
     *
     * @param searchText search文本
     */
    private void applyFilter(String searchText) {
        String keyword = searchText == null ? "" : searchText.trim();
        boolean showAllModels = this.models.contains(keyword);
        List<String> filtered = new ArrayList<>();
        for (String model : this.models) {
            if (keyword.isEmpty() || showAllModels || StringUtil.containsIgnoreCase(model, keyword)) {
                filtered.add(model);
            }
        }
        this.setItemList(filtered);
        if (filtered.isEmpty()) {
            this.skin().hidePopup();
        } else {
            this.skin().showPopup();
        }
    }
}
