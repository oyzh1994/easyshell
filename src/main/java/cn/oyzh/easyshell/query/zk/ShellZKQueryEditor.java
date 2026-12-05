package cn.oyzh.easyshell.query.zk;

import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.zk.ShellZKClient;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.plus.font.FontManager;
import javafx.scene.text.Font;

import java.util.Set;

/**
 * zk查询编辑器
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellZKQueryEditor extends ShellQueryEditor {

    /**
     * zk客户端
     */
    private ShellZKClient client;

    /**
     * 获取客户端
     *
     * @return 获取到的客户端
     */
    public ShellZKClient getClient() {
        return client;
    }

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellZKClient client) {
        this.client = client;
    }

    /**
     * 提示组件
     */
    private ShellZKQueryPromptPopup promptPopup;

    @Override
    protected ShellZKQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellZKQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public Set<String> getPrompts() {
        if (super.getPrompts() == null) {
            // 设置内容提示符
            Set<String> set = ShellZKQueryUtil.getKeywords();
            set.addAll(ShellZKQueryUtil.getParams());
            this.setPrompts(set);
        }
        return super.getPrompts();
    }

    @Override
    public void initNode() {
        super.initNode();
        this.promptPopup().setOnItemSelected(item -> this.promptPopup().autoComplete(this, item));
        this.setFormatType(EditorFormatType.RAW);
        this.setDialect(null);
    }
//
//    @Override
//    public Font getEditorFont() {
//        ShellSetting setting = ShellSettingStore.SETTING;
//        return FontManager.toFont(setting.editorFontConfig());
//    }
}
