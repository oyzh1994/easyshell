//package cn.oyzh.easyshell.terminal.polardb.basic;
//
//import cn.oyzh.easyshell.terminal.polardb.PolardbTerminalCommandHandler;
//import cn.oyzh.easyshell.terminal.polardb.PolardbTerminalPane;
//import cn.oyzh.fx.terminal.command.TerminalCommand;
//import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
//
///**
// * PolarDB显示表命令处理器
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class PolardbShowTablesTerminalCommandHandler extends PolardbTerminalCommandHandler<TerminalCommand> {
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
//    public TerminalExecuteResult execute(TerminalCommand command, PolardbTerminalPane terminal) {
//        return terminal.eval("SHOW TABLES;");
//    }
//}
