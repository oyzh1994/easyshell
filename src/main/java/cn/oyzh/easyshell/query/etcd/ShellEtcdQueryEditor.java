package cn.oyzh.easyshell.query.etcd;

import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandRegistry;
import cn.oyzh.fx.editor.incubator.EditorFormatType;

import java.util.HashSet;
import java.util.Set;

/**
 * etcd查询编辑器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryEditor extends ShellQueryEditor {

    /**
     * etcd客户端
     */
    private ShellEtcdClient client;

    /**
     * 提示组件
     */
    private ShellEtcdQueryPromptPopup promptPopup;

    /**
     * 获取etcd客户端
     *
     * @return etcd客户端
     */
    public ShellEtcdClient getClient() {
        return client;
    }

    /**
     * 设置etcd客户端
     *
     * @param client etcd客户端
     */
    public void setClient(ShellEtcdClient client) {
        this.client = client;
    }

    @Override
    protected ShellEtcdQueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellEtcdQueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public Set<String> getPrompts() {
        if (super.getPrompts() == null) {
            Set<String> set = new HashSet<>(EtcdCommandRegistry.commandNames());
            set.addAll(ShellEtcdQueryTokenAnalyzer.OPTIONS);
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