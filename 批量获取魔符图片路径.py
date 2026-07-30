import os
import json

# 模型文件列表
models = [
    "effect_add_mana",
    "effect_heavy_strike",
    "effect_light_strike",
    "effect_damage_boost",
    "effect_spell_to_power"
]

# 模板
template = {
    "parent": "minecraft:item/generated",
    "textures": {
        "layer0": "ars_noita_addition:item/{}"
    }
}

output_dir = "src/main/resources/assets/ars_noita_addition/models/item/"
os.makedirs(output_dir, exist_ok=True)

for model in models:
    file_path = os.path.join(output_dir, f"{model}.json")
    content = template.copy()
    content["textures"]["layer0"] = f"ars_noita_addition:item/{model}"
    
    with open(file_path, "w", encoding="utf-8") as f:
        json.dump(content, f, indent=2)
    
    print(f"生成: {model}.json")