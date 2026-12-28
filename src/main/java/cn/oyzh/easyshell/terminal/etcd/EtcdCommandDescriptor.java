package cn.oyzh.easyshell.terminal.etcd;

/**
 * etcd 终端命令元数据
 *
 * @param name        命令名
 * @param usage       参数用法
 * @param description 命令说明
 * @author oyzh
 * @since 2026-12-25
 */
public record EtcdCommandDescriptor(String name, String usage, String description) {

}