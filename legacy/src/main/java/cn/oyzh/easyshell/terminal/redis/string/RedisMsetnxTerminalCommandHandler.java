//package cn.oyzh.easyshell.terminal.redis.string;

// import cn.oyzh.easyshell.redis.ShellRedisKeyType;
// import cn.oyzh.easyshell.terminal.redis.RedisKeyTerminalCommandHandler;
// import cn.oyzh.fx.terminal.command.TerminalCommand;
// import redis.clients.jedis.Protocol;

// /**
//  * Redis MSETNX 命令处理器
//  *
//  * @author oyzh
//  * @since 2025-09-01
//  */

// public class RedisMsetnxTerminalCommandHandler extends RedisKeyTerminalCommandHandler<TerminalCommand> {

//     @Override
//     public Protocol.Command getCommandType() {
//         return Protocol.Command.MSETNX;
//     }

//     @Override
//     protected ShellRedisKeyType getKeyType() {
//         return ShellRedisKeyType.STRING;
//     }
// }
