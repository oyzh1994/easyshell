package cn.oyzh.easyshell.trees.mqttv5;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.trees.mqttv5.messages.ShellMqttV5MessagesTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.server.ShellMqttV5ServerTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.subscriptions.ShellMqttV5SubscriptionsTreeItem;
import cn.oyzh.easyshell.trees.mqttv5.topics.ShellMqttV5TopicsTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItem;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeItemFilter;

/**
 * MQTT v5树节点过滤器
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5TreeItemFilter extends RichTreeItemFilter {

    @Override
    public boolean test(RichTreeItem<?> item) {
        if (item instanceof ShellMqttV5TreeItem<?> treeItem) {
            // 根节点与分类节点直接展示
            if (treeItem.isRootItem()
                    || treeItem instanceof ShellMqttV5SubscriptionsTreeItem
                    || treeItem instanceof ShellMqttV5TopicsTreeItem
                    || treeItem instanceof ShellMqttV5MessagesTreeItem
                    || treeItem instanceof ShellMqttV5ServerTreeItem) {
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