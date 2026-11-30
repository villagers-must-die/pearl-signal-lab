"""方块属性行为验证。

  * 非红石导体：火把在方块下方强力充能，旁边的红石灯不应点亮（铁块作对照必须点亮）
  * 活塞：导管可被推动；机器带方块实体，原版活塞推不动
  * 不能含水：水不会替换方块

硬度 / 爆炸抗性 / 音效 / 挖掘等级由 `BlockBehaviour.Properties` 与
`data/minecraft/tags/block/needs_*_tool.json` 决定，命令无法直接读取，这里只验证可观测行为。
"""
import sys
import time

sys.path.insert(0, r"D:\vmdiepearlsignallab\tools")
from rcon_test import Rcon, HOST, PORT, PASSWORD, wait_for_port

NS = "vmdiepearlsignallab"
ALL = ["singal_relay", "singal_relay_enhanced", "singal_miner", "singal_generate",
       "singal_generate_extend", "coupling_conduit_i", "coupling_conduit_l"]

if not wait_for_port():
    print("FAIL: RCON 未就绪")
    sys.exit(1)
rcon = Rcon(HOST, PORT, PASSWORD)
failures = []


def run(cmd):
    return rcon.cmd(cmd).strip()


def is_block(pos, block):
    x, y, z = pos
    return "Test passed" in run(f"execute if block {x} {y} {z} {block}")


def check(name, cond):
    print(("  ok   " if cond else "  FAIL ") + name)
    if not cond:
        failures.append(name)


run("forceload add -20 -20 40 40")
run("fill -10 96 -10 30 104 30 air")


def lamp_setup(z, block):
    """下方火把强力充能 -> 方块侧面放灯；敲掉上方方块强制灯重新判定。"""
    run(f"setblock 1 98 {z} minecraft:stone")
    run(f"setblock 1 99 {z} minecraft:redstone_torch")
    run(f"setblock 1 100 {z} {block}")
    run(f"setblock 0 100 {z} minecraft:redstone_lamp")
    run(f"setblock 0 101 {z} minecraft:stone")
    run(f"setblock 0 101 {z} minecraft:air")


print("== 非红石导体（对照组：铁块）==")
lamp_setup(9, "minecraft:iron_block")
time.sleep(0.8)
check("铁块导电 → 灯亮", is_block((0, 100, 9), "minecraft:redstone_lamp[lit=true]"))
for i, block in enumerate(ALL):
    lamp_setup(i, f"{NS}:{block}")
    time.sleep(0.4)
    check(f"{block} 不导电", is_block((0, 100, i), "minecraft:redstone_lamp[lit=false]"))

print("== 活塞 ==")
run("setblock 0 100 20 minecraft:piston[facing=east]")
run(f"setblock 1 100 20 {NS}:singal_relay")
run("setblock -1 100 20 minecraft:redstone_block")
time.sleep(0.8)
check("机器推不动（方块实体）", is_block((1, 100, 20), f"{NS}:singal_relay"))

run("setblock 0 100 22 minecraft:piston[facing=east]")
run(f"setblock 1 100 22 {NS}:coupling_conduit_i")
run("setblock -1 100 22 minecraft:redstone_block")
time.sleep(0.8)
check("导管也不可推动（已放弃活塞设计）", is_block((1, 100, 22), f"{NS}:coupling_conduit_i"))
check("右侧没有导管", not is_block((2, 100, 22), f"{NS}:coupling_conduit_i"))

print("== 不能含水 ==")
run(f"setblock 5 100 24 {NS}:singal_generate")
run("setblock 5 100 25 water")
time.sleep(0.6)
check("水不替换方块", is_block((5, 100, 24), f"{NS}:singal_generate"))

rcon.close()
print("\n==== 结果 ====")
if failures:
    for f in failures:
        print("FAIL", f)
    sys.exit(1)
print("PASS  方块属性行为符合预期")
