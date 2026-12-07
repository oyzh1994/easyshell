package cn.oyzh.easyshell.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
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
     * 连接标识（连接对象id），补全索引用它区分连接
     */
    private String connectId;

    /**
     * 作用域名称（库名称或模式名称）
     */
    private String scopeName;

    /**
     * 查询页目标，仅用于延迟激活补全索引
     */
    private ShellQueryTarget target;

    /**
     * 获取连接标识
     *
     * @return 连接标识
     */
    public String connectId() {
        return this.connectId;
    }

    /**
     * 设置连接标识
     *
     * @param connectId 连接标识
     */
    public void setConnectId(String connectId) {
        this.connectId = connectId;
    }

    /**
     * 获取作用域名称
     *
     * @return 作用域名称
     */
    public String scopeName() {
        return this.scopeName;
    }

    /**
     * 设置作用域名称
     *
     * @param scopeName 作用域名称
     */
    public void setScopeName(String scopeName) {
        this.scopeName = scopeName;
    }

    /**
     * 获取查询页目标
     *
     * @return 查询页目标
     */
    public ShellQueryTarget target() {
        return this.target;
    }

    /**
     * 设置查询页目标
     *
     * @param target 查询页目标
     */
    public void setTarget(ShellQueryTarget target) {
        this.target = target;
    }

    /**
     * 激活补全索引
     * <p>
     * 只在首次补全时调用，已激活的作用域不会重复加载。
     */
    public void activateIndex() {
        if (this.target != null) {
            this.target.activateIndex();
        }
    }

    /**
     * 补全索引是否已加载完成
     *
     * @return 索引是否就绪
     */
    public boolean isIndexReady() {
        return this.target == null || this.target.isIndexReady();
    }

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
