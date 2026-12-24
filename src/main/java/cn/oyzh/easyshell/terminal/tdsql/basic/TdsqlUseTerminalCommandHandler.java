//package cn.oyzh.easyshell.terminal.tdsql.basic;
//
//import cn.oyzh.easyshell.tdsql.object.TdsqlDatabase;
//import cn.oyzh.easyshell.terminal.tdsql.TdsqlTerminalCommandHandler;
//import cn.oyzh.easyshell.terminal.tdsql.TdsqlTerminalPane;
//import cn.oyzh.fx.db.util.DBTerminalUtil;
//import cn.oyzh.fx.terminal.command.TerminalCommand;
//import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
//
//import java.util.List;
//
///**
// * tdsql切换数据库命令处理器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class TdsqlUseTerminalCommandHandler extends TdsqlTerminalCommandHandler<TerminalCommand> {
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
//        return "use";
//    }
//
//    @Override
//    public String commandSubName() {
//        return "<db>;";
//    }
//
//    @Override
//    public TerminalExecuteResult execute(TerminalCommand command, TdsqlTerminalPane terminal) {
//        terminal.setDbName(DBTerminalUtil.fixArg(command.getArgs()[1]));
//        TerminalExecuteResult result = TerminalExecuteResult.ok();
//        List<TdsqlDatabase> databases = terminal.getClient().databases();
//        List<String> dbs = databases.stream()
//                .map(TdsqlDatabase::getName)
//                .toList();
//        if (dbs.contains(terminal.getDbName())) {
//            result.setResult("Database changed");
//        } else {
//            result.setResult("Database invalid");
//        }
//        return result;
//    }
//}
