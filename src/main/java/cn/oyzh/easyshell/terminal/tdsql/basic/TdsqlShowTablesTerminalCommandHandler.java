//package cn.oyzh.easyshell.terminal.tdsql.basic;
//
//import cn.oyzh.easyshell.terminal.tdsql.TdsqlTerminalCommandHandler;
//import cn.oyzh.easyshell.terminal.tdsql.TdsqlTerminalPane;
//import cn.oyzh.fx.terminal.command.TerminalCommand;
//import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
//
///**
// * tdsql显示表命令处理器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class TdsqlShowTablesTerminalCommandHandler extends TdsqlTerminalCommandHandler<TerminalCommand> {
//
//    @Override
//    protected TerminalCommand parseCommand(String line, String[] args) {
//        TerminalCommand terminalCommand = new TerminalCommand();
//        terminalCommand.setArgs(args);
//        terminalCommand.setCommand(line);
//        return terminalCommand;
//    }
//
//    @Override
//    protected boolean checkArgs(String[] args) throws RuntimeException {
//        return args != null && args.length == 2;
//    }
//
//    @Override
//    public String commandName() {
//        return "show";
//    }
//
//    @Override
//    public String commandSubName() {
//        return "tables;";
//    }
//
//    @Override
//    public TerminalExecuteResult execute(TerminalCommand command, TdsqlTerminalPane terminal) {
//        return terminal.eval("SHOW TABLES;");
//    }
//}
