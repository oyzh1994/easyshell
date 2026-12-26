package cn.oyzh.easyshell.fx.mqttv5;

import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * MQTT v5 消息流表格（最新消息置顶）
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttV5MessageTableView extends FXTableView<ShellMqttV5Message> {

    /**
     * 打开消息回调
     */
    private Consumer<ShellMqttV5Message> onOpen;

    /**
     * 设置打开消息回调
     *
     * @param onOpen 回调
     */
    public void setOnOpen(Consumer<ShellMqttV5Message> onOpen) {
        this.onOpen = onOpen;
    }

    /**
     * 获取选中消息
     *
     * @return 消息
     */
    public ShellMqttV5Message selectedMessage() {
        return this.getSelectedItem();
    }

    /**
     * 设置消息列表（升序历史转为最新置顶）
     *
     * @param messages 消息列表（按时间升序）
     */
    public void setMessagesDesc(List<ShellMqttV5Message> messages) {
        List<ShellMqttV5Message> list = messages == null ? new ArrayList<>() : new ArrayList<>(messages);
        Collections.reverse(list);
        this.getItems().setAll(list);
    }

    /**
     * 追加最新消息到顶部
     *
     * @param message 消息
     */
    public void addFirst(ShellMqttV5Message message) {
        if (message != null) {
            this.getItems().add(0, message);
        }
    }

    /**
     * 清空消息
     */
    public void clearMessages() {
        this.getItems().clear();
    }

    @Override
    public void initNode() {
        super.initNode();
        this.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        this.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2) {
                ShellMqttV5Message message = this.selectedMessage();
                if (message != null) {
                    if (this.onOpen != null) {
                        this.onOpen.accept(message);
                    } else {
                        ClipboardUtil.setStringAndTip(message.payloadText() == null ? "" : message.payloadText());
                    }
                }
            }
        });
        }
}