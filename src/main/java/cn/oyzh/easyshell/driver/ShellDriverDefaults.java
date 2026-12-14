package cn.oyzh.easyshell.driver;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/**
 * 驱动的「默认版本」记录。
 *
 * <p>两种驱动都要回答「用哪一个版本」，但生效方式不同：</p>
 *
 * <ul>
 *   <li><b>协议驱动</b>（redis、mongodb、zookeeper……）：类库靠接进应用类路径生效，一个 JVM
 *       只装得下一套——同名类先命中者胜。所以「装了多个版本」最后必须收敛到「用哪一个」，
 *       换版本要重启应用。</li>
 *   <li><b>JDBC 驱动</b>：每个版本有独立的 jar 与类加载器，连接时按版本挑加载器，所以
 *       「默认版本」只决定<b>没指定版本的连接</b>用哪一套，改完下一个连接就生效。</li>
 * </ul>
 *
 * <p>记录存成驱动根目录下的 {@code driver-defaults.json}，形如
 * {@code {"mongodb":"4.11.5","mysql":"8.0.33"}}：键是驱动标识（协议包 id 或 JDBC 驱动 id），
 * 值是版本号。只动一个文件，删版本目录也不会留下孤儿记录（记录指向的版本没装时由调用方
 * 回落到已装版本）。</p>
 *
 * <p>历史文件名是 {@code protocol-defaults.json}（只服务协议驱动时取的名字），读取时兜底兼容，
 * 老记录不会因为改名丢掉。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public final class ShellDriverDefaults {

    /**
     * 默认版本记录的文件名，位于驱动根目录。
     */
    public static final String FILE_NAME = "driver-defaults.json";

    /**
     * 历史文件名：只服务协议驱动时的记录文件，读取时兜底。
     */
    public static final String LEGACY_FILE_NAME = "protocol-defaults.json";

    /**
     * 读写锁，避免设置与读取同时改同一个文件。
     */
    private static final Object LOCK = new Object();

    /**
     * 合并过的驱动线：现标识 → 历史标识。
     *
     * <p>zookeeper 3.4 与 3.5+ 原本是两条驱动线（{@code zookeeper34} / {@code zookeeper}），
     * 现在合并成一条声明下的两个版本——类加载器本来就只接得下一套 {@code org.apache.zookeeper}
     * 类，拆成两条声明除了让「设为默认」跨线判重之外没有收益。老用户设过的默认版本记在旧标识
     * 下，按新标识读不到会静默回落到「已装最高版本」，所以这里兜底读一次；写新记录时顺手把
     * 旧键清掉，避免两条记录同时存在。</p>
     */
    private static final Map<String, String> LEGACY_IDS = Map.of("zookeeper", "zookeeper34");

    /**
     * 构造ShellDriverDefaults实例
     */
    private ShellDriverDefaults() {
    }

    /**
     * 默认版本记录文件。
     *
     * @param driversDir 驱动根目录
     * @return 记录文件路径，驱动目录为空时返回 null
     */
    public static Path fileOf(Path driversDir) {
        return driversDir == null ? null : driversDir.resolve(FILE_NAME);
    }

    /**
     * 某个驱动的默认版本。
     *
     * @param driversDir 驱动根目录
     * @param driverId   驱动标识（协议包 id 或 JDBC 驱动 id）
     * @return 版本号，未指定返回 null
     */
    public static String versionOf(Path driversDir, String driverId) {
        if (driversDir == null || StringUtil.isBlank(driverId)) {
            return null;
        }
        JSONObject root = read(driversDir);
        String version = root.getString(driverId);
        if (StringUtil.isBlank(version)) {
            // 合并过的驱动线：老记录记在旧标识下
            String legacyId = LEGACY_IDS.get(driverId);
            if (legacyId != null) {
                version = root.getString(legacyId);
            }
        }
        return StringUtil.isBlank(version) ? null : version.trim();
    }

    /**
     * 指定某个驱动的默认版本。
     *
     * @param driversDir 驱动根目录
     * @param driverId   驱动标识（协议包 id 或 JDBC 驱动 id）
     * @param version    版本号；为空表示清掉这条记录
     */
    public static void setVersion(Path driversDir, String driverId, String version) {
        if (driversDir == null || StringUtil.isBlank(driverId)) {
            return;
        }
        synchronized (LOCK) {
            JSONObject root = read(driversDir);
            boolean changed = false;
            if (StringUtil.isBlank(version)) {
                changed = root.remove(driverId) != null;
            } else {
                root.put(driverId, version.trim());
                changed = true;
            }
            // 旧标识的记录一并清掉：留着会有两条记录指向同一条驱动线，
            // 删除版本时也只清得掉其中一条
            String legacyId = LEGACY_IDS.get(driverId);
            if (legacyId != null && root.remove(legacyId) != null) {
                changed = true;
            }
            if (!changed) {
                return;
            }
            write(driversDir, root);
        }
    }

    /**
     * 清掉某个驱动的默认版本记录（默认版本被移除时用）。
     *
     * @param driversDir 驱动根目录
     * @param driverId   驱动标识
     */
    public static void clearVersion(Path driversDir, String driverId) {
        setVersion(driversDir, driverId, null);
    }

    /**
     * 读取记录文件。
     *
     * @param driversDir 驱动根目录
     * @return 记录内容，文件不存在或损坏时返回空对象（损坏不该阻断驱动选择）
     */
    private static JSONObject read(Path driversDir) {
        Path file = fileOf(driversDir);
        if (file != null && Files.isRegularFile(file)) {
            return parse(file);
        }
        // 历史文件只在前者不存在时读：新文件写过一次之后就以新的为准，
        // 免得删掉的记录被老文件又带回来
        Path legacy = driversDir == null ? null : driversDir.resolve(LEGACY_FILE_NAME);
        if (legacy != null && Files.isRegularFile(legacy)) {
            return parse(legacy);
        }
        return new JSONObject();
    }

    /**
     * 解析记录文件。
     *
     * @param file 记录文件
     * @return 记录内容，损坏时返回空对象
     */
    private static JSONObject parse(Path file) {
        try {
            JSONObject root = JSON.parseObject(Files.readString(file, StandardCharsets.UTF_8));
            return root == null ? new JSONObject() : root;
        } catch (Exception ex) {
            JulLog.warn("read driver defaults failed: " + file, ex);
            return new JSONObject();
        }
    }

    /**
     * 写记录文件：先写临时文件再替换，避免写到一半断电留下半截 JSON。
     *
     * @param driversDir 驱动根目录
     * @param root       记录内容
     */
    private static void write(Path driversDir, JSONObject root) {
        Path file = fileOf(driversDir);
        try {
            Files.createDirectories(driversDir);
            Path tmp = file.resolveSibling(FILE_NAME + ".tmp");
            Files.writeString(tmp, root.toJSONString(), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException ex) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            JulLog.info("driver default version saved: " + file + ", " + root);
        } catch (Exception ex) {
            JulLog.warn("write driver defaults failed: " + file, ex);
        }
    }
}
