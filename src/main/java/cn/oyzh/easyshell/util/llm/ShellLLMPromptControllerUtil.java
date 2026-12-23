package cn.oyzh.easyshell.util.llm;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.llm.prompt.LLMPromptUtil;
import cn.oyzh.easyshell.store.llm.LLMPromptStore;
import cn.oyzh.fx.editor.incubator.control.MarkdownEditor;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.stage.Window;

/**
 * 提示词编辑界面工具。
 *
 * @author oyzh
 * @since 2026-11-21
 */
public final class ShellLLMPromptControllerUtil {

    /**
     * 构造ShellLLMPromptControllerUtil实例
     */
    private ShellLLMPromptControllerUtil() {
    }

    /**
     * 执行prepareEditor处理
     *
     * @param editor 参数
     */
    public static void prepareEditor(MarkdownEditor editor) {
        editor.setWrapText(true);
        editor.setHighlightCurrentParagraph(false);
        editor.setAutoPairEnabled(false);
    }

    /**
     * 校验
     *
     * @param name 名称
     * @param content 参数
     * @param store 参数
     * @param excludeUid excludeUid
     * @param owner 参数
     * @return 是否满足条件
     */
    public static boolean validate(ClearableTextField name,
                            MarkdownEditor content,
                            LLMPromptStore store,
                            String excludeUid,
                            Window owner) {
        if (!name.validate()) {
            return false;
        }
        String normalizedName = LLMPromptUtil.normalizeName(name.getTextTrim());
        if (LLMPromptUtil.exceedsNameLimit(normalizedName)) {
            MessageBox.warn(ShellI18nHelper.shellLlmPromptNameTooLong(), owner);
            return false;
        }
        if (store.nameExists(normalizedName, excludeUid)) {
            MessageBox.warn(ShellI18nHelper.shellLlmPromptNameDuplicate(), owner);
            return false;
        }
        String normalizedContent = LLMPromptUtil.normalizeContent(content.getTextTrim());
        if (StringUtil.isBlank(normalizedContent)) {
            MessageBox.warn(ShellI18nHelper.shellLlmPromptContentRequired(), owner);
            return false;
        }
        if (LLMPromptUtil.exceedsContentLimit(normalizedContent)) {
            MessageBox.warn(ShellI18nHelper.shellLlmPromptContentTooLong(), owner);
            return false;
        }
        return true;
    }
}
