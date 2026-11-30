"""规则 v4 的资源生成器：3 种机器（含 2 个变体）+ 2 种管道 + 珍珠券。

只生成缺失的贴图（贴图由作者维护），JSON 每次重写。
"""
import json
import os
import random

from PIL import Image

NS = "vmdiepearlsignallab"
ROOT = r"D:\vmdiepearlsignallab\src\main\resources"
ASSETS = os.path.join(ROOT, "assets", NS)
DATA = os.path.join(ROOT, "data", NS)

MACHINES = {
    "singal_relay": (0x35, 0xD6, 0xE8),
    "singal_relay_enhanced": (0x2E, 0x9F, 0xD0),
    "singal_miner": (0x6F, 0xD4, 0x4E),
    "singal_generate": (0xF0, 0x62, 0x92),
    "singal_generate_extend": (0xC2, 0x4B, 0x9A),
}
PIPES = ["coupling_conduit_i", "coupling_conduit_l"]
ALL_BLOCKS = list(MACHINES) + PIPES


def ensure(path):
    os.makedirs(path, exist_ok=True)


def write_json(path, obj):
    ensure(os.path.dirname(path))
    with open(path, "w", encoding="utf-8") as handle:
        json.dump(obj, handle, indent=2, ensure_ascii=False)
        handle.write("\n")


def save_texture(path, img):
    """贴图由作者维护：已存在就不覆盖。"""
    if os.path.exists(path):
        return
    ensure(os.path.dirname(path))
    img.save(path)


# ---------------------------------------------------------------- 贴图
def machine_texture(accent):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    base, light, dark, inner = (0x36, 0x3B, 0x42), (0x4C, 0x54, 0x5E), (0x23, 0x27, 0x2C), (0x2C, 0x31, 0x38)
    for y in range(16):
        for x in range(16):
            px[x, y] = base
    for i in range(16):
        px[i, 0] = light
        px[0, i] = light
        px[i, 15] = dark
        px[15, i] = dark
    for y in range(2, 14):
        for x in range(2, 14):
            px[x, y] = inner
    for y in range(5, 11):
        for x in range(5, 11):
            px[x, y] = accent
    for y in range(6, 10):
        for x in range(6, 10):
            px[x, y] = tuple(min(255, c + 40) for c in accent)
    for y in range(7, 9):
        for x in range(7, 9):
            px[x, y] = (255, 255, 255)
    for (x, y) in [(7, 1), (8, 1), (1, 7), (1, 8), (7, 14), (8, 14), (14, 7), (14, 8)]:
        px[x, y] = (0x55, 0x5E, 0x6A)
    return img


def pipe_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = 0x6E + ((x + y) % 3) * 6
            px[x, y] = (v, v + 4, v + 8)
    return img


def ticket_texture():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    paper, ink = (0xD9, 0xCE, 0xB0), (0x5B, 0x51, 0x3A)
    for y in range(2, 14):
        for x in range(1, 15):
            px[x, y] = paper
    for x in range(1, 15):
        px[x, 2] = ink
        px[x, 13] = ink
    for y in range(2, 14):
        px[1, y] = ink
        px[14, y] = ink
    for y in range(6, 11):
        for x in range(6, 11):
            px[x, y] = (0x2E, 0x6B, 0x5E)
    for y in range(7, 10):
        for x in range(7, 10):
            px[x, y] = (0x5A, 0xB8, 0xA5)
    px[7, 7] = (0xC8, 0xF5, 0xEC)
    return img


# ---------------------------------------------------------------- 模型
def cube_model(texture):
    return {"parent": "minecraft:block/cube_all", "textures": {"all": f"{NS}:block/{texture}"}}


def straight_pipe_model():
    """沿 Z 轴的细管。"""
    return {
        "textures": {"particle": f"{NS}:block/pipe", "0": f"{NS}:block/pipe"},
        "elements": [{
            "from": [5, 5, 0], "to": [11, 11, 16],
            "faces": {
                "north": {"uv": [5, 5, 11, 11], "texture": "#0"},
                "south": {"uv": [5, 5, 11, 11], "texture": "#0"},
                "east": {"uv": [0, 5, 16, 11], "texture": "#0"},
                "west": {"uv": [0, 5, 16, 11], "texture": "#0"},
                "up": {"uv": [5, 0, 11, 16], "texture": "#0"},
                "down": {"uv": [5, 0, 11, 16], "texture": "#0"},
            },
        }],
    }


def corner_pipe_model():
    """北 + 东 两个臂在中心相接。"""
    return {
        "textures": {"particle": f"{NS}:block/pipe", "0": f"{NS}:block/pipe"},
        "elements": [
            {
                "from": [5, 5, 0], "to": [11, 11, 8],
                "faces": {
                    "north": {"uv": [5, 5, 11, 11], "texture": "#0"},
                    "east": {"uv": [0, 5, 8, 11], "texture": "#0"},
                    "west": {"uv": [0, 5, 8, 11], "texture": "#0"},
                    "up": {"uv": [5, 0, 11, 8], "texture": "#0"},
                    "down": {"uv": [5, 0, 11, 8], "texture": "#0"},
                },
            },
            {
                "from": [8, 5, 5], "to": [16, 11, 11],
                "faces": {
                    "east": {"uv": [5, 5, 11, 11], "texture": "#0"},
                    "north": {"uv": [0, 5, 8, 11], "texture": "#0"},
                    "south": {"uv": [0, 5, 8, 11], "texture": "#0"},
                    "up": {"uv": [8, 0, 16, 11], "texture": "#0"},
                    "down": {"uv": [8, 0, 16, 11], "texture": "#0"},
                },
            },
        ],
    }


# ---------------------------------------------------------------- 主流程
def main():
    ensure(os.path.join(ASSETS, "textures", "block"))
    ensure(os.path.join(ASSETS, "textures", "item"))

    # 机器贴图与模型都由作者维护，这里不再生成占位贴图
    save_texture(os.path.join(ASSETS, "textures", "item", "pearl_paper.png"), ticket_texture())

    # 挖掘工具标签（data/minecraft/tags/block）
    tag_dir = os.path.join(ROOT, "data", "minecraft", "tags", "block")
    tags = {
        "mineable/pickaxe": ALL_BLOCKS,
        "needs_iron_tool": ["singal_relay", "singal_miner", "singal_generate"],
        "needs_diamond_tool": ["singal_relay_enhanced", "singal_generate_extend"],
        "needs_stone_tool": ["coupling_conduit_i", "coupling_conduit_l"],
    }
    for tag, members in tags.items():
        write_json(os.path.join(tag_dir, tag + ".json"),
                   {"replace": False, "values": [f"{NS}:{m}" for m in members]})

    # 方块状态（所有机器都已换成作者提供的模型，逐个显式写出）
    write_json(os.path.join(ASSETS, "blockstates", "singal_relay.json"), {"variants": {
        "standby=true,light=false": {"model": f"{NS}:block/signal_relay_standby"},
        "standby=false,light=false": {"model": f"{NS}:block/signal_relay_standby"},
        "standby=true,light=true": {"model": f"{NS}:block/signal_relay_light"},
        "standby=false,light=true": {"model": f"{NS}:block/signal_relay_light"},
    }})
    write_json(os.path.join(ASSETS, "blockstates", "singal_relay_enhanced.json"), {"variants": {
        "standby=true,light=false": {"model": f"{NS}:block/signal_relay_boost_standby"},
        "standby=false,light=false": {"model": f"{NS}:block/signal_relay_boost_standby"},
        "standby=true,light=true": {"model": f"{NS}:block/signal_relay_boost_light"},
        "standby=false,light=true": {"model": f"{NS}:block/signal_relay_boost_light"},
    }})
    write_json(os.path.join(ASSETS, "blockstates", "singal_miner.json"), {"variants": {
        "closed=true,open=false": {"model": f"{NS}:block/signal_miner_closed"},
        "closed=false,open=false": {"model": f"{NS}:block/signal_miner_closed"},
        "closed=true,open=true": {"model": f"{NS}:block/signal_miner_open"},
        "closed=false,open=true": {"model": f"{NS}:block/signal_miner_open"},
    }})
    write_json(os.path.join(ASSETS, "blockstates", "singal_generate.json"),
               {"multipart": [{"apply": {"model": f"{NS}:block/signal_emitter"}}]})
    write_json(os.path.join(ASSETS, "blockstates", "singal_generate_extend.json"),
               {"multipart": [{"apply": {"model": f"{NS}:block/signal_emitter_enhanced"}}]})
    write_json(os.path.join(ASSETS, "blockstates", "coupling_conduit_i.json"), {"variants": {
        "axis=x": {"model": f"{NS}:block/pipe_straight", "y": 90},
        "axis=z": {"model": f"{NS}:block/pipe_straight"},
    }})
    write_json(os.path.join(ASSETS, "blockstates", "coupling_conduit_l.json"), {"variants": {
        "corner=north_east": {"model": f"{NS}:block/pipe_corner", "y": 0},
        "corner=east_south": {"model": f"{NS}:block/pipe_corner", "y": 90},
        "corner=south_west": {"model": f"{NS}:block/pipe_corner", "y": 180},
        "corner=west_north": {"model": f"{NS}:block/pipe_corner", "y": 270},
    }})

    # 管道模型也是作者提供的，这里不生成（方块状态仍由下面写出）

    # 物品模型（机器用其待机模型做图标；导管沿用作者的方块模型文件名）
    item_parents = {
        "singal_relay": f"{NS}:block/signal_relay_standby",
        "singal_relay_enhanced": f"{NS}:block/signal_relay_boost_standby",
        "singal_miner": f"{NS}:block/signal_miner_closed",
        "singal_generate": f"{NS}:block/signal_emitter",
        "singal_generate_extend": f"{NS}:block/signal_emitter_enhanced",
        "coupling_conduit_i": f"{NS}:block/pipe_straight",
        "coupling_conduit_l": f"{NS}:block/pipe_corner",
    }
    for name in ALL_BLOCKS:
        parent = item_parents.get(name, f"{NS}:block/{name}")
        write_json(os.path.join(ASSETS, "models", "item", f"{name}.json"), {"parent": parent})
    write_json(os.path.join(ASSETS, "models", "item", "pearl_paper.json"),
               {"parent": "minecraft:item/generated",
                "textures": {"layer0": f"{NS}:item/pearl_paper"}})

    # 战利品
    for name in ALL_BLOCKS:
        write_json(os.path.join(DATA, "loot_table", "blocks", f"{name}.json"), {
            "type": "minecraft:block",
            "pools": [{
                "rolls": 1,
                "bonus_rolls": 0,
                "entries": [{"type": "minecraft:item", "name": f"{NS}:{name}"}],
                "conditions": [{"condition": "minecraft:survives_explosion"}],
            }],
            "random_sequence": f"{NS}:blocks/{name}",
        })

    # 配方
    recipes = {
        "singal_relay": (["IRI", "RPR", "IRI"],
                  {"I": {"item": "minecraft:iron_ingot"},
                   "R": {"item": "minecraft:redstone"},
                   "P": {"item": "minecraft:ender_pearl"}}),
        "singal_relay_enhanced": (["GAG", "APA", "GAG"],
                        {"G": {"item": "minecraft:gold_ingot"},
                         "A": {"item": "minecraft:amethyst_shard"},
                         "P": {"item": "minecraft:ender_pearl"}}),
        "singal_miner": (["IDI", "DPD", "IDI"],
                  {"I": {"item": "minecraft:iron_ingot"},
                   "D": {"item": "minecraft:diamond"},
                   "P": {"item": "minecraft:ender_pearl"}}),
        "singal_generate": (["IPI", "PDP", "IPI"],
                          {"I": {"item": "minecraft:iron_ingot"},
                           "P": {"item": "minecraft:ender_pearl"},
                           "D": {"item": "minecraft:dropper"}}),
        "singal_generate_extend": (["IEI", "PDP", "IEI"],
                         {"I": {"item": "minecraft:iron_ingot"},
                          "E": {"item": "minecraft:echo_shard"},
                          "P": {"item": "minecraft:ender_pearl"},
                          "D": {"item": "minecraft:dropper"}}),
        "coupling_conduit_i": (["III", "   ", "   "],
                          {"I": {"item": "minecraft:iron_ingot"}}),
        "coupling_conduit_l": (["II ", "I  ", "   "],
                        {"I": {"item": "minecraft:iron_ingot"}}),
    }
    for name, (pattern, key) in recipes.items():
        write_json(os.path.join(DATA, "recipe", f"{name}.json"), {
            "type": "minecraft:crafting_shaped",
            "category": "redstone",
            "pattern": pattern,
            "key": key,
            "result": {"id": f"{NS}:{name}", "count": 1 if name.startswith("pipe") else 1},
        })

    write_json(os.path.join(DATA, "recipe", "pearl_paper.json"), {
        "type": "minecraft:crafting_shapeless",
        "category": "misc",
        "ingredients": [
            {"item": "minecraft:ender_pearl"},
            {"item": "minecraft:ender_pearl"},
            {"item": "minecraft:paper"},
        ],
        "result": {"id": f"{NS}:pearl_paper", "count": 1},
    })

    # 语言
    zh = {
        "itemGroup.vmdiepearlsignallab": "珍珠信号机",
        "block.vmdiepearlsignallab.singal_relay": "转发信号机",
        "block.vmdiepearlsignallab.singal_relay_enhanced": "强化转发信号机",
        "block.vmdiepearlsignallab.singal_miner": "挖掘信号机",
        "block.vmdiepearlsignallab.singal_generate": "发送信号机",
        "block.vmdiepearlsignallab.singal_generate_extend": "延长发送信号机",
        "block.vmdiepearlsignallab.coupling_conduit_i": "I型导管",
        "block.vmdiepearlsignallab.coupling_conduit_l": "L型导管",
        "block.vmdiepearlsignallab.singal_relay.desc": "接收n信号后\n向所有可用方向转发n信号",
        "block.vmdiepearlsignallab.singal_relay_enhanced.desc": "接收n信号后\n向所有可用方向转发n+1信号",
        "block.vmdiepearlsignallab.singal_miner.desc": "接收n信号后\n产出log₂n个末影珍珠\n向上取整",
        "block.vmdiepearlsignallab.singal_generate.desc": "每2秒，消耗1张珍珠券\n向一个方向发送1信号\n信号最多经过4台信号机",
        "block.vmdiepearlsignallab.singal_generate_extend.desc": "每2秒，消耗1张珍珠券\n向一个方向发送1信号\n信号最多经过6台信号机",
        "block.vmdiepearlsignallab.coupling_conduit_i.desc": "连接相对两端的信号机或是管道",
        "block.vmdiepearlsignallab.coupling_conduit_l.desc": "连接相邻两端的信号机或是管道",
        "item.vmdiepearlsignallab.pearl_paper": "珍珠券",
        "item.vmdiepearlsignallab.pearl_paper.desc": "用以记录珍珠信号，同时也是怪物们的货币",
        "item.vmdiepearlsignallab.pearl_paper.tip": "右键发送信号机投券；漏斗也可注入",
        "gui.vmdiepearlsignallab.dir.east": "东",
        "gui.vmdiepearlsignallab.dir.south": "南",
        "gui.vmdiepearlsignallab.dir.west": "西",
        "gui.vmdiepearlsignallab.dir.north": "北",
        "gui.vmdiepearlsignallab.kind.singal_relay": "转发信号机",
        "gui.vmdiepearlsignallab.kind.singal_relay_enhanced": "强化转发信号机",
        "gui.vmdiepearlsignallab.kind.singal_miner": "挖掘信号机",
        "gui.vmdiepearlsignallab.kind.singal_generate": "发送信号机（寿命 5）",
        "gui.vmdiepearlsignallab.kind.singal_generate_extend": "延长发送信号机（寿命 7）",
        "gui.vmdiepearlsignallab.ports": "端口：%s",
        "gui.vmdiepearlsignallab.in": "上回合输入：%s",
        "gui.vmdiepearlsignallab.out": "上回合输出：%s",
        "gui.vmdiepearlsignallab.tickets": "珍珠券：%s / %s",
        "vmdiepearlsignallab.configuration.roundTicks": "回合长度（tick）",
        "vmdiepearlsignallab.configuration.maxSignal": "单机单回合信号上限",
        "vmdiepearlsignallab.configuration.maxPearlsPerRound": "单机单回合产珠上限",
        "vmdiepearlsignallab.configuration.maxTickets": "珍珠券缓冲上限",
        "vmdiepearlsignallab.configuration.particles": "粒子",
        "vmdiepearlsignallab.configuration.sounds": "音效",
        "vmdiepearlsignallab.configuration.soundVolume": "音效音量倍率",
    }
    en = {
        "itemGroup.vmdiepearlsignallab": "Pearl Signal Lab",
        "block.vmdiepearlsignallab.singal_relay": "Relay Machine",
        "block.vmdiepearlsignallab.singal_relay_enhanced": "Enhanced Relay",
        "block.vmdiepearlsignallab.singal_miner": "Miner Machine",
        "block.vmdiepearlsignallab.singal_generate": "Signal Emitter",
        "block.vmdiepearlsignallab.singal_generate_extend": "Extended Emitter",
        "block.vmdiepearlsignallab.coupling_conduit_i": "I-Type Conduit",
        "block.vmdiepearlsignallab.coupling_conduit_l": "L-Type Conduit",
        "block.vmdiepearlsignallab.singal_relay.desc": "Receives n signals,\nForwards n to every open direction",
        "block.vmdiepearlsignallab.singal_relay_enhanced.desc": "Receives n signals,\nForwards n+1 to every open direction",
        "block.vmdiepearlsignallab.singal_miner.desc": "Receives n, scores ceil(log2 n), does not forward",
        "block.vmdiepearlsignallab.singal_generate.desc": "Spends 1 pearl ticket to emit a life-5 signal (4 machines)",
        "block.vmdiepearlsignallab.singal_generate_extend.desc": "Spends 1 pearl ticket to emit a life-7 signal (6 machines)",
        "block.vmdiepearlsignallab.coupling_conduit_i.desc": "Links two opposite ends (machines or conduits)",
        "block.vmdiepearlsignallab.coupling_conduit_l.desc": "Links two adjacent ends (machines or conduits)",
        "item.vmdiepearlsignallab.pearl_paper": "Pearl Ticket",
        "item.vmdiepearlsignallab.pearl_paper.desc": "Records pearl signals; also the currency of monsters",
        "item.vmdiepearlsignallab.pearl_paper.tip": "Right-click an emitter to insert; hoppers work too",
        "gui.vmdiepearlsignallab.dir.east": "E",
        "gui.vmdiepearlsignallab.dir.south": "S",
        "gui.vmdiepearlsignallab.dir.west": "W",
        "gui.vmdiepearlsignallab.dir.north": "N",
        "gui.vmdiepearlsignallab.kind.singal_relay": "Relay Machine",
        "gui.vmdiepearlsignallab.kind.singal_relay_enhanced": "Enhanced Relay",
        "gui.vmdiepearlsignallab.kind.singal_miner": "Miner Machine",
        "gui.vmdiepearlsignallab.kind.singal_generate": "Emitter (life 5)",
        "gui.vmdiepearlsignallab.kind.singal_generate_extend": "Extended Emitter (life 7)",
        "gui.vmdiepearlsignallab.ports": "Ports: %s",
        "gui.vmdiepearlsignallab.in": "Last input: %s",
        "gui.vmdiepearlsignallab.out": "Last output: %s",
        "gui.vmdiepearlsignallab.tickets": "Tickets: %s / %s",
        "vmdiepearlsignallab.configuration.roundTicks": "Round length (ticks)",
        "vmdiepearlsignallab.configuration.maxSignal": "Max signal per machine per round",
        "vmdiepearlsignallab.configuration.maxPearlsPerRound": "Max pearls per machine per round",
        "vmdiepearlsignallab.configuration.maxTickets": "Ticket buffer size",
        "vmdiepearlsignallab.configuration.particles": "Particles",
        "vmdiepearlsignallab.configuration.sounds": "Sounds",
        "vmdiepearlsignallab.configuration.soundVolume": "Sound volume multiplier",
    }
    write_json(os.path.join(ASSETS, "lang", "zh_cn.json"), zh)
    write_json(os.path.join(ASSETS, "lang", "en_us.json"), en)
    print("v4 resources generated")


if __name__ == "__main__":
    main()
