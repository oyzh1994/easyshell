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

/**
 * 协议驱动的「默认版本」记录。
 *
 * <p>协议类库是靠接进应用类路径生效的（业务代码编译期就 {@code import} 了 jedis、minio、
 * smbj、mongodb 这些类），一个 JVM 里只装得下一套——同名类先命中者胜。所以「装了多个版本」
 * 最后必须收敛到「用哪一个」这一个结论上：清单声明的版本是出厂默认，用户指定之后以用户的
 * 选择为准，重启应用时才真正换上另一套 jar。</p>
 *
 * <p>存成驱动根目录下的 {@code protocol-defaults.json}，形如 {@code {"mongodb":"4.7.2"}}：
 * 只动一个文件，删版本目录也不会留下孤儿记录（记录指向的版本没装时由调用方回落到已装版本）。</p>
 *
 * @author oyzh
 * @since 2026-12-08
 */
public final class ShellProtocolDriverDefaults {

    /**
     * 默认版本记录的文件名，位于驱动根目录。
     */
    public static final String FILE_NAME = "protocol-defaults.json";

    /**
     * 读写锁，避免设置与读取同时改同一个文件。
     */
    private static final Object LOCK = new Object();

    /**
     * 构造ShellProtocolDriverDefaults实例
     */
    private ShellProtocolDriverDefaults() {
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
     * 某个协议驱动被指定的默认版本。
     *
     * @param driversDir 驱动根目录
     * @param driverId   协议驱动标识
     * @return 版本号，未指定返回 null
     */
    public static String versionOf(Path driversDir, String driverId) {
        if (driversDir == null || StringUtil.isBlank(driverId)) {
            return null;
        }
        String version = read(driversDir).getString(driverId);
        return StringUtil.isBlank(version) ? null : version.trim();
    }

    /**
     * 指定某个协议驱动的默认版本。
     *
     * @param driversDir 驱动根目录
     * @param driverId   协议驱动标识
     * @param version    版本号；为空表示清掉这条记录
     */
    public static void setVersion(Path driversDir, String driverId, String version) {
        if (driversDir == null || StringUtil.isBlank(driverId)) {
            return;
        }
        synchronized (LOCK) {
            JSONObject root = read(driversDir);
            if (StringUtil.isBlank(version)) {
                if (root.remove(driverId) == null) {
                    return;
                }
            } else {
                root.put(driverId, version.trim());
            }
            write(driversDir, root);
        }
    }

    /**
     * 清掉某个协议驱动的默认版本记录（驱动被整体移除时用）。
     *
     * @param driversDir 驱动根目录
     * @param driverId   协议驱动标识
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
        if (file == null || !Files.isRegularFile(file)) {
            return new JSONObject();
        }
        try {
            JSONObject root = JSON.parseObject(Files.readString(file, StandardCharsets.UTF_8));
            return root == null ? new JSONObject() : root;
        } catch (Exception ex) {
            JulLog.warn("read protocol driver defaults failed: " + file, ex);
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
            JulLog.info("protocol driver default version saved: " + file + ", " + root);
        } catch (Exception ex) {
            JulLog.warn("write protocol driver defaults failed: " + file, ex);
        }
    }
}
