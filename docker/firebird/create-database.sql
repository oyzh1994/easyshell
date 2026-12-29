-- 容器首次启动时创建空数据库（仅 isql 执行，EasyShell 查询页请直接执行 init.sql）
CREATE DATABASE '/firebird/data/easyshell.fdb' USER 'SYSDBA' PASSWORD 'masterkey' PAGE_SIZE 8192 DEFAULT CHARACTER SET UTF8;
COMMIT;
