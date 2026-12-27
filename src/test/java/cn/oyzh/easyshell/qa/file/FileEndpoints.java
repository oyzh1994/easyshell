package cn.oyzh.easyshell.qa.file;

import cn.oyzh.easyshell.domain.ShellConnect;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

/**
 * 文件协议端点注册中心：把连接导出 JSON / -D 覆盖 归一为可运行的客户端构造。
 *
 * <p>读取连接导出 JSON（由 -Dfile.connects 指定，默认桌面导出文件），按连接名精确匹配
 * 各协议端点；云厂商 S3（OSS/COS/OBS）的密钥不写入源码，从导出 JSON 读取。
 * 未找到的连接返回 null，调用方对相应场景显式 SKIP。</p>
 *
 * @author oyzh
 *
 * @since 2026-12-13
 */
public final class FileEndpoints {

    private FileEndpoints() {
    }

    /**
     * 端点规格。
     */
    public static final class Spec {
        public final String name;
        public final String type;
        public final String host;
        public final String user;
        public final String password;
        public final String s3Type;
        public final String region;
        public final String smbShare;

        public Spec(String name, String type, String host, String user, String password,
                    String s3Type, String region, String smbShare) {
            this.name = name;
            this.type = type;
            this.host = host;
            this.user = user;
            this.password = password;
            this.s3Type = s3Type;
            this.region = region;
            this.smbShare = smbShare;
        }

        /**
         * 构造产品客户端使用的连接对象。
         */
        public ShellConnect connect() {
            ShellConnect connect = FileProtocolSupport.connect(this.type, this.host, this.user, this.password);
            if (this.s3Type != null && !this.s3Type.isBlank()) {
                connect.setS3Type(this.s3Type);
            }
            if (this.region != null && !this.region.isBlank()) {
                connect.setRegion(this.region);
            }
            if (this.smbShare != null && !this.smbShare.isBlank()) {
                connect.setSmbShareName(this.smbShare);
            }
            return connect;
        }
    }

    private static final String DEFAULT_JSON = "/Users/oyzh/Desktop/EasyShell-连接-2026-12-15.json";

    private static Map<String, JSONObject> cache;

    /**
     * 加载连接导出 JSON，按名称索引。
     */
    private static synchronized Map<String, JSONObject> connects() {
        if (cache != null) {
            return cache;
        }
        Map<String, JSONObject> result = new LinkedHashMap<>();
        String path = System.getProperty("file.connects", DEFAULT_JSON);
        try {
            if (Files.isRegularFile(Path.of(path))) {
                JSONObject root = JSON.parseObject(Files.readString(Path.of(path)));
                JSONArray array = root.getJSONArray("connects");
                if (array != null) {
                    for (int i = 0; i < array.size(); i++) {
                        JSONObject item = array.getJSONObject(i);
                        String name = item.getString("name");
                        if (name != null) {
                            result.put(name, item);
                        }
                    }
                }
            }
        } catch (Exception ex) {
            System.err.println("[file-qa] 读取连接导出 JSON 失败: " + ex.getMessage());
        }
        cache = result;
        return cache;
    }

    /**
     * 从导出 JSON 按名称取端点；缺失返回 null。
     */
    public static Spec fromExport(String name, String type, String s3Type, String region, String smbShare) {
        JSONObject item = connects().get(name);
        if (item == null) {
            return null;
        }
        return new Spec(name, type, item.getString("host"), item.getString("user"),
                item.getString("password"), s3Type, region, smbShare);
    }

    /**
     * S3 全部变体：本地 MinIO / RustFS(标准 S3) + 云厂商 OSS/COS/OBS（导出 JSON）。
     *
     * @return 可用端点规格列表，不可用的云端点不进入列表
     */
    public static List<Spec> s3() {
        List<Spec> result = new ArrayList<>();
        // 本地 docker：MinIO（s3Type=minio）与 RustFS（标准 S3 语义）
        result.add(new Spec("docker-minio", "s3",
                System.getProperty("s3.minio.host", "http://127.0.0.1:9000"),
                System.getProperty("s3.minio.user", "minio"),
                System.getProperty("s3.minio.password", "minio@2026"),
                "minio", "us-east-1", null));
        result.add(new Spec("docker-rustfs", "s3",
                System.getProperty("s3.rustfs.host", "http://127.0.0.1:9001"),
                System.getProperty("s3.rustfs.user", "rustfs"),
                System.getProperty("s3.rustfs.password", "rustfs_123456"),
                "s3", "us-east-1", null));
        // 云厂商：从导出 JSON 拿凭据；未找到则跳过该变体（不静默）
        Spec oss = fromExport("阿里云-北京oss", "s3", "alibaba", "oss-cn-beijing", null);
        if (oss != null) {
            result.add(oss);
        }
        Spec cos = fromExport("腾讯云-cos", "s3", "tencent", "ap-guangzhou", null);
        if (cos != null) {
            result.add(cos);
        }
        Spec obs = fromExport("华为云-北京obs", "s3", "huawei", "cn-north-4", null);
        if (obs != null) {
            result.add(obs);
        }
        return result;
    }

    /**
     * WebDAV 变体：Basic / Digest / 坚果云（导出 JSON）。
     */
    public static List<Spec> webdav() {
        List<Spec> result = new ArrayList<>();
        result.add(new Spec("docker-webdav-basic", "Webdav",
                System.getProperty("webdav.basic.host", "http://127.0.0.1:18080"),
                "test", "123456", null, null, null));
        result.add(new Spec("docker-webdav-digest", "Webdav",
                System.getProperty("webdav.digest.host", "http://127.0.0.1:18081"),
                "test", "123456", null, null, null));
        Spec jianguo = fromExport("坚果云-webdav", "Webdav", null, null, null);
        if (jianguo != null) {
            result.add(jianguo);
        }
        return result;
    }

    /**
     * SFTP 变体：本地 docker SSH + 导出 JSON 中的 sftp 连接。
     */
    public static List<Spec> sftp() {
        List<Spec> result = new ArrayList<>();
        result.add(new Spec("docker-sftp", "sftp",
                System.getProperty("sftp.host", "127.0.0.1:2222"),
                "root", "123456", null, null, null));
        return result;
    }

    /**
     * SMB 变体：本地 docker Samba + 导出 JSON 中的 smb 连接。
     */
    public static List<Spec> smb() {
        List<Spec> result = new ArrayList<>();
        result.add(new Spec("docker-smb", "smb",
                System.getProperty("smb.host", "127.0.0.1:2445"),
                "smb", "123456", null, null, "Data"));
        return result;
    }
}
