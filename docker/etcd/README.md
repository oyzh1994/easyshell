# etcd 测试环境

使用 `bitnamilegacy/etcd:3.5.17` 镜像启动 v3/v2 共四个实例供真实联调与 QA 矩阵测试。v2 实例通过 `--enable-v2=true` 开启 etcd v2 HTTP API。

| 容器 | 地址 | 版本 | 认证 |
| --- | --- | --- | --- |
| `easyshell-etcd` | `127.0.0.1:2379` | v3 | 无认证 |
| `easyshell-etcd-auth` | `127.0.0.1:2381` | v3 | `root` / `123456` |
| `easyshell-etcd-v2` | `127.0.0.1:23790` | v2 | 无认证 |
| `easyshell-etcd-v2-auth` | `127.0.0.1:23792` | v2 | `root` / `123456` |

## 启动

```bash
cd docker/etcd
docker compose up -d
```

只启动 v2 实例：

```bash
docker compose up -d etcd-v2 etcd-v2-auth
```

说明：

- `etcd-v2` 以 `--enable-v2=true` 启动无认证 v2 实例，直接提供 `/v2/*` 接口。
- `etcd-v2-auth` 沿用镜像默认启动流程初始化 v3 认证（`root` / `123456`），并在启动后自动通过 v2 API 创建 v2 `root` 用户、开启 v2 认证，保证 v2 集成测试可直接使用。v2 认证用户与 v3 认证用户分别维护，无需手工执行 curl 初始化。
- 首次启动后请等待约 10 秒完成初始化，再执行下面的验证或测试命令。

## 验证

```bash
curl -s http://127.0.0.1:2379/version
curl -s http://127.0.0.1:2381/version
curl -s http://127.0.0.1:23790/version
curl -s http://127.0.0.1:23792/version
# 确认 v2 API 可用（无认证实例）
curl -s http://127.0.0.1:23790/v2/keys/
# 确认 v2 认证实例已开启 v2 认证（用户名 root / 密码 123456）
curl -s -u root:123456 http://127.0.0.1:23792/v2/auth/enable
# 返回 {"enabled":true}
```

## 运行测试

```bash
# v3 单测、FXML、协议矩阵与集成回归
mvn -o test -Dtest='ShellEtcd*Test,EtcdV3*Test,EtcdV3ProtocolMatrixTest'

# v2 客户端真机集成
mvn -o test -Dtest='ShellEtcdV2ClientIntegrationTest'
```

- v3 协议矩阵默认端点 `127.0.0.1:2379`，可用 `-Detcd.host` 覆盖；认证端点默认 `127.0.0.1:2381`，可用 `-Detcd.auth.host` 覆盖。
- v2 集成默认端点 `127.0.0.1:23790`，可用 `-Detcd.v2.host` 覆盖；认证端点默认 `127.0.0.1:23792`，可用 `-Detcd.v2.auth.host` 覆盖。
- v2 集成测试会自行创建并清理测试用角色、用户与键前缀；认证实例 `root` / `123456` 由 compose 自动初始化，无需额外准备数据。
- 端点不可达时相关用例显式记录跳过，不会静默跳过。

## 停止

```bash
docker compose down
```