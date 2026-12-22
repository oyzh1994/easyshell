"""Windows Docker Desktop UDP 端口映射不可用时的 mosh UDP<->TCP 中继。

宿主机 127.0.0.1:60001-60010 (UDP) <-> 127.0.0.1:60001-60010 (TCP)，
容器内由 socat 将 TCP 端口转发到 mosh-server 的 UDP 端口。

用法: python mosh-udp-relay.py
"""

import socket
import threading
import time

HOST = "127.0.0.1"
PORTS = range(60001, 60011)


def relay(port):
    udp = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    udp.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    udp.bind((HOST, port))
    state = {"tcp": None, "client": None}
    lock = threading.Lock()

    def tcp_to_udp(conn):
        try:
            while True:
                data = conn.recv(65535)
                if not data:
                    break
                with lock:
                    client = state["client"]
                if client is not None:
                    udp.sendto(data, client)
        except OSError:
            pass
        finally:
            with lock:
                if state["tcp"] is conn:
                    state["tcp"] = None
            try:
                conn.close()
            except OSError:
                pass

    while True:
        try:
            data, addr = udp.recvfrom(65535)
        except OSError:
            break
        with lock:
            state["client"] = addr
            conn = state["tcp"]
            if conn is None:
                try:
                    conn = socket.create_connection((HOST, port), timeout=3)
                    conn.settimeout(None)
                except OSError:
                    continue
                state["tcp"] = conn
                threading.Thread(target=tcp_to_udp, args=(conn,), daemon=True).start()
        try:
            conn.sendall(data)
        except OSError:
            with lock:
                if state["tcp"] is conn:
                    state["tcp"] = None
            try:
                conn.close()
            except OSError:
                pass


if __name__ == "__main__":
    for p in PORTS:
        threading.Thread(target=relay, args=(p,), daemon=True).start()
    print("mosh udp relay listening on 127.0.0.1:60001-60010", flush=True)
    while True:
        time.sleep(3600)
