//package cn.oyzh.easyshell.terminal.greatsql.basic;
//
//import cn.oyzh.easyshell.terminal.greatsql.GreatsqlTerminalCommandHandler;
//import cn.oyzh.easyshell.terminal.greatsql.GreatsqlTerminalPane;
//import cn.oyzh.fx.terminal.command.TerminalCommand;
//import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
//
///**
// * greatsql显示表命令处理器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class GreatsqlShowTablesTerminalCommandHandler extends GreatsqlTerminalCommandHandler<TerminalCommand> {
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
//    public TerminalExecuteResult execute(TerminalCommand command, GreatsqlTerminalPane terminal) {
//        return terminal.eval("SHOW TABLES;");
//    }
//}
