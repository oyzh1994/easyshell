//package cn.oyzh.easyshell.terminal.redis.geo;

// import cn.oyzh.easyshell.redis.ShellRedisKeyType;
// import cn.oyzh.easyshell.terminal.redis.RedisKeyTerminalCommandHandler;
// import cn.oyzh.fx.terminal.command.TerminalCommand;
// import redis.clients.jedis.Protocol;

// /**
//  * Redis GEODIST 命令处理器
//  *
//  * @author oyzh
//  * @since 2025-09-01
//  */

// public class RedisGeodistTerminalCommandHandler extends RedisKeyTerminalCommandHandler<TerminalCommand> {

//     @Override
//     protected ShellRedisKeyType getKeyType() {
//         return ShellRedisKeyType.ZSET;
//     }

//     @Override
//     public Protocol.Command getCommandType() {
//         return Protocol.Command.GEODIST;
//     }
// }
