package cn.oyzh.easyshell.query;

import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import javafx.scene.text.Font;

/**
 * 查询编辑器
 *
 * @author oyzh
 * @since 2025/01/21
 */
public abstract class ShellQueryEditor extends DBQueryEditor {

    /**
     * 运行回调
     */
    private Runnable runCallback;

    /**
     * 设置运行回调
     *
     * @param runCallback 运行回调
     */
    public void setRunCallback(Runnable runCallback) {
        this.runCallback = runCallback;
    }

    /**
     * 运行
     */
    protected void run() {
        if (this.runCallback != null) {
            this.runCallback.run();
        }
    }

    @Override
    public Font getEditorFont() {
        ShellSetting setting = ShellSettingStore.SETTING;
        return FontManager.toFont(setting.editorFontConfig());
    }
}
