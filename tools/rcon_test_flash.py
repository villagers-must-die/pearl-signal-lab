"""机器状态机验证。

  * 转发信号机：standby（待机） / light（发送后闪光 10 tick + 光照 7）
  * 挖掘信号机：closed（待机） / open（产出珍珠后开启 20 tick）

两项都是「只在真正发生时切换」，到点自动复位。
"""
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


def has_state(pos, block, state):
    x, y, z = pos
    out = run(f"execute if block {x} {y} {z} {NS}:{block}[{state}]")
    return "Test passed" in out


def poll(targets, seconds):
    """返回每个目标在这段时间内是否被观察到处于预期状态。"""
    seen = {name: False for name in targets}
    end = time.time() + seconds
    while time.time() < end:
        for name, (pos, block, state) in targets.items():
            if not seen[name] and has_state(pos, block, state):
                seen[name] = True
        time.sleep(0.1)
    return seen


def wait_for_state(pos, block, state, timeout=3.0):
    """闪光只有 0.5 秒，任意时刻直接查会随机落进闪光窗口，所以轮询等待。"""
    end = time.time() + timeout
    while time.time() < end:
        if has_state(pos, block, state):
            return True
        time.sleep(0.1)
    return False


run("forceload add -20 -20 60 60")
run("fill -15 98 -15 40 104 15 air")

# 转发机：发射机 -> 转发机 -> 挖掘机
run(f"setblock 0 100 0 {NS}:singal_generate")
run(f"setblock 1 100 0 {NS}:singal_relay")
run(f"setblock 2 100 0 {NS}:singal_miner")

# 增幅转发机：发射机 -> 增幅转发机 -> 挖掘机（同样应有 standby/light）
run(f"setblock 20 100 0 {NS}:singal_generate")
run(f"setblock 21 100 0 {NS}:singal_relay_enhanced")
run(f"setblock 22 100 0 {NS}:singal_miner")

# 挖掘机：两台发射机直连，保证每回合都产珠
run(f"setblock 10 100 0 {NS}:singal_miner")
run(f"setblock 9 100 0 {NS}:singal_generate")
run(f"setblock 10 100 -1 {NS}:singal_generate")

time.sleep(0.3)
print("初始状态：")
for label, pos, block, state in [
    ("转发机 standby", (1, 100, 0), "singal_relay", "standby=true,light=false"),
    ("增幅转发机 standby", (21, 100, 0), "singal_relay_enhanced", "standby=true,light=false"),
    ("挖掘机 closed", (10, 100, 0), "singal_miner", "closed=true,open=false"),
]:
    ok = has_state(pos, block, state)
    print(f"  {label}: {ok}")
    if not ok:
        failures.append(f"初始 {label} 不成立")

run("data merge block 0 100 0 {Tickets:8}")
run("data merge block 20 100 0 {Tickets:8}")
run("data merge block 9 100 0 {Tickets:8}")
run("data merge block 10 100 -1 {Tickets:8}")

print("\n轮询 8 秒（每 100ms）...")
seen = poll({
    "singal_relay light": ((1, 100, 0), "singal_relay", "light=true"),
    "singal_relay_enhanced light": ((21, 100, 0), "singal_relay_enhanced", "light=true"),
    "singal_miner open": ((10, 100, 0), "singal_miner", "open=true"),
}, 8.0)
for name, ok in seen.items():
    print(f"  观察到 {name}: {ok}")
    if not ok:
        failures.append(f"从未观察到 {name}")

print("\n复位检查（3 秒内应观察到回到待机）：")
for label, pos, block, state in [
    ("转发机回到 standby", (1, 100, 0), "singal_relay", "standby=true,light=false"),
    ("增幅转发机回到 standby", (21, 100, 0), "singal_relay_enhanced", "standby=true,light=false"),
    ("挖掘机回到 closed", (10, 100, 0), "singal_miner", "closed=true,open=false"),
]:
    ok = wait_for_state(pos, block, state)
    print(f"  {label}: {ok}")
    if not ok:
        failures.append(f"{label} 失败")

# 互不串状态
cross = [
    ("转发机不会 open", has_state((1, 100, 0), "singal_relay", "open=true")),
    ("挖掘机不会 light", has_state((10, 100, 0), "singal_miner", "light=true")),
    ("增幅机不会 open", has_state((21, 100, 0), "singal_relay_enhanced", "open=true")),
]
for label, bad in cross:
    print(f"  {label}: {not bad}")
    if bad:
        failures.append(label)

run("kill @e[type=item]")
rcon.close()
print("\n==== 结果 ====")
if failures:
    for f in failures:
        print("FAIL", f)
    sys.exit(1)
print("PASS  standby/light 与 closed/open 状态机均符合预期")
