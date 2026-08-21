import os, re

svgs = {}
for f in os.listdir("miuix-svgs"):
    if f.endswith(".svg"):
        with open(f"miuix-svgs/{f}", 'r', encoding='utf-8') as fh:
            svgs[f.replace(".svg", "")] = fh.read()

def svg_img(name, size=18):
    return f'<img src="miuix-svgs/{name}.svg" width="{size}" height="{size}" style="display:inline-block;vertical-align:middle">'

chevron = svg_img("ChevronForward", 16)
back = svg_img("Back", 20)
more_icon = svg_img("More", 20)
selectall_icon = svg_img("SelectAll", 20)
checkbox_empty = svg_img("CheckboxEmpty", 22)
checkbox_checked = svg_img("CheckboxChecked", 22)

def row(icon, bg, label, desc, right=chevron):
    return f'<div class="row"><div class="ri {bg}">{svg_img(icon, 18)}</div><div class="rt"><div class="rl">{label}</div><div class="rd">{desc}</div></div><div class="rr">{right}</div></div>'

def sub_item_val(label, value):
    return f'<div class="si"><span class="sl">{label}</span><span class="sv">{value}</span></div>'

html = []
html.append('''<!DOCTYPE html>
<html lang="zh-CN"><head><meta charset="UTF-8">
<title>Words 设置页布局预览</title>
<style>
*{margin:0;padding:0;box-sizing:border-box}
body{font-family:-apple-system,"MiSans",sans-serif;padding:32px;max-width:400px;margin:0 auto;
  --bg:#F5F5F5;--card:#FFF;--text:#1D1D1F;--text2:#86868B;--border:#F2F2F7;--gray:#C7C7CC;
  --blue:#007AFF;--green:#34C759;--orange:#FF9500;--purple:#AF52DE;--dkgray:#8E8E93;--red:#FF3B30;
  background:var(--bg);color:var(--text)}
body.dark{
  --bg:#000;--card:#1C1C1E;--text:#F5F5F7;--text2:#98989D;--border:#2C2C2E;--gray:#636366;
  --blue:#0A84FF;--green:#30D158;--orange:#FF9F0A;--purple:#BF5AF2;--dkgray:#636366;--red:#FF453A}
h1{font-size:20px;margin-bottom:24px}
.toggle{position:fixed;top:20px;right:20px;padding:8px 16px;border-radius:20px;border:1px solid var(--gray);background:var(--card);color:var(--text);font-size:13px;cursor:pointer;z-index:100}
.card{background:var(--card);border-radius:20px;margin-bottom:12px;overflow:hidden;box-shadow:0 1px 3px rgba(0,0,0,0.06)}
.row{display:flex;align-items:center;padding:14px 20px;border-bottom:1px solid var(--border);gap:12px}
.row:last-child{border-bottom:none}
.ri{width:28px;height:28px;display:flex;align-items:center;justify-content:center;border-radius:8px;flex-shrink:0}
.rt{flex:1}
.rl{font-size:16px}
.rd{font-size:12px;color:var(--text2);margin-top:2px}
.rr{color:var(--gray)}
.bb{background:var(--blue)}.bo{background:var(--orange)}.bg{background:var(--green)}.bp{background:var(--purple)}.bk{background:var(--dkgray)}
.sec{margin-top:28px}
.st{font-size:13px;color:var(--text2);margin-bottom:8px;font-weight:bold}
.sp{background:var(--card);border-radius:16px;padding:16px 20px;margin-top:8px;box-shadow:0 1px 3px rgba(0,0,0,0.06)}
.sp h3{font-size:16px;margin-bottom:12px;display:flex;align-items:center;gap:8px}
.si{display:flex;align-items:center;justify-content:space-between;padding:12px 0;border-bottom:1px solid var(--border)}
.si:last-child{border-bottom:none}
.sl{font-size:15px}
.sv{font-size:14px;color:var(--blue)}
.sd{font-size:12px;color:var(--text2)}
.note{font-size:12px;color:var(--text2);margin-top:20px;line-height:1.6}
.topbar-right{display:flex;align-items:center;gap:16px}
.cb-row{display:flex;align-items:center;justify-content:space-between;padding:12px 0;border-bottom:1px solid var(--border)}
</style></head><body>

<button class="toggle" onclick="document.body.classList.toggle('dark');this.textContent=document.body.classList.contains('dark')?'浅色模式':'深色模式'">深色模式</button>''')

html.append('<h1>设置</h1>')
html.append('<div class="card">')
html.append(row("Translate", "bb", "词书管理", "导入和管理背诵词书"))
html.append('</div>')
html.append('<div class="card">')
html.append(row("Playlist", "bg", "每次学习组数", "当前：20 组/次"))
html.append(row("Tune", "bp", "默认学习模式", "当前：阅读"))
html.append(row("VolumeUp", "bo", "发音设置", "当前：美式发音"))
html.append('</div>')
html.append('<div class="card">')
html.append(row("Favorites", "bo", "生词本", "管理和背诵收藏的单词"))
html.append('</div>')
html.append('<div class="card">')
html.append(row("Theme", "bk", "深色模式", "跟随系统"))
html.append('</div>')
html.append('<div class="card">')
html.append(row("Info", "bb", "关于", "Words v1.0.0 · 安遥 Justup No."))
html.append('</div>')

html.append('<div class="sec"><h2 class="st">词书管理 → 二级页面</h2>')
html.append('<div class="sp">')
html.append(f'<h3>{back} 词书管理</h3>')
for name, groups, progress in [("CET-4 核心词汇", "120", "已学习 45 组"), ("GRE 词汇精选", "80", "未开始"), ("第二章基础词汇", "35", "已学习 35 组")]:
    html.append(f'<div class="si"><div style="display:flex;align-items:center;gap:10px">{svg_img("Notes", 20)}<div><div class="sl">{name}</div><div class="sd">{groups} 组 · {progress}</div></div></div><div class="rr">{chevron}</div></div>')
html.append(f'<div style="padding:12px 0">{row("ConvertFile", "bg", "导入词书", "支持 .xlsx / .xls 格式", "")}</div>')
html.append('</div></div>')

html.append('<div class="sec"><h2 class="st">学习设置 → 二级页面</h2>')
html.append('<div class="sp">')
html.append(f'<h3>{back} 学习设置</h3>')
html.append(sub_item_val("每次学习组数", "20 组"))
html.append(sub_item_val("默认学习模式", "阅读"))
html.append(sub_item_val("发音口音", "美式"))
html.append('<div class="si"><span class="sl">自动发音</span><div style="width:20px;height:20px;border-radius:50%;background:var(--blue)"></div></div>')
html.append('</div></div>')

html.append('<div class="sec"><h2 class="st">生词本 → 普通模式</h2>')
html.append('<div class="sp">')
html.append(f'<div class="si" style="border:none;padding:4px 0"><h3 style="margin:0">{back} 生词本</h3><div class="topbar-right">{more_icon}</div></div>')
words = [("abandon", "/əˈbændən/", "v.放弃，抛弃"), ("elaborate", "/ɪˈlæbərət/", "adj.精心制作的"), ("accommodate", "/əˈkɒmədeɪt/", "v.容纳；适应")]
for w, p, d in words:
    html.append(f'<div class="si"><div><div class="sl">{w}</div><div class="sd">{p} · {d}</div></div></div>')
html.append('</div></div>')

html.append('<div class="sec"><h2 class="st">生词本 → 编辑模式</h2>')
html.append('<div class="sp">')
html.append(f'<div class="si" style="border:none;padding:4px 0"><h3 style="margin:0">{back} 生词本</h3><div class="topbar-right"><span style="display:flex;align-items:center;gap:14px"><span style="display:flex;align-items:center;gap:4px;font-size:14px">{svg_img("Delete", 18)} 删除</span>{selectall_icon}</span></div></div>')
for i, (w, p, d) in enumerate(words):
    cb = checkbox_checked if i == 0 else checkbox_empty
    html.append(f'<div class="cb-row"><span class="sl">{w}</span><div style="display:flex;align-items:center;gap:12px"><span class="sd">{p}</span>{cb}</div></div>')
html.append('</div></div>')

html.append('<div class="sec"><h2 class="st">生词本 → 删除确认弹窗</h2>')
html.append('<div class="sp" style="position:relative;min-height:300px">')
html.append(f'<div class="si" style="border:none;padding:4px 0"><h3 style="margin:0">{back} 生词本</h3><div class="topbar-right"><span style="display:flex;align-items:center;gap:14px"><span style="display:flex;align-items:center;gap:4px;font-size:14px">{svg_img("Delete", 18)} 删除</span>{selectall_icon}</span></div></div>')
html.append('<div style="position:absolute;inset:0;background:rgba(0,0,0,0.4);border-radius:16px;display:flex;align-items:flex-end;justify-content:center;padding-bottom:20px">')
html.append('<div style="background:var(--card);border-radius:20px 20px 16px 16px;padding:24px 20px;width:calc(100% - 32px);text-align:center">')
html.append('<div style="font-size:16px;font-weight:bold;margin-bottom:8px">确认删除</div>')
html.append('<div style="font-size:14px;color:var(--text2);margin-bottom:20px">确定要删除选中的单词吗？</div>')
html.append('<div style="display:flex;gap:12px">')
html.append('<button style="flex:1;padding:12px;border-radius:12px;border:none;font-size:15px;background:var(--border);color:var(--text)">取消</button>')
html.append('<button style="flex:1;padding:12px;border-radius:12px;border:none;font-size:15px;background:var(--red);color:#FFF">删除</button>')
html.append('</div></div></div></div></div>')

html.append('<div class="sec"><h2 class="st">深色模式 → 二级页面</h2>')
html.append('<div class="sp">')
html.append(f'<h3>{back} 深色模式</h3>')
html.append('<div style="background:var(--border);border-radius:16px;padding:4px;margin-top:8px">')
for label, active in [("关闭", False), ("跟随系统", True), ("开启", False)]:
    check = f'<span style="color:var(--blue);font-size:18px">✓</span>' if active else ''
    tc = "var(--blue)" if active else "var(--text)"
    bg = "background:var(--card);" if active else ""
    html.append(f'<div style="display:flex;align-items:center;justify-content:space-between;padding:12px 16px;border-radius:12px;{bg}"><span style="font-size:15px;color:{tc}">{label}</span>{check}</div>')
html.append('</div></div></div>')

html.append('<div class="sec"><h2 class="st">关于 → 二级页面</h2>')
html.append('<div class="sp">')
html.append(f'<h3>{back} 关于</h3>')
html.append('<div style="text-align:center;padding:20px 0"><div style="font-size:28px;font-weight:bold;margin-bottom:4px">Words</div><div style="font-size:14px;color:var(--text2)">v1.0.0</div></div>')
html.append(f'<div class="si"><span class="sl">GitHub 仓库</span><div class="rr">{chevron}</div></div>')
html.append(sub_item_val("作者", "安遥 Justup No."))
html.append(f'<div class="si"><span class="sl">开源许可</span><div class="rr">{chevron}</div></div>')
html.append('</div></div>')

html.append('<div class="sec"><h2 class="st">底部导航栏</h2>')
html.append('<div style="background:#E8E8ED;border-radius:28px;padding:12px 20px;display:flex;justify-content:space-around;align-items:center">')
for icon, label, active in [("Home", "首页", True), ("Recent", "统计", False), ("SettingsFilled", "设置", False)]:
    color = "#007AFF" if active else "#86868B"
    html.append(f'<div style="display:flex;flex-direction:column;align-items:center;gap:4px">{svg_img(icon, 22)}<span style="font-size:11px;color:{color}">{label}</span></div>')
html.append('</div></div>')

all_icons = [
    ("底部导航-首页", "Home"), ("底部导航-统计", "Recent"), ("底部导航-设置", "SettingsFilled"),
    ("首页-学习", "Edit"), ("首页-复习", "Refresh"),
    ("收藏", "Favorites"), ("已收藏", "FavoritesFill"),
    ("发音", "VolumeUp"), ("搜索", "Search"), ("清除", "Close"),
    ("复制", "Copy"), ("箭头", "ChevronForward"), ("返回", "Back"), ("添加", "Add"),
    ("More菜单", "More"), ("删除", "Delete"), ("全选", "SelectAll"),
    ("复选框(空)", "CheckboxEmpty"), ("复选框(选中)", "CheckboxChecked"),
    ("设置-词书管理", "Translate"), ("设置-更换词书", "ConvertFile"),
    ("设置-每次学习组数", "Playlist"), ("设置-默认学习模式", "Tune"),
    ("设置-发音", "VolumeUp"), ("设置-生词本", "Favorites"),
    ("设置-深色模式", "Theme"), ("设置-关于", "Info"),
    ("词书列表项", "Notes"),
]

html.append('<div class="sec"><h2 class="st">全部图标</h2>')
html.append('<div style="background:var(--card);border-radius:16px;padding:16px 20px;box-shadow:0 1px 3px rgba(0,0,0,0.06)">')
html.append('<table style="width:100%;border-collapse:collapse;font-size:13px">')
html.append('<tr style="border-bottom:1px solid var(--border)"><th style="text-align:left;padding:8px 0;color:var(--text2)">用途</th><th style="text-align:left;padding:8px 0;color:var(--text2)">图标</th><th style="text-align:left;padding:8px 0;color:var(--text2)">名称</th></tr>')
for label, icon in all_icons:
    html.append(f'<tr style="border-bottom:1px solid var(--border)"><td style="padding:6px 0">{label}</td><td style="padding:6px 0">{svg_img(icon, 18)}</td><td style="padding:6px 0;color:var(--text2)">{icon}</td></tr>')
html.append('</table></div></div>')

html.append('<div class="note"><strong>点击右上角按钮切换深色/浅色模式</strong></div>')
html.append('</body></html>')

with open('icon-preview.html', 'w', encoding='utf-8') as f:
    f.write('\n'.join(html))
print("Done")
