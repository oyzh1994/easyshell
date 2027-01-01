package cn.oyzh.easyshell.terminal.memcached;

/**
 * memcached 终端命令元数据
 *
 * @param name        命令名
 * @param usage       参数用法
 * @param description 命令说明
 * @author oyzh
 * @since 2027-01-01
 */
public record MemcachedCommandDescriptor(String name, String usage, String description) {

}
