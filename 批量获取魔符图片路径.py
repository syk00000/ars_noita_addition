import os
import json

# 纹理文件夹路径
texture_dir = "src/main/resources/assets/ars_noita_addition/textures/item"
output_dir = "src/main/resources/assets/ars_noita_addition/models/item"

# 确保输出目录存在
os.makedirs(output_dir, exist_ok=True)

# 扫描纹理文件夹，获取所有 .png 文件
models = []
for file in os.listdir(texture_dir):
    if file.endswith(".png") and not file.endswith(".png.mcmeta"):
        model_name = file[:-4]
        models.append(model_name)

print(f"找到 {len(models)} 个纹理文件: {models}")

# 模板
template = {
    "parent": "minecraft:item/generated",
    "textures": {
        "layer0": "ars_noita_addition:item/{}"
    }
}

for model in models:
    file_path = os.path.join(output_dir, f"{model}.json")
    content = template.copy()
    content["textures"]["layer0"] = f"ars_noita_addition:item/{model}"
    
    with open(file_path, "w", encoding="utf-8") as f:
        json.dump(content, f, indent=2)
    
    print(f"生成: {model}.json")

print("所有模型文件生成完成！")