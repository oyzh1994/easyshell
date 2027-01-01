package cn.oyzh.easyshell.query.dragonfly;

import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.dragonfly.ShellDragonflyClient;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.plus.font.FontManager;
import javafx.scene.text.Font;

import java.util.Set;

/**
 * dragonfly查询编辑器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryEditor extends ShellQueryEditor {

    /**
     * db索引
     */
    private int dbIndex;

    /**
     * dragonfly客户端
     */
    private ShellDragonflyClient client;

    /**
     * 获取dragonfly客户端
     *
     * @return dragonfly客户端
     */
    public ShellDragonflyClient getClient() {
        return client;
    }

    /**
     * 设置dragonfly客户端
     *
     * @param client dragonfly客户端
     */
    public void setClient(ShellDragonflyClient client) {
        this.client = client;
    }

    /**
     * 获取db索引
     *
     * @return db索引
     */
    public int getDbIndex() {
        return dbIndex;
    }

    /**
     * 设置db索引
     *
     * @param dbIndex db索引
     */
    public void setDbIndex(int dbIndex) {
        this.dbIndex = dbIndex;
    }

    /**
     * 提示组件
     */
    private ShellDragonflyQueryPromptPopup promptPopup;

    @Override
    protected ShellDragonflyQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellDragonflyQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public Set<String> getPrompts() {
        if (super.getPrompts() == null) {
            // 设置内容提示符
            Set<String> set = ShellDragonflyQueryUtil.getKeywords();
            set.addAll(ShellDragonflyQueryUtil.getParams());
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

//    @Override
//    public Font getEditorFont() {
//        ShellSetting setting = ShellSettingStore.SETTING;
//        return FontManager.toFont(setting.editorFontConfig());
//    }
}
