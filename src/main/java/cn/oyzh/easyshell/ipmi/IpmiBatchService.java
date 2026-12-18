package cn.oyzh.easyshell.ipmi;

import cn.oyzh.easyshell.domain.ShellConnect;
import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.client.SensorStatus;
import org.metricshub.ipmi.core.coding.commands.chassis.PowerCommand;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * IPMI 多主机批量操作服务：为每台目标主机建立独立会话执行刷新或电源操作，返回逐台结果。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public final class IpmiBatchService {

    /**
     * 批量操作分组标识：未分组连接
     */
    public static final String GROUP_UNGROUPED = "__ungrouped__";

    /**
     * 默认操作超时（毫秒）
     */
    private static final int DEFAULT_TIMEOUT_MS = 8000;

    /**
     * 私有构造
     */
    private IpmiBatchService() {
    }

    /**
     * 对单台主机执行批量操作。
     *
     * @param connect   连接配置
     * @param action    操作
     * @param timeoutMs 连接超时（毫秒）
     * @return 操作结果
     */
    public static IpmiBatchResult execute(ShellConnect connect, IpmiBatchAction action, int timeoutMs) {
        long start = System.currentTimeMillis();
        String name = connect == null ? "-" : connect.getName();
        String connectId = connect == null ? null : connect.getId();
        ShellIpmiClient client = null;
        try {
            if (connect == null) {
                throw new IllegalArgumentException("connect is null");
            }
            if (action == null) {
                throw new IllegalArgumentException("action is null");
            }
            client = new ShellIpmiClient(connect);
            int timeout = timeoutMs > 0 ? timeoutMs : resolveTimeout(connect);
            client.start(timeout);
            String summary;
            if (action == IpmiBatchAction.REFRESH_STATUS) {
                DeviceId device = client.deviceId();
                ChassisStatus chassis = client.chassisStatus();
                List<Sensor> sensors = client.sensors();
                long abnormal = sensors.stream()
                        .filter(sensor -> sensor.status() != null
                                && sensor.status() != SensorStatus.OK
                                && sensor.status() != SensorStatus.UNAVAILABLE)
                        .count();
                summary = String.format(Locale.ROOT, "power=%s, sensors=%d, abnormal=%d, firmware=%s",
                        chassis != null && chassis.powerOn() ? "ON" : "OFF",
                        sensors.size(), abnormal,
                        device == null || device.firmwareRevision() == null ? "-" : device.firmwareRevision());
            } else {
                PowerCommand command = toPowerCommand(action);
                client.chassisControl(command);
                summary = command.name();
            }
            return new IpmiBatchResult(connectId, name, action, true, summary,
                    System.currentTimeMillis() - start);
        } catch (Throwable ex) {
            String message = ex.getMessage();
            if (message == null || message.isBlank()) {
                message = ex.getClass().getSimpleName();
            }
            return new IpmiBatchResult(connectId, name, action, false, message,
                    System.currentTimeMillis() - start);
        } finally {
            if (client != null) {
                try {
                    client.close();
                } catch (Throwable ex) {
                    // 忽略关闭异常
                }
            }
        }
    }

    /**
     * 顺序执行多主机批量操作；取消后不再处理剩余主机
     *
     * <p>用于界面在批量执行期间关闭窗口等场景：每台开始前检查取消标记，已执行的结果仍通过
     * 回调逐台返回，由调用方决定是否继续更新界面。</p>
     *
     * @param connects  目标连接
     * @param action    操作
     * @param cancelled 取消判断，可为空
     * @param listener  单台结果回调，可为空
     * @return 已执行的结果列表
     */
    public static List<IpmiBatchResult> executeBatch(List<ShellConnect> connects, IpmiBatchAction action,
                                                     BooleanSupplier cancelled,
                                                     Consumer<IpmiBatchResult> listener) {
        List<IpmiBatchResult> results = new ArrayList<>();
        if (connects == null) {
            return results;
        }
        for (ShellConnect connect : connects) {
            if (cancelled != null && cancelled.getAsBoolean()) {
                break;
            }
            IpmiBatchResult result = execute(connect, action, 0);
            results.add(result);
            if (listener != null) {
                listener.accept(result);
            }
        }
        return results;
    }

    /**
     * 解析连接超时（毫秒）
     *
     * @param connect 连接配置
     * @return 超时（毫秒）
     */
    private static int resolveTimeout(ShellConnect connect) {
        Integer seconds = connect.getConnectTimeOut();
        if (seconds == null || seconds <= 0) {
            return DEFAULT_TIMEOUT_MS;
        }
        return Math.max(3000, seconds * 1000);
    }

    /**
     * 按分组过滤批量目标连接。
     *
     * @param connects 候选连接
     * @param groupId  分组 ID；null 表示全部分组，{@link #GROUP_UNGROUPED} 表示未分组
     * @return 过滤后的连接列表
     */
    public static List<ShellConnect> filterTargets(List<ShellConnect> connects, String groupId) {
        List<ShellConnect> result = new ArrayList<>();
        if (connects == null) {
            return result;
        }
        for (ShellConnect connect : connects) {
            if (connect == null) {
                continue;
            }
            String connectGroup = connect.getGroupId();
            boolean blankGroup = connectGroup == null || connectGroup.isBlank();
            if (groupId == null) {
                result.add(connect);
            } else if (GROUP_UNGROUPED.equals(groupId)) {
                if (blankGroup) {
                    result.add(connect);
                }
            } else if (groupId.equals(connectGroup)) {
                result.add(connect);
            }
        }
        return result;
    }

    /**
     * 批量操作类型转电源命令
     *
     * @param action 批量操作类型
     * @return 电源命令
     */
    private static PowerCommand toPowerCommand(IpmiBatchAction action) {
        return switch (action) {
            case POWER_ON -> PowerCommand.PowerUp;
            case SOFT_SHUTDOWN -> PowerCommand.SoftShutdown;
            case POWER_OFF -> PowerCommand.PowerDown;
            case POWER_CYCLE -> PowerCommand.PowerCycle;
            case HARD_RESET -> PowerCommand.HardReset;
            default -> throw new IllegalArgumentException("not a power action: " + action);
        };
    }
}
