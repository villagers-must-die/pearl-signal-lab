"""规则 v3 的端到端验证（真实方块 + 方块实体 + 全局回合引擎）。

覆盖：
  A. 类型 1 阈值 2：两台发射器各送 1 -> n=2 -> 1 颗珍珠；末端机器不损坏（端口自动、无出口只是丢弃）
  B. 类型 2 阈值 4：三台发射器 -> n=3 -> 0 颗；四台发射器 -> n=4 -> 3 颗
  C. 断路不转发：预置 Broken 的机器收到信号后仍计数、但不向下游发
  D. 端口自动连接：以上所有投递都依赖"相邻即连"，无需任何手动配置
"""
import socket
import struct
import sys
import time
import re

HOST, PORT, PASSWORD = "127.0.0.1", 25575, "pearl"
NS = "vmdiepearlsignallab"


class Rcon:
    def __init__(self, host, port, password, timeout=5.0):
        self.sock = socket.create_connection((host, port), timeout=timeout)
        self.sock.settimeout(1.0)
        self.req_id = 1
        self._send(3, password)
        rid, _ = self._recv()
        if rid == -1:
            raise RuntimeError("RCON 认证失败")

    def _send(self, kind, body):
        payload = struct.pack("<ii", self.req_id, kind) + body.encode("utf-8") + b"\x00\x00"
        self.sock.sendall(struct.pack("<i", len(payload)) + payload)
        self.req_id += 1

    def _recv_exact(self, n):
        buf = b""
        while len(buf) < n:
            chunk = self.sock.recv(n - len(buf))
            if not chunk:
                raise RuntimeError("RCON 连接被关闭")
            buf += chunk
        return buf

    def _recv(self):
        length = struct.unpack("<i", self._recv_exact(4))[0]
        data = self._recv_exact(length)
        rid, _ = struct.unpack("<ii", data[:8])
        return rid, data[8:-2].decode("utf-8", "replace")

    def cmd(self, command):
        self._send(2, command)
        out = []
        deadline = time.time() + 3.0
        while time.time() < deadline:
            try:
                _, body = self._recv()
            except socket.timeout:
                break
            out.append(body)
            if len(body) < 4096:
                break
        return "".join(out)

    def close(self):
        try:
            self.sock.close()
        except OSError:
            pass


def wait_for_port(timeout=240.0):
    deadline = time.time() + timeout
    while time.time() < deadline:
        try:
            socket.create_connection((HOST, PORT), timeout=1.0).close()
            return True
        except OSError:
            time.sleep(2.0)
    return False


def main():
    if not wait_for_port():
        print("FAIL: RCON 端口在超时内没有起来")
        return 1

    rcon = Rcon(HOST, PORT, PASSWORD)
    log = []

    def run(command):
        result = rcon.cmd(command)
        log.append((command, result))
        print(f"> {command}\n  {result.strip()}")
        return result

    run("forceload add 96 96 140 140")
    run("kill @e[type=item]")
    run("fill 98 98 97 140 103 103 air")

    emitter = f"{NS}:signal_emitter"
    m50 = f"{NS}:signal_machine_50"
    m75 = f"{NS}:signal_machine_75"
    singal_relay = f"{NS}:signal_relay"

    # A：类型 1，阈值 2，两个来源
    run(f"setblock 101 100 100 {m50}")
    run(f"setblock 100 100 100 {emitter}")
    run(f"setblock 101 100 99 {emitter}")

    # B：类型 2，阈值 4（3 源 vs 4 源）
    run(f"setblock 111 100 100 {m75}")
    run(f"setblock 110 100 100 {emitter}")
    run(f"setblock 111 100 99 {emitter}")
    run(f"setblock 111 100 101 {emitter}")

    run(f"setblock 121 100 100 {m75}")
    run(f"setblock 120 100 100 {emitter}")
    run(f"setblock 121 100 99 {emitter}")
    run(f"setblock 121 100 101 {emitter}")
    run(f"setblock 122 100 100 {emitter}")

    # C：断路不转发。A 有两个来源 + 一个下游 B，因此输出端口只剩 B（确定性）。
    #    p50=1 时 A 每回合输出 2+2=4；第 1 回合未断路 -> B 收到 4；第 2 回合起断路 -> 不再转发。
    #    B 是类型 1，收到 4 就产 3 颗；若断路仍转发，B 会每回合产 3 颗（总数会变成 25 左右）。
    run(f"setblock 131 100 100 {m50}")
    run(f"setblock 132 100 100 {m50}")
    run(f"setblock 130 100 100 {emitter}")
    run(f"setblock 131 100 99 {emitter}")

    # 最后发券
    for pos in ["100 100 100", "101 100 99", "110 100 100", "111 100 99", "111 100 101",
                "120 100 100", "121 100 99", "121 100 101", "122 100 100"]:
        run(f"data merge block {pos} {{Tickets:1}}")
    for pos in ["130 100 100", "131 100 99"]:
        run(f"data merge block {pos} {{Tickets:8}}")

    print("\n等待 9 秒（约 4 个回合）...")
    time.sleep(9.0)

    run("pearlsignal status")
    run("pearlsignal selftest")
    run("execute as @e[type=item] run data get entity @s Item")
    run("data get block 101 100 100 Damaged")
    run("data get block 111 100 100 Damaged")
    run("data get block 131 100 100 Broken")
    run("data get block 131 100 100 Overload")
    rcon.close()

    def result_of(command):
        for cmd, result in log:
            if cmd == command:
                return result
        return ""

    items = result_of("execute as @e[type=item] run data get entity @s Item")
    damaged_a = result_of("data get block 101 100 100 Damaged")
    damaged_b = result_of("data get block 111 100 100 Damaged")
    broken_c = result_of("data get block 131 100 100 Broken")
    overload_c = result_of("data get block 131 100 100 Overload")
    selftest = result_of("pearlsignal selftest")

    total_pearls = sum(int(m) for m in re.findall(r"count:\s*(\d+)", items))
    has_three = "count: 3" in items

    results = [
        ("类型1 阈值2：n=2 产出 1 颗", "count: 1" in items),
        ("类型2 阈值4：n=4 产出 3 颗", has_three),
        ("n=3 不产珠 + 断路不转发（珍珠总数应为 7）", total_pearls == 7),
        ("基础传输必发（p=0 时信号仍能传到下游）", total_pearls == 7),
        ("机器确实进入断路", "1b" in broken_c),
        ("断路仍在累计过载", overload_c.strip().split(": ")[-1] not in ("0", "1")),
        ("末端机器不损坏（无出口只丢弃）", "0b" in damaged_a and "0b" in damaged_b),
        ("/pearlsignal selftest 通过", "自检通过" in selftest),
    ]
    print("\n==== 结果 ====")
    failed = 0
    for name, ok in results:
        print(("PASS  " if ok else "FAIL  ") + name)
        failed += 0 if ok else 1
    print(f"\n{len(results) - failed}/{len(results)} 通过（珍珠总数 {total_pearls}）")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
