package cn.oyzh.easyshell.fx.mqtt;

import cn.oyzh.easyshell.dto.mqtt.ShellMqttMessage;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * MQTT 消息流表格（最新消息置顶）
 *
 * @author oyzh
 * @since 2026-12-26
 */
public class ShellMqttMessageTableView extends FXTableView<ShellMqttMessage> {

    /**
     * 打开消息回调
     */
    private Consumer<ShellMqttMessage> onOpen;

    /**
     * 设置打开消息回调
     *
     * @param onOpen 回调
     */
    public void setOnOpen(Consumer<ShellMqttMessage> onOpen) {
        this.onOpen = onOpen;
    }

    /**
     * 获取选中消息
     *
     * @return 消息
     */
    public ShellMqttMessage selectedMessage() {
        return this.getSelectedItem();
    }

    /**
     * 设置消息列表（升序历史转为最新置顶）
     *
     * @param messages 消息列表（按时间升序）
     */
    public void setMessagesDesc(List<ShellMqttMessage> messages) {
        List<ShellMqttMessage> list = messages == null ? new ArrayList<>() : new ArrayList<>(messages);
        Collections.reverse(list);
        this.getItems().setAll(list);
    }

    /**
     * 追加最新消息到顶部
     *
     * @param message 消息
     */
    public void addFirst(ShellMqttMessage message) {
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
                ShellMqttMessage message = this.selectedMessage();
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