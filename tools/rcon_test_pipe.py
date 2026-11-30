"""管道网络验证（规则 v4.1：管道是可选串、可分支的中转站）。

场景：
  A. 连通性：机器1 ─ 管 ─ 管 ─ 机器2，两端端口都应打开
  B. 功能：两节管道串联能把信号送到下游（下游另有 1 个直连来源 -> 共 2 个 -> 1 颗珍珠）
  C. 双路径：一台发送机通过两条不同路径连到同一台挖掘机 -> 挖掘机收到 2 个 -> 1 颗珍珠
"""
import re
import sys
import time

sys.path.insert(0, r"D:\vmdiepearlsignallab\tools")
from rcon_test import Rcon, HOST, PORT, PASSWORD, wait_for_port

NS = "vmdiepearlsignallab"
if not wait_for_port():
    print("FAIL: RCON 端口没有起来")
    sys.exit(1)
rcon = Rcon(HOST, PORT, PASSWORD)
failures = []


def run(cmd):
    return rcon.cmd(cmd).strip()


def check(name, expr, expect=True):
    out = run(f"execute if block {expr}")
    ok = "Test passed" in out
    if ok != expect:
        failures.append(f"{name}: 期望 {'通过' if expect else '失败'}，实际 {out!r}")
        print(f"  FAIL {name}  -> {out!r}")
    else:
        print(f"  ok   {name}")


run("forceload add -20 -20 60 60")
run("kill @e[type=item]")
run("fill -15 98 -15 50 104 15 air")

print("== A. 两节管道串联：机器1 - 管 - 管 - 机器2 ==")
run(f"setblock 0 100 0 {NS}:singal_miner")
run(f"setblock 1 100 0 {NS}:coupling_conduit_i[axis=x]")
run(f"setblock 2 100 0 {NS}:coupling_conduit_i[axis=x]")
run(f"setblock 3 100 0 {NS}:singal_generate")
time.sleep(0.2)
check("机器1 东侧端口打开", f"0 100 0 {NS}:singal_miner[link_east=true]", True)
check("机器2 西侧端口打开", f"3 100 0 {NS}:singal_generate[link_west=true]", True)

print("== B. 串联功能：再加一个直连来源，挖掘机应收到 2 个 ==")
run(f"setblock 0 100 -1 {NS}:singal_generate")
run("data merge block 3 100 0 {Tickets:1}")
run("data merge block 0 100 -1 {Tickets:1}")

print("== C. 双路径：一台发送机经两条路径到同一台挖掘机 ==")
run(f"setblock 12 100 0 {NS}:singal_miner")
run(f"setblock 11 100 0 {NS}:coupling_conduit_i[axis=x]")          # 路径1：西侧一格
run(f"setblock 10 100 0 {NS}:singal_generate")
run(f"setblock 10 100 -1 {NS}:coupling_conduit_l[corner=east_south]")  # 路径2：绕北面
run(f"setblock 11 100 -1 {NS}:coupling_conduit_i[axis=x]")
run(f"setblock 12 100 -1 {NS}:coupling_conduit_l[corner=south_west]")
run("data merge block 10 100 0 {Tickets:1}")
time.sleep(0.2)
check("发送机北侧端口打开（第二条路径）", f"10 100 0 {NS}:singal_generate[link_north=true]", True)
check("挖掘机北侧端口打开（第二条路径）", f"12 100 0 {NS}:singal_miner[link_north=true]", True)

print("\n等待 8 秒（约 4 个回合，信号要走进管道网络）...")
time.sleep(8.0)

items = run("execute as @e[type=item] run data get entity @s Item")
pearls = sum(int(m) for m in re.findall(r"count:\s*(\d+)", items))
run("kill @e[type=item]")

print("\n==== 结果 ====")
print(f"两处挖掘机各应产 1 颗，实际 {pearls} 颗")
if pearls != 2:
    failures.append(f"功能测试：期望 2 颗珍珠，实际 {pearls}")
rcon.close()

if failures:
    for f in failures:
        print("FAIL", f)
    sys.exit(1)
print("PASS  管道网络（串联 + 双路径）全部符合预期")
