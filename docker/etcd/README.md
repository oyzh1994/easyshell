# etcd 测试环境

使用 `bitnamilegacy/etcd:3.5.17` 镜像启动两个实例供真实联调与 QA 矩阵测试：

| 容器 | 地址 | 认证 |
| --- | --- | --- |
| `easyshell-etcd` | `127.0.0.1:2379` | 无认证 |
| `easyshell-etcd-auth` | `127.0.0.1:2381` | `root` / `123456` |

## 启动

```bash
cd docker/etcd
docker compose up -d
```

## 验证

```bash
curl -s http://127.0.0.1:2379/version
curl -s http://127.0.0.1:2381/version
```

## 运行测试

```bash
mvn -o test -Dtest='ShellEtcd*Test,EtcdProtocolMatrixTest'
```

- 协议矩阵默认端点 `127.0.0.1:2379`，可用 `-Detcd.host` 覆盖。
- 认证场景端点默认 `127.0.0.1:2381`，可用 `-Detcd.auth.host` 覆盖。
- 端点不可达时矩阵显式记录 SKIP，不会静默跳过。

## 停止

```bash
docker compose down
```