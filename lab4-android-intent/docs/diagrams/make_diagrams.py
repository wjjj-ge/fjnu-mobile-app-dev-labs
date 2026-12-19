# -*- coding: utf-8 -*-
"""画技术博客的两张原理图（PIL）：
1) 隐式 Intent 的匹配流程
2) Photo Picker 一次选图的进程间往返
输出到 D:\\Android\\_setup\\lab4_diagrams\\
"""
from PIL import Image, ImageDraw, ImageFont
import os

OUT = r"D:\Android\_setup\lab4_diagrams"
os.makedirs(OUT, exist_ok=True)

BG = (245, 246, 250)
CARD = (255, 255, 255)
LINE = (208, 213, 228)
ACCENT = (74, 85, 199)
ACCENT_DEEP = (43, 48, 104)
INK = (28, 32, 51)
GRAY = (92, 101, 119)
CODE_BG = (30, 34, 80)
CODE_TX = (214, 220, 245)
CODE_CMT = (150, 160, 230)
SOFT = (232, 235, 248)
WARN = (176, 62, 62)

FONT_REG = r"C:\Windows\Fonts\msyh.ttc"
FONT_BOLD = r"C:\Windows\Fonts\msyhbd.ttc"
FONT_MONO = r"C:\Windows\Fonts\consola.ttf"
FONT_MONO_B = r"C:\Windows\Fonts\consolab.ttf"

_cache = {}


def F(path, size):
    key = (path, size)
    if key not in _cache:
        _cache[key] = ImageFont.truetype(path, size)
    return _cache[key]


def rbox(d, xy, r, fill=CARD, outline=LINE, w=2):
    d.rounded_rectangle(xy, radius=r, fill=fill, outline=outline, width=w)


def ctext(d, cx, y, s, f, fill):
    w = d.textlength(s, font=f)
    d.text((cx - w / 2, y), s, font=f, fill=fill)


def ltext(d, x, y, s, f, fill):
    d.text((x, y), s, font=f, fill=fill)


def arrow(d, x1, y, x2, color=ACCENT, w=4, head=12):
    """水平箭头：从 x1 指向 x2"""
    d.line([(x1, y), (x2, y)], fill=color, width=w)
    sign = 1 if x2 > x1 else -1
    d.polygon([(x2, y), (x2 - sign * head, y - head * 0.62), (x2 - sign * head, y + head * 0.62)], fill=color)


# ---------------------------------------------------------------- diagram 1
W, H = 1500, 800
im = Image.new("RGB", (W, H), BG)
d = ImageDraw.Draw(im)

ltext(d, 48, 34, "图 1 · 一个隐式 Intent 是怎么被系统匹配到应用的", F(FONT_BOLD, 32), INK)
ltext(d, 48, 86, "以「打开网页」为例：ACTION_VIEW + https://www.fjnu.edu.cn + CATEGORY_BROWSABLE（Android 16 / API 36 模拟器实测）",
      F(FONT_REG, 20), GRAY)

# Box 1
b1 = (40, 150, 355, 470)
rbox(d, b1, 18)
ltext(d, 62, 168, "① App 发出隐式 Intent", F(FONT_BOLD, 22), ACCENT_DEEP)
ltext(d, 62, 212, "Action", F(FONT_REG, 16), GRAY)
ltext(d, 62, 236, "ACTION_VIEW", F(FONT_MONO_B, 22), INK)
ltext(d, 62, 284, "Data (Uri)", F(FONT_REG, 16), GRAY)
ltext(d, 62, 308, "https://", F(FONT_MONO_B, 22), INK)
ltext(d, 62, 336, "  www.fjnu.edu.cn", F(FONT_MONO_B, 22), INK)
ltext(d, 62, 384, "Category", F(FONT_REG, 16), GRAY)
ltext(d, 62, 408, "BROWSABLE", F(FONT_MONO_B, 22), INK)
ltext(d, 62, 444, "startActivity 隐式匹配默认补 DEFAULT", F(FONT_REG, 14), GRAY)

# Box 2
b2 = (410, 150, 800, 470)
rbox(d, b2, 18)
ltext(d, 432, 168, "② PackageManager", F(FONT_BOLD, 22), ACCENT_DEEP)
ltext(d, 432, 200, "遍历已安装应用的 <intent-filter>", F(FONT_BOLD, 20), ACCENT_DEEP)
items = [
    "· action：列表里有 ACTION_VIEW？",
    "· category：Intent 的每个 category",
    "   都要被声明（多写不算错）",
    "· data：scheme 是不是 https ？",
]
yy = 248
for it in items:
    ltext(d, 432, yy, it, F(FONT_REG, 18), INK)
    yy += 34
ltext(d, 432, 404, "三条都通过才算命中；", F(FONT_REG, 16), GRAY)
ltext(d, 432, 428, "任何一条不通过就跳过这个组件。", F(FONT_REG, 16), GRAY)

# Box 3
b3 = (855, 150, 1150, 470)
rbox(d, b3, 18, fill=SOFT, outline=(178, 187, 228))
ltext(d, 877, 168, "③ 命中的组件", F(FONT_BOLD, 22), ACCENT_DEEP)
ltext(d, 877, 212, "com.android.chrome/", F(FONT_MONO_B, 18), INK)
ltext(d, 877, 240, "  com.google.android", F(FONT_MONO_B, 18), INK)
ltext(d, 877, 264, "    .apps.chrome", F(FONT_MONO_B, 18), INK)
ltext(d, 877, 288, "    .IntentDispatcher", F(FONT_MONO_B, 18), INK)
ltext(d, 877, 340, "query-activities 实测：", F(FONT_REG, 16), GRAY)
ltext(d, 877, 364, "1 activities found", F(FONT_MONO_B, 18), ACCENT)
ltext(d, 877, 400, "match = 0x208000", F(FONT_MONO, 16), GRAY)
ltext(d, 877, 424, "isDefault = true", F(FONT_MONO, 16), GRAY)

# Outcome boxes (right)
outs = [
    (1195, 150, 1468, 248, "0 个候选", "抛 ActivityNotFoundException", WARN),
    (1195, 262, 1468, 360, "1 个候选", "直接启动（本例）", ACCENT),
    (1195, 374, 1468, 470, "2 个及以上", "选择器 / 默认应用", ACCENT_DEEP),
]
for x1, y1, x2, y2, h, s, col in outs:
    rbox(d, (x1, y1, x2, y2), 16, fill=CARD, outline=col, w=2)
    ctext(d, (x1 + x2) / 2, y1 + 14, h, F(FONT_BOLD, 20), col)
    ctext(d, (x1 + x2) / 2, y1 + 48, s, F(FONT_REG, 16), INK)

# arrows between boxes
arrow(d, 355, 310, 406)
arrow(d, 800, 310, 851)

# branch connector from box3 to the three outcomes
bx = 1150
d.line([(bx, 310), (1180, 310)], fill=ACCENT, width=4)
d.line([(1180, 199), (1180, 422)], fill=ACCENT, width=4)
for yy in (199, 311, 422):
    arrow(d, 1178, yy, 1192, w=4, head=9)

# terminal panel
term = (40, 512, 1460, 742)
rbox(d, term, 18, fill=CODE_BG, outline=CODE_BG)
fm = F(FONT_MONO, 21)
ltext(d, 66, 530, "$ adb shell cmd package query-activities --brief \\", fm, CODE_TX)
ltext(d, 66, 562, "    -a android.intent.action.VIEW \\", fm, CODE_TX)
ltext(d, 66, 594, "    -c android.intent.category.BROWSABLE \\", fm, CODE_TX)
ltext(d, 66, 626, "    -d https://www.fjnu.edu.cn", fm, CODE_TX)
ltext(d, 66, 668, "1 activities found:", fm, CODE_CMT)
ltext(d, 66, 700, "  com.android.chrome/com.google.android.apps.chrome.IntentDispatcher", F(FONT_MONO_B, 21), CODE_TX)

# bottom note
ctext(d, W / 2, 760, "停用 Chrome 后同一条查询返回 “No activities found”——这时 startActivity 就会抛 ActivityNotFoundException。",
      F(FONT_REG, 19), GRAY)

im.save(os.path.join(OUT, "17-intent-matching.png"))
print("saved 17", im.size)

# ---------------------------------------------------------------- diagram 2
def label_center(d, cx, cy, s, f, fill, pad_x=8, pad_y=2):
    """以 (cx, cy) 为中心画一行文字，底下垫一块背景色，压住虚线"""
    w = d.textlength(s, font=f)
    bbox = d.textbbox((0, 0), s, font=f)
    h = bbox[3] - bbox[1]
    d.rectangle([cx - w / 2 - pad_x, cy - h / 2 - pad_y, cx + w / 2 + pad_x, cy + h / 2 + pad_y], fill=BG)
    d.text((cx - w / 2, cy - h / 2 - bbox[1]), s, font=f, fill=fill)


W, H = 1500, 910
im = Image.new("RGB", (W, H), BG)
d = ImageDraw.Draw(im)

ltext(d, 48, 30, "图 2 · 一次 Photo Picker 选图在进程之间怎么走", F(FONT_BOLD, 32), INK)
ltext(d, 48, 82, "编号与正文第三节的步骤对应；应用进程只做三件事：发请求、接回调、把 URI 读成 Bitmap", F(FONT_REG, 20), GRAY)

lanes = [
    (40, 340, 190, ["PhotoPickerActivity", "我们的 App 进程"]),
    (385, 645, 515, ["ActivityResultRegistry", "androidx.activity 的契约回调"]),
    (700, 1075, 887, ["系统照片选择器", "com.google.android.providers.media.module"]),
    (1150, 1450, 1300, ["MediaProvider", "content:// 媒体库"]),
]
TOP, BOT = 130, 205
for x1, x2, cx, (t1, t2) in lanes:
    fill = SOFT if cx == 887 else CARD
    rbox(d, (x1, TOP, x2, BOT), 16, fill=fill, outline=(178, 187, 228) if cx == 887 else LINE)
    ctext(d, cx, TOP + 10, t1, F(FONT_BOLD, 20 if len(t1) < 22 else 18), ACCENT_DEEP)
    f2 = F(FONT_MONO, 13) if "com.google" in t2 else F(FONT_REG, 15)
    ctext(d, cx, TOP + 44, t2, f2, GRAY)

# lifelines
for _, _, cx, _ in lanes:
    y = BOT + 6
    while y < 800:
        d.line([(cx, y), (cx, min(y + 7, 800))], fill=(186, 192, 218), width=2)
        y += 15

L1, L2, L3, L4 = 190, 515, 887, 1300

# ① L1 -> L2
arrow(d, L1 + 6, 262, L2 - 6)
label_center(d, (L1 + L2) / 2 + 40, 240, "① onCreate 里 registerForActivityResult(PickVisualMedia)", F(FONT_REG, 19), INK)

# ② L2 -> L3
arrow(d, L2 + 6, 338, L3 - 6)
label_center(d, (L2 + L3) / 2, 316, "② launch() → 契约 createIntent() → ACTION_PICK_IMAGES", F(FONT_REG, 19), INK)

# ③ note on L3
rbox(d, (700, 390, 1075, 442), 14, fill=CARD, outline=ACCENT, w=2)
ctext(d, L3, 402, "用户在其中选中一张（独立进程的系统界面）", F(FONT_REG, 18), ACCENT_DEEP)

# ④ L3 -> L2
arrow(d, L3 - 6, 500, L2 + 6)
label_center(d, (L2 + L3) / 2, 478, "③ 回传 content://media/picker/0/…/media/197 + 临时读权限", F(FONT_REG, 19), INK)

# ⑤ L2 -> L1
arrow(d, L2 - 6, 566, L1 + 6)
label_center(d, (L1 + L2) / 2 + 40, 544, "④ 回调 onPicked(uri)；uri 为 null 表示取消", F(FONT_REG, 19), INK)

# ⑥ L1 -> L4
arrow(d, L1 + 6, 636, L4 - 6)
label_center(d, (L1 + L4) / 2 - 30, 614, "⑤ takePersistableUriPermission(uri, FLAG_GRANT_READ_URI_PERMISSION)", F(FONT_REG, 19), INK)

# ⑦ L1 -> L4
arrow(d, L1 + 6, 708, L4 - 6)
label_center(d, (L1 + L4) / 2 - 60, 686, "⑥ 后台线程：ContentResolver.query 元数据 + ImageDecoder 解码到最长边 1080", F(FONT_REG, 19), INK)

# bottom band
rbox(d, (40, 775, 1460, 880), 18, fill=CODE_BG, outline=CODE_BG)
ctext(d, W / 2, 792, "回到主线程 setImageBitmap；冷启动 restoreLastPick() 读 SharedPreferences 里的 URI → checkUriPermission 通过 → 上次选的图还在",
      F(FONT_REG, 20), CODE_TX)
ctext(d, W / 2, 832, "（Android 16 / API 36 模拟器实测；照片选择器由 com.google.android.providers.media.module 提供，版本 16）",
      F(FONT_REG, 16), CODE_CMT)

im.save(os.path.join(OUT, "18-picker-flow.png"))
print("saved 18", im.size)
