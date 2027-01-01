package cn.oyzh.easyshell.query.memcached;

import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandRegistry;
import cn.oyzh.fx.editor.incubator.EditorFormatType;

import java.util.HashSet;
import java.util.Set;

/**
 * memcached查询编辑器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryEditor extends ShellQueryEditor {

    /**
     * memcached客户端
     */
    private ShellMemcachedClient client;

    /**
     * 提示组件
     */
    private ShellMemcachedQueryPromptPopup promptPopup;

    /**
     * 获取memcached客户端
     *
     * @return memcached客户端
     */
    public ShellMemcachedClient getClient() {
        return client;
    }

    /**
     * 设置memcached客户端
     *
     * @param client memcached客户端
     */
    public void setClient(ShellMemcachedClient client) {
        this.client = client;
    }

    @Override
    protected ShellMemcachedQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellMemcachedQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public Set<String> getPrompts() {
        if (super.getPrompts() == null) {
            Set<String> set = new HashSet<>(MemcachedCommandRegistry.commandNames());
            set.addAll(ShellMemcachedQueryTokenAnalyzer.OPTIONS);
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
}