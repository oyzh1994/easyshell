//package cn.oyzh.easyshell.terminal.zk.cli;

// import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
// import cn.oyzh.easyshell.terminal.zk.ZKTerminalPane;
// import cn.oyzh.i18n.I18nResourceBundle;
// import cn.oyzh.fx.terminal.command.TerminalCommand;
// import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
// import org.apache.zookeeper.cli.CliCommand;
// import org.apache.zookeeper.cli.SetAclCommand;

// /**
//  * zk setAcl 命令处理器
//  *
//  * @author oyzh
//  * @since 2025-09-04
//  */
// public class ZKSetAclTerminalCommandHandler extends ZKPathTerminalCommandHandler<TerminalCommand> {

//     /**
//      * cli命令
//      */
//     private final CliCommand cliCommand = new SetAclCommand();

//     @Override
//     public CliCommand cliCommand() {
//         return this.cliCommand;
//     }

//     @Override
//     public String commandName() {
//         return "setAcl";
//     }

//     @Override
//     public String commandArg() {
//         return "[-s] [-v version] path acl";
//     }

//     @Override
//     public String commandDesc() {
//         return I18nResourceBundle.i18nString("base.set", "base.acl");
//     }

//     @Override
//     public String commandHelp(ZKTerminalPane terminal) {
//         return super.commandHelp(terminal) +
//                 terminal.lineEndingText() + "-s stats" +
//                 terminal.lineEndingText() + "-v version";
//     }

//     @Override
//     public TerminalExecuteResult execute(TerminalCommand command, ZKTerminalPane terminal) {
//         if (terminal.getClient().isReadonly()) {
//             return TerminalExecuteResult.fail(new ShellReadonlyOperationException());
//         }
//         return super.execute(command, terminal);
//     }
// }
