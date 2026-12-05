package cn.oyzh.easyshell.ftp;

import org.apache.commons.net.ftp.FTPFile;

/**
 * ftp工具类
 *
 * @author oyzh
 * @since 2025-04-25
 */
public class ShellFTPUtil {
/**
 * 私有构造，禁止实例化
 */
private ShellFTPUtil() {
}

//    /**
//     * 下载文件夹
//     *
//     * @param ftpClient    客户端
//     * @param remoteFolder 远程文件夹
//     * @param localFolder  本地文件夹
//     * @throws IOException 异常
//     */
//    public static void downloadFolder(ShellFTPClient ftpClient, String remoteFolder, String localFolder) throws IOException {
//        // 确保本地文件夹存在
//        File localDir = new File(localFolder);
//        if (!localDir.exists()) {
//            if (!localDir.mkdirs()) {
//                JulLog.error("无法创建本地文件夹: " + localFolder);
//                return;
//            }
//        }
//        // 获取远程文件夹中的所有文件和子文件夹
//        FTPFile[] files = ftpClient.listFiles(remoteFolder);
//        if (files != null) {
//            for (FTPFile file : files) {
//                String remoteFilePath = remoteFolder + "/" + file.getName();
//                String localFilePath = localFolder + File.separator + file.getName();
//
//                if (file.isDirectory()) {
//                    // 处理子文件夹
//                    downloadFolder(ftpClient, remoteFilePath, localFilePath);
//                } else {
//                    // 处理文件
//                    try (OutputStream outputStream = new FileOutputStream(localFilePath);
//                         InputStream inputStream = ftpClient.retrieveFileStream(remoteFilePath)) {
//
//                        byte[] buffer = new byte[4096];
//                        int bytesRead;
//                        while ((bytesRead = inputStream.read(buffer)) != -1) {
//                            outputStream.write(buffer, 0, bytesRead);
//                        }
//
//                        boolean success = ftpClient.completePendingCommand();
//                        if (success) {
//                            JulLog.info("文件下载成功: " + localFilePath);
//                        } else {
//                            JulLog.error("文件下载失败: " + localFilePath);
//                        }
//                    }
//                }
//            }
//        }
//    }

//    /**
//     * 上传文件夹
//     *
//     * @param ftpClient     客户端
//     * @param localFolder   本地文件夹
//     * @param remoteBaseDir 远程目录
//     * @throws IOException 异常
//     */
//    public static void uploadFolder(ShellFTPClient ftpClient, File localFolder, String remoteBaseDir) throws
//            IOException {
//        if (!localFolder.exists() || !localFolder.isDirectory()) {
//            return;
//        }
//        // 遍历本地文件夹中的所有文件和子文件夹
//        File[] files = localFolder.listFiles();
//        if (files != null) {
//            for (File file : files) {
//                if (file.isDirectory()) {
//                    // 处理子文件夹
//                    String remoteSubDir = remoteBaseDir + "/" + file.getName();
//                    // 在服务器上创建对应的子文件夹
//                    if (!ftpClient.changeWorkingDirectory(remoteSubDir)) {
//                        if (!ftpClient.createDir(remoteSubDir)) {
//                            JulLog.error("无法创建远程文件夹: " + remoteSubDir);
//                            continue;
//                        }
//                        ftpClient.changeWorkingDirectory(remoteSubDir);
//                    }
//                    // 递归上传子文件夹
//                    uploadFolder(ftpClient, file, remoteSubDir);
//                    // 返回上级目录
//                    ftpClient.changeToParentDirectory();
//                } else {
//                    // 处理文件
//                    String remoteFilePath = remoteBaseDir + "/" + file.getName();
//                    try (InputStream inputStream = new FileInputStream(file)) {
//                        // 上传文件
//                        boolean uploaded = ftpClient.storeFile(remoteFilePath, inputStream);
//                        if (uploaded) {
//                            JulLog.info("文件上传成功: " + remoteFilePath);
//                        } else {
//                            JulLog.error("文件上传失败: " + remoteFilePath);
//                        }
//                    }
//                }
//            }
//        }
//    }

//    /**
//     * 删除文件夹
//     *
//     * @param ftpClient 客户端
//     * @param directory 文件夹
//     * @throws IOException 异常
//     */
//    public static void deleteDirectory(ShellFTPClient ftpClient, String directory) throws IOException {
//        FTPFile[] files = ftpClient.listFiles(directory);
//        if (files != null) {
//            for (FTPFile file : files) {
//                String filePath = directory + "/" + file.getName();
//                if (file.isDirectory()) {
//                    // 递归删除子文件夹
//                    deleteDirectory(ftpClient, filePath);
//                } else {
//                    // 删除文件
//                    ftpClient.deleteFile(filePath);
//                }
//            }
//        }
//        // 删除空文件夹
//        ftpClient.removeDirectory(directory);
//    }

    /**
     * 获取文件权限
     *
     * @param file 文件
     * @return 权限
     */
    public static String getPermissionsString(FTPFile file) {
        StringBuilder permissions = new StringBuilder();

        // 根据文件类型添加前缀
        permissions.append(getFileTypePrefix(file));

        // 用户权限
        permissions.append(getPermissionChar(file, FTPFile.USER_ACCESS, FTPFile.READ_PERMISSION));
        permissions.append(getPermissionChar(file, FTPFile.USER_ACCESS, FTPFile.WRITE_PERMISSION));
        permissions.append(getPermissionChar(file, FTPFile.USER_ACCESS, FTPFile.EXECUTE_PERMISSION));

        // 组权限
        permissions.append(getPermissionChar(file, FTPFile.GROUP_ACCESS, FTPFile.READ_PERMISSION));
        permissions.append(getPermissionChar(file, FTPFile.GROUP_ACCESS, FTPFile.WRITE_PERMISSION));
        permissions.append(getPermissionChar(file, FTPFile.GROUP_ACCESS, FTPFile.EXECUTE_PERMISSION));

        // 其他用户权限
        permissions.append(getPermissionChar(file, FTPFile.WORLD_ACCESS, FTPFile.READ_PERMISSION));
        permissions.append(getPermissionChar(file, FTPFile.WORLD_ACCESS, FTPFile.WRITE_PERMISSION));
        permissions.append(getPermissionChar(file, FTPFile.WORLD_ACCESS, FTPFile.EXECUTE_PERMISSION));

        return permissions.toString();
    }

    /**
     * 获取文件类型前缀
     *
     * @param file 文件
     * @return 文件类型前缀
     */
    private static String getFileTypePrefix(FTPFile file) {
        if (file.isDirectory()) {
            return "d";
        } else if (file.isSymbolicLink()) {
            return "l";
        } else {
            return "-";
        }
    }

    /**
     * 获取权限字符
     *
     * @param file       文件
     * @param who        权限归属
     * @param permission 权限
     * @return 权限字符
     */
    private static char getPermissionChar(FTPFile file, int who, int permission) {
        return file.hasPermission(who, permission) ? getPermissionSymbol(permission) : '-';
    }

    /**
     * 获取权限符号
     *
     * @param permission 权限
     * @return 权限符号
     */
    private static char getPermissionSymbol(int permission) {
        return switch (permission) {
            case FTPFile.READ_PERMISSION -> 'r';
            case FTPFile.WRITE_PERMISSION -> 'w';
            case FTPFile.EXECUTE_PERMISSION -> 'x';
            default -> '-';
        };
    }

}
