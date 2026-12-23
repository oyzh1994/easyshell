//package cn.oyzh.easyshell.terminal.tidb.basic;
//
//import cn.oyzh.easyshell.tidb.object.TidbDatabase;
//import cn.oyzh.easyshell.terminal.tidb.TidbTerminalCommandHandler;
//import cn.oyzh.easyshell.terminal.tidb.TidbTerminalPane;
//import cn.oyzh.fx.db.util.DBTerminalUtil;
//import cn.oyzh.fx.terminal.command.TerminalCommand;
//import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
//
//import java.util.List;
//
///**
// * tidb切换数据库命令处理器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class TidbUseTerminalCommandHandler extends TidbTerminalCommandHandler<TerminalCommand> {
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
//    public TerminalExecuteResult execute(TerminalCommand command, TidbTerminalPane terminal) {
//        terminal.setDbName(DBTerminalUtil.fixArg(command.getArgs()[1]));
//        TerminalExecuteResult result = TerminalExecuteResult.ok();
//        List<TidbDatabase> databases = terminal.getClient().databases();
//        List<String> dbs = databases.stream()
//                .map(TidbDatabase::getName)
//                .toList();
//        if (dbs.contains(terminal.getDbName())) {
//            result.setResult("Database changed");
//        } else {
//            result.setResult("Database invalid");
//        }
//        return result;
//    }
//}
