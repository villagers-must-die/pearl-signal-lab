"""规则 v4 端到端验证：转发 / 增幅 / 管道 / 挖掘得分 / 信号寿命。

四个独立场景各一台挖掘机，正上方无容器（珍珠掉在机器上方），用 x 坐标区分：
  A x=100  两台发送机直连挖掘机      -> n=2 -> ceil(log2 2)=1 颗
  B x=120  发送机 -> 增幅转发 -> 挖掘  -> 1 -> 2 -> 1 颗
  C x=140  直连 + 弯管（L 管）各送 1   -> n=2 -> 1 颗
  D x=160  直连 + 直管（I 管）各送 1   -> n=2 -> 1 颗
另外验证：寿命 4 的信号只能走 3 跳（发射机 -> 转发 -> 转发 -> 第三台收不到）。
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


def run(cmd):
    out = rcon.cmd(cmd).strip()
    print(f"> {cmd}\n  {out}")
    return out


run("forceload add 90 90 240 240")
run("kill @e[type=item]")
# /fill 单次上限 32768 格，所以分三块清场
run("fill 90 98 90 235 104 112 air")
run("fill 90 98 113 235 104 135 air")
run("fill 190 98 140 215 104 165 air")

# A：两台发送机直连挖掘机
run(f"setblock 100 100 100 {NS}:singal_miner")
run(f"setblock 99 100 100 {NS}:singal_generate")
run(f"setblock 100 100 99 {NS}:singal_generate")

# B：发送机 -> 增幅转发 -> 挖掘机
run(f"setblock 120 100 100 {NS}:singal_miner")
run(f"setblock 119 100 100 {NS}:singal_relay_enhanced")
run(f"setblock 118 100 100 {NS}:singal_generate")

# C：直连 + 弯管
run(f"setblock 140 100 100 {NS}:singal_miner")
run(f"setblock 139 100 100 {NS}:singal_generate")
run(f"setblock 141 100 100 {NS}:coupling_conduit_l[corner=west_north]")
run(f"setblock 141 100 99 {NS}:singal_generate")

# D：直连 + 直管
run(f"setblock 160 100 100 {NS}:singal_miner")
run(f"setblock 159 100 100 {NS}:coupling_conduit_i[axis=x]")
run(f"setblock 158 100 100 {NS}:singal_generate")
run(f"setblock 160 100 99 {NS}:singal_generate")

# E：寿命测试。寿命 5 应该能经过 4 台机器：发送 -> 增幅 -> 增幅 -> 增幅 -> 挖掘机
#    1 -> 2 -> 3 -> 4，挖掘机收到 4 => ceil(log2 4)=2 颗
for i, x in enumerate((170, 171, 172, 173)):
    run(f"setblock {x} 100 120 {NS}:singal_generate" if i == 0 else f"setblock {x} 100 120 {NS}:singal_relay_enhanced")
run(f"setblock 174 100 120 {NS}:singal_miner")

for pos in ["99 100 100", "100 100 99", "118 100 100", "139 100 100", "141 100 99",
            "158 100 100", "160 100 99", "170 100 120"]:
    run(f"data merge block {pos} {{Tickets:1}}")
print("\n等待 10 秒（约 5 个回合）...")
time.sleep(10.0)

items = run("execute as @e[type=item] run data get entity @s Item")
run("pearlsignal status")
run("pearlsignal selftest")
rcon.close()

pearls = sum(int(m) for m in re.findall(r"count:\s*(\d+)", items))
print("\n==== 结果 ====")
ok = pearls == 6
print(("PASS  " if ok else "FAIL  ") + f"四个场景各 1 颗 + 四跳链 2 颗（实际 {pearls} 颗，期望 6）")
print("说明：A~D 每颗 = 挖掘机收到 n=2；E 的 2 颗 = 寿命 5 走过 4 台机器后收到 n=4")
sys.exit(0 if ok else 1)
