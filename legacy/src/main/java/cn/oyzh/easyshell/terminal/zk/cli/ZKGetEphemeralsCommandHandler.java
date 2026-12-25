//package cn.oyzh.easyshell.terminal.zk.cli;

// import cn.oyzh.i18n.I18nResourceBundle;
// import cn.oyzh.fx.terminal.command.TerminalCommand;
// import org.apache.zookeeper.cli.CliCommand;
// import org.apache.zookeeper.cli.GetEphemeralsCommand;

// /**
//  * zk getEphemerals 命令处理器
//  *
//  * @author oyzh
//  * @since 2025-09-04
//  */
// public class ZKGetEphemeralsCommandHandler extends ZKPathTerminalCommandHandler<TerminalCommand> {

//     /**
//      * cli命令
//      */
//     private final CliCommand cliCommand = new GetEphemeralsCommand();

//     @Override
//     public CliCommand cliCommand() {
//         return this.cliCommand;
//     }

//     @Override
//     public String commandName() {
//         return "getEphemerals";
//     }

//     @Override
//     public String commandArg() {
//         return "path";
//     }

//     @Override
//     public String commandDesc() {
//         return I18nResourceBundle.i18nString("base.get", "base.ephemerals", "base.node");
//     }

//     @Override
//     public String commandSupportedVersion() {
//         return "3.5.0";
//     }
// }
