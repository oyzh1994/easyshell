# Memcached 测试环境

用于 EasyShell Memcached 协议回归与真实联调，默认提供两个本地实例：

| 服务 | 端口 | 说明 |
| --- | --- | --- |
| memcached | 127.0.0.1:11211 | 标准 ASCII 协议实例，开启 `-vv` 便于观察命令 |
| memcached-meta | 127.0.0.1:11212 | 元命令（`mg`/`ms`/`md`）实例，用于验证 TTL/CAS 读取 |

## 启动

```bash
cd docker/memcached
docker compose up -d
```

## 连通性检查

```bash
printf 'version\r\n' | nc 127.0.0.1 11211
printf 'stats\r\n' | nc 127.0.0.1 11211
```

## 停止

```bash
docker compose down
```

> 说明：Memcached 文本协议不提供用户名/密码认证（SASL 需二进制协议），EasyShell 的 Memcached 连接表单不包含认证字段，仅支持直连、SSL、代理与跳板机能力。
