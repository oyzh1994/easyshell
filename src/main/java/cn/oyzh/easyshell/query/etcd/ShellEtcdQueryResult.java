package cn.oyzh.easyshell.query.etcd;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandExecutor;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandResult;
import cn.oyzh.easyshell.terminal.etcd.EtcdCommandTokenizer;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd查询结果
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryResult {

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
    private List<EtcdCommandResult> commands = new ArrayList<>();

    /**
     * 执行查询
     *
     * @param client  etcd客户端
     * @param content 查询内容
     * @return 查询结果
     */
    public static ShellEtcdQueryResult execute(ShellEtcdClient client, String content) {
        ShellEtcdQueryResult result = new ShellEtcdQueryResult();
        result.content = content;
        long start = System.nanoTime();
        StringBuilder output = new StringBuilder();
        EtcdCommandExecutor executor = new EtcdCommandExecutor();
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
                    List<String> args = EtcdCommandTokenizer.tokenize(line);
                    if (CollectionUtil.isEmpty(args)) {
                        continue;
                    }
                    output.append("etcd> ").append(line).append('\n');
                    EtcdCommandResult commandResult = executor.executeResult(client, args);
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
    public List<EtcdCommandResult> getCommands() {
        return commands;
    }

    /**
     * 设置各命令行执行结果
     *
     * @param commands 命令行执行结果列表
     */
    public void setCommands(List<EtcdCommandResult> commands) {
        this.commands = commands == null ? new ArrayList<>() : commands;
    }
}