//package cn.oyzh.easyshell.db2.terminal.basic;
//
//import cn.oyzh.easyshell.db2.object.Db2Schema;
//import cn.oyzh.easyshell.db2.terminal.Db2TerminalCommandHandler;
//import cn.oyzh.easyshell.db2.terminal.Db2TerminalPane;
//import cn.oyzh.fx.terminal.command.TerminalCommand;
//import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
//
//import java.util.List;
//import java.util.stream.Collectors;
//
///**
// * Db2显示数据库命令处理器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class Db2ShowDatabasesTerminalCommandHandler extends Db2TerminalCommandHandler<TerminalCommand> {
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
//        return "databases;";
//    }
//
//    @Override
//    public TerminalExecuteResult execute(TerminalCommand command, Db2TerminalPane terminal) {
//        TerminalExecuteResult result = TerminalExecuteResult.ok();
//        try {
//            List<Db2Schema> schemas = terminal.getClient().selectSchemas();
//            String output = schemas.stream()
//                    .map(Db2Schema::getName)
//                    .collect(Collectors.joining(terminal.lineEndingText()));
//            result.setResult(output);
//        } catch (Exception ex) {
//            result.setException(ex);
//        }
//        return result;
//    }
//}
