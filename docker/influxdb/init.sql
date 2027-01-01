-- InfluxDB 1.8 测试库初始化脚本（InfluxQL，一行一条语句，由 init.sh 逐条通过 HTTP /query 执行）
-- init.sh 先执行本文件，再写入 init.points 的行协议样例数据。
-- 脚本可重复执行：先删除同名数据库再重建，样例数据随数据库重建。
DROP DATABASE "demo"
CREATE DATABASE "demo"
DROP DATABASE "infl_demo_src"
CREATE DATABASE "infl_demo_src"
