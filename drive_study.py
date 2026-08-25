# -*- coding: utf-8 -*-
"""Drive the study choice flow via ADB to reach spelling mode and trigger Enter crash."""
import subprocess, re, sys, time, os
sys.stdout.reconfigure(encoding='utf-8', errors='replace')

ADB = r"C:/Users/PC/AppData/Local/Android/Sdk/platform-tools/adb.exe"
VIEW = r"d:/Users/PC/Documents/AI workspace/apps/Words/view.xml"

# Known word -> correct definition map for the use group (from the xlsx)
DEFS = {
    "use": "v. 使用 n. 使用",
    "misuse": "v. 误用，滥用",
    "user": "n. 用户",
    "usage": "n. 用法；用量",
    "useful": "adj. 有用的",
    "useless": "adj. 无用的",
}

def adb(*args):
    subprocess.run([ADB] + list(args), check=True, capture_output=True)

def dump():
    subprocess.run([ADB, "shell", "uiautomator dump /sdcard/view.xml"], capture_output=True)
    subprocess.run([ADB, "pull", "/sdcard/view.xml", VIEW], capture_output=True)
    with open(VIEW, encoding="utf-8", errors="replace") as f:
        return f.read()

def get_texts_bounds(xml):
    # text="..." ... bounds="[x1,y1][x2,y2]"
    items = []
    for m in re.finditer(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml):
        text, x1, y1, x2, y2 = m.group(1), *map(int, m.groups()[1:])
        if text.strip():
            items.append((text, (x1 + x2) // 2, (y1 + y2) // 2))
    return items

def tap(x, y):
    adb("shell", f"input tap {x} {y}")
    time.sleep(0.7)

def main():
    step = 0
    max_steps = 40
    while step < max_steps:
        xml = dump()
        items = get_texts_bounds(xml)
        texts = [t for t, _, _ in items]
        # Detect phase
        joined = "|".join(texts)
        if "认识这个单词吗" in joined:
            # KNOW phase: tap 认识
            for t, x, y in items:
                if t == "认识":
                    tap(x, y); print(f"[{step}] KNOW: 认识"); step += 1; break
            continue
        if "下一词" in joined and not any("v. " in t or "n. " in t or "adj. " in t or "adv. " in t for t in texts):
            continue
        if "拼写完成" in joined:
            print("REACHED: 拼写完成 (spelling done, choice pending)")
            # tap 去选义 if present
            for t, x, y in items:
                if t == "去选义":
                    tap(x, y); print("  tapped 去选义"); time.sleep(1)
            step += 1; continue
        # Find the big word (largest bounding box height among non-option texts)
        # The word is shown above options. Look for word text matching known DEFS
        current_word = None
        for t, x, y in items:
            if t in DEFS and "·" not in t and "词" not in t and "组" not in t:
                current_word = t
                break
        if current_word is None:
            # maybe it's a derivative not in map; print state
            print(f"[{step}] current word not found. texts={texts[:12]}")
            step += 1; time.sleep(1); continue
        correct_def = DEFS[current_word]
        # Find option matching correct_def
        option_found = None
        for t, x, y in items:
            if t == correct_def:
                option_found = (x, y); break
        if option_found is None:
            print(f"[{step}] correct def '{correct_def}' not found. texts={texts[:12]}")
            step += 1; time.sleep(1); continue
        ox, oy = option_found
        # Tap option
        tap(ox, oy)
        # tap 下一词
        next_found = False
        xml = dump()
        for t, x, y in get_texts_bounds(xml):
            if t == "下一词":
                tap(x, y); next_found = True; break
        print(f"[{step}] {current_word} -> tapped correct + 下一词")
        step += 1
        time.sleep(0.5)
    print("DONE stepping")

if __name__ == "__main__":
    main()
