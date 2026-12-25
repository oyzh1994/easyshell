//package cn.oyzh.easyshell.terminal.zk.cli;

// import cn.oyzh.easyshell.terminal.zk.ZKTerminalPane;
// import cn.oyzh.i18n.I18nResourceBundle;
// import cn.oyzh.fx.terminal.command.TerminalCommand;
// import org.apache.zookeeper.cli.CliCommand;
// import org.apache.zookeeper.cli.GetCommand;

// /**
//  * zk get 命令处理器
//  *
//  * @author oyzh
//  * @since 2025-09-04
//  */
// public class ZKGetTerminalCommandHandler extends ZKPathTerminalCommandHandler<TerminalCommand> {

//     /**
//      * cli命令
//      */
//     private final CliCommand cliCommand = new GetCommand();

//     @Override
//     public CliCommand cliCommand() {
//         return this.cliCommand;
//     }

//     @Override
//     public String commandName() {
//         return "get";
//     }

//     @Override
//     public String commandArg() {
//         return "[-s] path";
//     }

//     @Override
//     public String commandDesc() {
//         return I18nResourceBundle.i18nString("base.get", "base.data");
//     }

//     @Override
//     public String commandHelp(ZKTerminalPane terminal) {
//         return super.commandHelp(terminal) +
//                 terminal.lineEndingText() + "-s stat";
//     }
// }
