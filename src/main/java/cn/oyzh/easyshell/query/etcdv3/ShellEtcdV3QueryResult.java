package cn.oyzh.easyshell.query.etcdv3;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandExecutor;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandResult;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandTokenizer;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3查询结果
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryResult {

    /**
     * 查询内容
     */
    private String content;

    /**
     * 输出内容
     */
    private String output;

    /**
     * 消息
     */
    private String message;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 耗时（毫秒）
     */
    private long costMs;

    /**
     * 各命令行执行结果
     */
    private List<EtcdV3CommandResult> commands = new ArrayList<>();

    /**
     * 执行查询
     *
     * @param client  etcdv3客户端
     * @param content 查询内容
     * @return 查询结果
     */
    public static ShellEtcdV3QueryResult execute(ShellEtcdV3Client client, String content) {
        ShellEtcdV3QueryResult result = new ShellEtcdV3QueryResult();
        result.content = content;
        long start = System.nanoTime();
        StringBuilder output = new StringBuilder();
        EtcdV3CommandExecutor executor = new EtcdV3CommandExecutor();
        int lineNo = 0;
        try {
            if (content != null) {
                String[] lines = content.split("\\r?\\n");
                for (int i = 0; i < lines.length; i++) {
                    lineNo = i + 1;
                    String line = lines[i].trim();
                    if (line.isEmpty() || line.startsWith("#")) {
                        continue;
                    }
                    List<String> args = EtcdV3CommandTokenizer.tokenize(line);
                    if (CollectionUtil.isEmpty(args)) {
                        continue;
                    }
                    output.append("etcdv3> ").append(line).append('\n');
                    EtcdV3CommandResult commandResult = executor.executeResult(client, args);
                    result.commands.add(commandResult);
                    String commandOutput = commandResult.getOutput();
                    if (commandOutput != null && !commandOutput.isEmpty()) {
                        output.append(commandOutput).append('\n');
                    }
                    output.append('\n');
                }
            }
            result.success = true;
            result.message = output.length() == 0 ? "Empty query" : "OK";
        } catch (Exception ex) {
            result.success = false;
            String errMsg = ex.getMessage();
            result.message = "Line " + lineNo + ": " + (errMsg == null ? ex.getClass().getSimpleName() : errMsg);
        } finally {
            result.costMs = (System.nanoTime() - start) / 1_000_000L;
            result.output = output.toString().trim();
        }
        return result;
    }

    /**
     * 获取查询内容
     *
     * @return 查询内容
     */
    public String getContent() {
        return content;
    }

    /**
     * 获取输出内容
     *
     * @return 输出内容
     */
    public String getOutput() {
        return output;
    }

    /**
     * 获取消息
     *
     * @return 消息
     */
    public String getMessage() {
        return message;
    }

    /**
     * 是否成功
     *
     * @return 结果
     */
    public boolean isSuccess() {
        return success;
    }

    /**
     * 获取耗时（毫秒）
     *
     * @return 耗时
     */
    public long getCostMs() {
        return costMs;
    }

    /**
     * 获取各命令行执行结果
     *
     * @return 命令行执行结果列表
     */
    public List<EtcdV3CommandResult> getCommands() {
        return commands;
    }

    /**
     * 设置各命令行执行结果
     *
     * @param commands 命令行执行结果列表
     */
    public void setCommands(List<EtcdV3CommandResult> commands) {
        this.commands = commands == null ? new ArrayList<>() : commands;
    }
}