# Docker
###### docker启动 windows
docker-compose -f .\文件名 up -d
###### docker启动 macos
docker compose -f 文件名 up -d
###### docker启动 linux
docker compose -f .\文件名 up -d  
或  
docker-compose -f .\文件名 up -d  
###### docker构建镜像
docker build -t rlogin-server -f rlogin.dockerfile . 
###### 数据库示例
- MySQL：`mysql/mysql.txt`
- MariaDB：`mariadb/mariadb.txt`
- PostgreSQL：`postgresql/docker.txt`（测试对象初始化脚本：`postgresql/init.sql`）
- H2：`h2/README.md`（TCP Server、Web Console、测试对象初始化脚本：`h2/init.sql`）
- Oracle：`oracle/README.md`（Oracle 11g/23c、Service Name/SID/TNS、测试对象初始化脚本）
- SQL Server：`sqlserver/README.md`（SQL Server 2022、持久卷、Compose 与测试对象初始化脚本）
- 达梦：`dameng/docker.txt`
- MongoDB：`mongo/docker.txt`（复杂 BSON 初始化脚本：`mongo/complex-init.js`）
- Valkey：`valkey/README.md`（单节点、ACL、主从/哨兵、集群、TLS）
