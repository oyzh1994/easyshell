package cn.oyzh.easyshell.trees.mqtt;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.mqtt.messages.ShellMqttMessagesTreeItem;
import cn.oyzh.easyshell.trees.mqtt.server.ShellMqttServerTreeItem;
import cn.oyzh.easyshell.trees.mqtt.subscriptions.ShellMqttSubscriptionsTreeItem;
import cn.oyzh.easyshell.trees.mqtt.topics.ShellMqttTopicsTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * MQTT树节点过滤器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttTreeItemFilter extends RichTreeItemFilter {

    @Override
    public boolean test(RichTreeItem<?> item) {
        if (item instanceof ShellMqttTreeItem<?> treeItem) {
            // 根节点与分类节点直接展示
            if (treeItem.isRootItem()
                    || treeItem instanceof ShellMqttSubscriptionsTreeItem
                    || treeItem instanceof ShellMqttTopicsTreeItem
                    || treeItem instanceof ShellMqttMessagesTreeItem
                    || treeItem instanceof ShellMqttServerTreeItem) {
                return true;
            }
            String kw = this.getKw();
            if (StringUtil.isEmpty(kw)) {
                return true;
            }
            String text = treeItem.filterText();
            TextUtil.MatchText matchText = TextUtil.findText(text, kw, null, this.isMatchCase(), this.isWholeWord(), false);
            return matchText != TextUtil.MatchText.NOT_FOUND;
        }
        return true;
    }
}