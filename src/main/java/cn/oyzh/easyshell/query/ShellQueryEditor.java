package cn.oyzh.easyshell.query;

import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.query.ShellQueryTargets;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.fx.db.query.DBQueryEditor;
import cn.oyzh.fx.editor.incubator.Editor;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import javafx.scene.text.Font;

import java.util.function.Supplier;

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
     * 补全索引激活入口，无查询页目标时使用
     */
    private Runnable indexActivator;

    /**
     * 补全索引就绪判断，无查询页目标时使用
     */
    private Supplier<Boolean> indexReady;

    /**
     * 激活补全索引
     * <p>
     * 只在首次补全时调用，已激活的作用域不会重复加载。
     */
    public void activateIndex() {
        if (this.target != null) {
            this.target.activateIndex();
        } else if (this.indexActivator != null) {
            this.indexActivator.run();
        }
    }

    /**
     * 绑定补全上下文（来源为树节点）
     * <p>
     * 视图、函数、事件等设计页直接用查询编辑器承载 SQL，但没有查询页目标，
     * 补全只拿得到关键字，表名等对象永远搜不到。设计页把所属库/模式树节点交给本方法，
     * 由 {@link ShellQueryTargets#of(Object)} 转成查询目标后补齐连接标识与作用域。
     *
     * @param source 库节点或模式节点
     */
    public void bindCompletion(Object source) {
        this.bindCompletion(ShellQueryTargets.of(source));
    }

    /**
     * 绑定补全上下文
     *
     * @param target 查询页目标
     */
    public void bindCompletion(ShellQueryTarget target) {
        if (target == null) {
            return;
        }
        Object infoId = target.infoId();
        this.connectId = infoId == null ? null : infoId.toString();
        this.scopeName = target.indexScope();
        this.target = target;
    }

    /**
     * 绑定补全上下文（直接给出索引激活入口）
     * <p>
     * 供树节点无法转成查询页目标的页面使用（如 H2 的设计页只有模式节点，
     * 而查询页目标按根节点构造），由调用方提供激活与就绪判断。
     *
     * @param connectId 连接标识
     * @param scopeName 补全索引作用域
     * @param activator 索引激活入口
     * @param ready     索引就绪判断
     */
    public void bindCompletion(String connectId, String scopeName, Runnable activator, Supplier<Boolean> ready) {
        this.connectId = connectId;
        this.scopeName = scopeName;
        this.indexActivator = activator;
        this.indexReady = ready;
    }

    /**
     * 补全索引是否已加载完成
     *
     * @return 索引是否就绪
     */
    public boolean isIndexReady() {
        if (this.target != null) {
            return this.target.isIndexReady();
        }
        return this.indexReady == null || Boolean.TRUE.equals(this.indexReady.get());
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
