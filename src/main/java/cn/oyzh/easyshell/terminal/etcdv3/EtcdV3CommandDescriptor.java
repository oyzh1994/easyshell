package cn.oyzh.easyshell.terminal.etcdv3;

/**
 * etcdv3 终端命令元数据
 *
 * @param name        命令名
 * @param usage       参数用法
 * @param description 命令说明
 * @author oyzh
 * @since 2026-12-25
 */
public record EtcdV3CommandDescriptor(String name, String usage, String description) {

}