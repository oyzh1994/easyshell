package cn.oyzh.easyshell.query.kvrocks;

import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.editor.incubator.EditorFormatType;
import cn.oyzh.fx.plus.font.FontManager;
import javafx.scene.text.Font;

import java.util.Set;

/**
 * redis查询编辑器
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksQueryEditor extends ShellQueryEditor {

    /**
     * db索引
     */
    private int dbIndex;

    /**
     * redis客户端
     */
    private ShellKVRocksClient client;

    /**
     * 获取redis客户端
     *
     * @return redis客户端
     */
    public ShellKVRocksClient getClient() {
        return client;
    }

    /**
     * 设置redis客户端
     *
     * @param client redis客户端
     */
    public void setClient(ShellKVRocksClient client) {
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
    private ShellKVRocksQueryPromptPopup promptPopup;

    @Override
    protected ShellKVRocksQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellKVRocksQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public Set<String> getPrompts() {
        if (super.getPrompts() == null) {
            // 设置内容提示符
            Set<String> set = ShellKVRocksQueryUtil.getKeywords();
            set.addAll(ShellKVRocksQueryUtil.getParams());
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
