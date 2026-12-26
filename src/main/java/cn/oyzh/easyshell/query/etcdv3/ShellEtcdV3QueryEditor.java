package cn.oyzh.easyshell.query.etcdv3;

import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandRegistry;
import cn.oyzh.fx.editor.incubator.EditorFormatType;

import java.util.HashSet;
import java.util.Set;

/**
 * etcdv3查询编辑器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryEditor extends ShellQueryEditor {

    /**
     * etcdv3客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 提示组件
     */
    private ShellEtcdV3QueryPromptPopup promptPopup;

    /**
     * 获取etcdv3客户端
     *
     * @return etcdv3客户端
     */
    public ShellEtcdV3Client getClient() {
        return client;
    }

    /**
     * 设置etcdv3客户端
     *
     * @param client etcdv3客户端
     */
    public void setClient(ShellEtcdV3Client client) {
        this.client = client;
    }

    @Override
    protected ShellEtcdV3QueryPromptPopup promptPopup() {
        if (this.promptPopup == null) {
            this.promptPopup = new ShellEtcdV3QueryPromptPopup();
        }
        return this.promptPopup;
    }

    @Override
    public Set<String> getPrompts() {
        if (super.getPrompts() == null) {
            Set<String> set = new HashSet<>(EtcdV3CommandRegistry.commandNames());
            set.addAll(ShellEtcdV3QueryTokenAnalyzer.OPTIONS);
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