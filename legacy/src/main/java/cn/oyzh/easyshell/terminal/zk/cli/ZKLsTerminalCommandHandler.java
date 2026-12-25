//package cn.oyzh.easyshell.terminal.zk.cli;

// import cn.oyzh.easyshell.terminal.zk.ZKTerminalPane;
// import cn.oyzh.i18n.I18nResourceBundle;
// import cn.oyzh.fx.terminal.command.TerminalCommand;
// import org.apache.zookeeper.cli.CliCommand;
// import org.apache.zookeeper.cli.LsCommand;

// /**
//  * zk ls 命令处理器
//  *
//  * @author oyzh
//  * @since 2025-09-04
//  */
// public class ZKLsTerminalCommandHandler extends ZKPathTerminalCommandHandler<TerminalCommand> {

//     /**
//      * cli命令
//      */
//     private final CliCommand cliCommand = new LsCommand();

//     @Override
//     public CliCommand cliCommand() {
//         return this.cliCommand;
//     }

//     @Override
//     public String commandName() {
//         return "ls";
//     }

//     @Override
//     public String commandArg() {
//         return "[-s] path";
//     }

//     @Override
//     public String commandDesc() {
//         return I18nResourceBundle.i18nString("base.iter", "base.child", "base.node");
//     }

//     @Override
//     public String commandHelp(ZKTerminalPane terminal) {
//         return super.commandHelp(terminal) +
//                 terminal.lineEndingText() + "-s stat";
//     }
// }
