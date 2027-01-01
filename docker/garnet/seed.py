#!/usr/bin/env python3
"""向 Garnet 写入 docker/garnet/sample-data.txt 的可重复样例数据并校验。

仅依赖 Python 标准库，直接用 RESP2 协议通信，不要求本机安装 redis-cli。
脚本只发送 AUTH 与普通命令，兼容 Microsoft Garnet 的 RESP2 端点。

用法：
  python3 docker/garnet/seed.py [--host 127.0.0.1] [--port 16383] [--password 123456]
"""
import argparse
import shlex
import socket
import sys
from pathlib import Path


class RespClient:
    def __init__(self, host, port, password, timeout=5.0):
        self.sock = socket.create_connection((host, port), timeout=timeout)
        self.sock.settimeout(timeout)
        self.file = self.sock.makefile("rb")
        if password:
            self.command("AUTH", password)

    def command(self, *args):
        payload = b"*%d\r\n" % len(args)
        for arg in args:
            data = str(arg).encode("utf-8")
            payload += b"$%d\r\n%s\r\n" % (len(data), data)
        self.sock.sendall(payload)
        return self._read()

    def _read(self):
        line = self.file.readline()
        if not line:
            raise ConnectionError("连接被服务端关闭")
        prefix, body = line[:1], line[1:-2]
        if prefix == b"+":
            return body.decode("utf-8", "replace")
        if prefix == b"-":
            raise RuntimeError(body.decode("utf-8", "replace"))
        if prefix == b":":
            return int(body)
        if prefix == b"$":
            length = int(body)
            if length < 0:
                return None
            data = self.file.read(length + 2)[:-2]
            return data.decode("utf-8", "replace")
        if prefix == b"*":
            count = int(body)
            if count < 0:
                return None
            return [self._read() for _ in range(count)]
        raise RuntimeError("无法识别的 RESP 响应: %r" % line)

    def close(self):
        try:
            self.file.close()
        finally:
            self.sock.close()


def run_commands(client, script):
    executed = 0
    for lineno, raw in enumerate(script.splitlines(), 1):
        line = raw.strip()
        if not line or line.startswith("#"):
            continue
        args = shlex.split(line, comments=False, posix=True)
        if not args:
            continue
        try:
            client.command(*args)
        except Exception as exc:  # noqa: BLE001 - 报告具体出错命令行
            raise RuntimeError("第 %d 行执行失败 [%s]: %s" % (lineno, line, exc)) from exc
        executed += 1
    return executed


def check(condition, message):
    if not condition:
        raise AssertionError(message)
    print("  PASS  " + message)


def verify(client):
    client.command("SELECT", 0)
    check(client.command("GET", "easyshell:sample:string") == "hello garnet",
          "db0 string: easyshell:sample:string = hello garnet")
    check(client.command("HGET", "easyshell:sample:hash", "field2") == "值二",
          "db0 hash: field2 = 值二（UTF-8 往返）")
    check(client.command("LRANGE", "easyshell:sample:list", 0, -1) == ["alpha", "beta", "gamma"],
          "db0 list: 3 个元素顺序正确")
    check(client.command("SMEMBERS", "easyshell:sample:set") == ["red", "green", "blue"]
          or sorted(client.command("SMEMBERS", "easyshell:sample:set")) == ["blue", "green", "red"],
          "db0 set: 3 个成员")
    check(client.command("ZSCORE", "easyshell:sample:zset", "two") == "2",
          "db0 zset: two 分值 = 2")
    for key in ("string", "hash", "list", "set", "zset"):
        ttl = client.command("TTL", "easyshell:sample:" + key)
        check(isinstance(ttl, int) and ttl > 0, "db0 TTL: easyshell:sample:%s = %s" % (key, ttl))
    check(client.command("EXISTS", "easyshell:sample:db1") == 0,
          "db0 中不存在 db1 的键（数据库隔离）")
    client.command("SELECT", 1)
    check(client.command("GET", "easyshell:sample:db1") == "only in db1",
          "db1 string: easyshell:sample:db1 = only in db1")
    check(client.command("TTL", "easyshell:sample:db1") > 0, "db1 TTL 有效")
    client.command("SELECT", 0)


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=16383)
    parser.add_argument("--password", default="123456")
    parser.add_argument("--script", default=str(Path(__file__).with_name("sample-data.txt")))
    args = parser.parse_args()

    client = RespClient(args.host, args.port, args.password)
    try:
        info = client.command("INFO", "server")
        garnet_version = ""
        redis_version = ""
        for line in str(info).splitlines():
            if line.startswith("garnet_version:"):
                garnet_version = line.split(":", 1)[1].strip()
            elif line.startswith("redis_version:"):
                redis_version = line.split(":", 1)[1].strip()
        if not garnet_version and not redis_version:
            raise RuntimeError("服务端 INFO 未返回 garnet_version/redis_version，确认目标是 Garnet")
        print("已连接 Garnet %s:%d，版本 %s（Redis 兼容版本 %s）"
              % (args.host, args.port, garnet_version or redis_version, redis_version or "-"))
        executed = run_commands(client, Path(args.script).read_text(encoding="utf-8"))
        print("已执行 %d 条样例命令" % executed)
        verify(client)
        print("Garnet 样例数据校验通过")
    finally:
        client.close()


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:  # noqa: BLE001 - 命令行友好输出
        print("ERROR: %s" % exc, file=sys.stderr)
        sys.exit(1)
