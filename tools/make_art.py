"""Builds every Seven Sins picture and the font that shows them.
Usage: python3 make_art.py <cards_reference.png> <assets/sevensins dir>"""
import json, math, os, random, sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont
import numpy as np

SRC, OUT = sys.argv[1], sys.argv[2]
SINS = ['pride', 'lust', 'wrath', 'greed', 'envy', 'sloth', 'gluttony', 'sicnorp']
SECRET = 7                             # no menu card or backdrop, only the binding
RGB = [(170, 80, 255), (210, 25, 75), (255, 70, 30), (45, 140, 255),
       (55, 220, 80), (165, 170, 185), (255, 170, 25), (34, 34, 40)]
CW, CH = 196, 192                      # menu card tile, shown 64 high
# Crop of each card in the 1152x864 reference (aspect 342:504)
BOX = [(14, 19, 272, 399), (301, 19, 562, 404), (589, 19, 850, 404), (880, 20, 1138, 400),
       (156, 440, 417, 825), (445, 440, 706, 825), (738, 440, 999, 825)]
FRAMES, TW, TH = 30, 224, 126          # bind animation: canvas is 2x2 tiles
LOOP = 6                               # the last frames repeat seamlessly
AURA_FRAMES = 16                       # looping backdrop behind the menu
W, H = TW * 2, TH * 2
POP = [50, 57, 69]                     # tile heights of the card "pop in" frames

def cut_card(ref, box):
    """Cut a card out and make the dark background around it transparent."""
    im = ref.crop(box).convert('RGB').resize((CW * 2, CH * 3), Image.LANCZOS)
    a = np.asarray(im).astype(float)
    light = a.max(axis=2)
    alpha = np.clip((light - 45) * 4, 0, 255)
    alpha[40:536, 40:352] = 255        # the card body is always solid
    out = im.convert('RGBA')
    out.putalpha(Image.fromarray(alpha.astype(np.uint8)))
    return out

def save(img, path, colors=None):
    if colors:
        img = img.quantize(colors, method=Image.FASTOCTREE, dither=Image.NONE)
    img.save(path, optimize=True)

def mark(tile):
    """Nearly invisible pixel in the right column, so every glyph has full width."""
    if tile.getpixel((tile.width - 1, 0))[3] < 8:
        tile.putpixel((tile.width - 1, 0), (0, 0, 0, 8))
    return tile

def ease(t):
    t = min(max(t, 0), 1)
    return 1 - (1 - t) ** 3

def shade(color, k, white=0):
    return tuple(int(min(255, v * k + white)) for v in color)

def clear(size=(W, H)):
    return Image.new('RGBA', size, (0, 0, 0, 0))

def glow(layer, radius, strength=1.0):
    g = layer.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1:
        g.putalpha(g.getchannel('A').point(lambda v: min(255, int(v * strength))))
    return g

def fade(layer, amount):
    out = layer.copy()
    out.putalpha(out.getchannel('A').point(lambda v: int(v * max(0, min(1, amount)))))
    return out

def dot(draw, x, y, size, fill):
    draw.polygon([(x, y - size), (x + size, y), (x, y + size), (x - size, y)], fill=fill)

# ---------------------------------------------------------------- background
def background(color, strength, seed, f):
    y, x = np.mgrid[0:H, 0:W].astype(float)
    d = np.sqrt(((x - W / 2) / (W / 2)) ** 2 + ((y - H / 2) / (H / 2)) ** 2)
    c = np.array(color, float)
    core = np.clip(1 - d * 1.25, 0, 1)[..., None]
    edge = np.clip((d - .45) * 1.1, 0, 1)[..., None]
    rgb = c * .07 + c * core * .42 + c * edge * .38
    if seed == SECRET:                 # pale middle, so black things show up
        rgb = 8 + np.clip(1.15 - d * 1.2, 0, 1)[..., None] * np.array((150., 148., 162.))
    rgb += np.random.RandomState(seed).uniform(-3, 3, (H, W))[..., None]   # hides banding
    alpha = np.full((H, W), 230.0) * strength
    img = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), alpha]).astype(np.uint8), 'RGBA')
    sparks = clear()
    draw = ImageDraw.Draw(sparks)
    rng = random.Random(seed)
    for _ in range(80):                # embers rising, each on a short repeating path
        px, py = rng.randrange(W), rng.randrange(H)
        t = ((f % LOOP) / LOOP + rng.random()) % 1
        size = rng.choice([1.2, 1.6, 2.2, 3])
        px += math.sin(t * math.tau) * 4
        py -= t * 34
        a = int(255 * strength * math.sin(math.pi * t))
        dot(draw, px, py, size, shade(color, .6, 120) + (a,))
    img.alpha_composite(glow(sparks, 3, 1.6))
    img.alpha_composite(sparks)
    return img

def orbit(color, cx, cy, rx, ry, f, front, amount):
    """Particles circling the card; the far half is drawn behind it."""
    layer = clear()
    d = ImageDraw.Draw(layer)
    for ring, (count, dy, direction) in enumerate([(14, -52, 1), (12, 8, -1), (14, 58, 1)]):
        for n in range(count):
            a = math.tau * (n + direction * (f % LOOP) / LOOP) / count
            if (math.sin(a) >= 0) != front:
                continue
            x = cx + math.cos(a) * (rx + ring * 5)
            y = cy + dy + math.sin(a) * ry
            dot(d, x, y, 3.2 if front else 2, shade(color, .5, 140) + (int(255 * amount),))
    out = glow(layer, 3, 2)
    out.alpha_composite(layer)
    return out

# ---------------------------------------------------------------- magic circle
def rune(d, x, y, angle, kind, size, fill):
    shapes = [
        [[(0, -1), (0, 1)], [(0, -1), (.6, -.4)], [(0, -.2), (.6, .4)]],
        [[(-.5, 1), (0, -1), (.5, 1)], [(-.3, .2), (.3, .2)]],
        [[(-.5, -1), (.5, 0), (-.5, 1)], [(-.5, -1), (-.5, 1)]],
        [[(-.6, -.8), (.6, .8)], [(.6, -.8), (-.6, .8)], [(0, -1), (0, 1)]]]
    ca, sa = math.cos(angle), math.sin(angle)
    for line in shapes[kind]:
        pts = [(x + (px * ca - py * sa) * size, y + (px * sa + py * ca) * size) for px, py in line]
        d.line(pts, fill=fill, width=2, joint='curve')

def magic_circle(color, cx, cy, radius, f, amount):
    big = 2
    layer = clear((W * big, H * big))
    d = ImageDraw.Draw(layer)
    ink = ((12, 10, 16) if color == RGB[SECRET] else shade(color, .75, 95)) + (255,)
    X, Y, R = cx * big, cy * big, radius * big
    for r, width in [(1.0, 5), (.93, 2), (.74, 4), (.30, 2)]:
        d.ellipse([X - R * r, Y - R * r, X + R * r, Y + R * r], outline=ink, width=width)
    turn = (f % LOOP) / LOOP
    for n in range(24):                # four runes repeated, so the spin loops
        a = math.tau * (n + 4 * turn) / 24
        rune(d, X + math.cos(a) * R * .835, Y + math.sin(a) * R * .835,
             a + math.pi / 2, n % 4, R * .055, ink)
    points = []
    for n in range(5):
        a = math.pi / 2 - math.tau * (n + turn) / 5   # point down
        points.append((X + math.cos(a) * R * .74, Y + math.sin(a) * R * .74))
    d.line([points[i] for i in (0, 2, 4, 1, 3, 0)], fill=ink, width=5, joint='curve')
    for px, py in points:
        d.ellipse([px - R * .06, py - R * .06, px + R * .06, py + R * .06], outline=ink, width=4)
    layer = fade(layer.resize((W, H), Image.LANCZOS), amount)
    out = glow(layer, 6, 2.2)
    out.alpha_composite(layer)
    return out

# ---------------------------------------------------------------- chains
def link(color, flat_side):
    """One link in the sin's colour, drawn large and shrunk when placed."""
    img = clear((96, 56))
    d = ImageDraw.Draw(img)
    dark = shade(color, .22) + (255,)
    mid = shade(color, .82, 12) + (255,)
    light = shade(color, .45, 165) + (255,)
    if flat_side:
        d.rounded_rectangle([4, 17, 92, 39], 11, fill=dark)
        d.rounded_rectangle([9, 21, 87, 35], 7, fill=mid)
        d.rectangle([15, 23, 81, 26], fill=light)
    else:
        d.rounded_rectangle([4, 4, 92, 52], 24, outline=dark, width=19)
        d.rounded_rectangle([9, 9, 87, 47], 19, outline=mid, width=10)
        d.arc([9, 9, 47, 47], 150, 285, fill=light, width=5)
    return img

def lay(layer, links, path, spacing=10, dim=1.0):
    """Places alternating links along a list of (x, y, scale) points."""
    travelled, count, placed = spacing, 0, []
    for (x0, y0, s0), (x1, y1, s1) in zip(path, path[1:]):
        step = math.hypot(x1 - x0, y1 - y0)
        travelled += step
        if travelled >= spacing:
            travelled -= spacing
            placed.append((x1, y1, s1, -math.degrees(math.atan2(y1 - y0, x1 - x0)), count % 2))
            count += 1
    for edge in (0, 1):                # rings first, edge-on links on top
        for x, y, s, angle, kind in placed:
            if kind != edge:
                continue
            piece = links[kind].resize((max(1, int(19 * s)), max(1, int(11 * s))), Image.LANCZOS)
            piece = piece.rotate(angle, Image.BICUBIC, expand=True)
            if dim < 1:
                r, g, b, a = piece.split()
                piece = Image.merge('RGBA', [c.point(lambda v: int(v * dim)) for c in (r, g, b)] + [a])
            px, py = int(x - piece.width / 2) + 60, int(y - piece.height / 2) + 60
            if 0 <= px < layer.width - piece.width and 0 <= py < layer.height - piece.height:
                layer.alpha_composite(piece, (px, py))

# Bands around the card: (height on card, tilt, depth, first frame)
WRAPS = [(-52, 18, 13, 6), (50, -16, 14, 7), (-2, -30, 15, 8), (4, 30, 15, 9)]
# Chains from off screen to the card's sides: (from, to, first frame)
TAILS = [((-250, -140), (-60, -52), 4), ((250, -140), (60, -52), 4),
         ((-260, 40), (-62, -8), 5), ((260, 40), (62, -8), 5),
         ((-220, 150), (-60, 52), 6), ((220, 150), (60, 52), 6)]
SLAM = 13

def chain_layers(color, cx, cy, cw, f):
    links = [link(color, False), link(color, True)]
    back, front = clear((W + 120, H + 120)), clear((W + 120, H + 120))
    for start, end, first in TAILS:
        p = ease((f - first + 1) / 4)
        if p <= 0:
            continue
        sx, sy, ex, ey = cx + start[0], cy + start[1], cx + end[0], cy + end[1]
        path = [(sx + (ex - sx) * p * i / 300, sy + (ey - sy) * p * i / 300, 1.0) for i in range(301)]
        lay(back, links, path)
    for height, tilt, depth, first in WRAPS:
        p = ease((f - first + 1) / 5)
        if p <= 0:
            continue
        ca, sa = math.cos(math.radians(tilt)), math.sin(math.radians(tilt))
        rx = (cw / 2 + 7) / ca
        near, far = [], []
        for i in range(721):           # starts at the left side, runs across the front first
            a = math.pi - math.tau * i / 720
            u, v = math.cos(a) * rx, math.sin(a) * depth
            point = (cx + u * ca - v * sa, cy + height + u * sa + v * ca, 1 + .22 * math.sin(a))
            if i / 720 <= p:
                (near if i <= 360 else far).append(point)
        if len(far) > 1:
            lay(back, links, far, 9, .55)
        lay(front, links, near, 10)
    box = (60, 60, W + 60, H + 60)
    return back.crop(box), front.crop(box)

# ---------------------------------------------------------------- sin symbols
def symbol(name, color):
    """Emblem for each sin: one flat colour, details cut out, drawn on a 400x400 sheet."""
    mask = Image.new('L', (400, 400), 0)
    d = ImageDraw.Draw(mask)
    on, off = 255, 0
    if name == 'pride':                # crown
        d.polygon([(60, 290), (40, 120), (125, 200), (200, 70), (275, 200), (360, 120), (340, 290)], fill=on)
        d.rectangle([60, 305, 340, 350], fill=on)
        for x, y in [(40, 115), (200, 65), (360, 115)]:
            d.ellipse([x - 24, y - 24, x + 24, y + 24], fill=on)
    elif name == 'lust':               # heart
        pts = []
        for i in range(200):
            t = math.tau * i / 200
            pts.append((200 + 10.5 * 16 * math.sin(t) ** 3,
                        185 - 10.5 * (13 * math.cos(t) - 5 * math.cos(2 * t)
                                      - 2 * math.cos(3 * t) - math.cos(4 * t))))
        d.polygon(pts, fill=on)
    elif name == 'wrath':              # skull
        d.ellipse([70, 40, 330, 270], fill=on)
        d.rounded_rectangle([125, 220, 275, 345], 28, fill=on)
        d.polygon([(105, 130), (180, 165), (165, 215), (112, 200)], fill=off)
        d.polygon([(295, 130), (220, 165), (235, 215), (288, 200)], fill=off)
        d.polygon([(200, 215), (178, 258), (222, 258)], fill=off)
        for x in (160, 187, 214, 241):
            d.rectangle([x - 5, 285, x + 5, 345], fill=off)
    elif name == 'greed':              # pile of coins
        for x, count in [(92, 5), (200, 8), (308, 4)]:
            for n in range(count):
                y = 320 - n * 30
                d.ellipse([x - 50, y - 6, x + 50, y + 30], fill=off)   # gap between coins
                d.ellipse([x - 50, y - 14, x + 50, y + 18], fill=on)
        for x, y in [(60, 366), (165, 372), (270, 368), (355, 352)]:
            d.ellipse([x - 34, y - 15, x + 34, y + 15], fill=on)
    elif name == 'envy':               # eye
        upper = [(30 + 340 * i / 60, 200 - 120 * math.sin(math.pi * i / 60)) for i in range(61)]
        lower = [(370 - 340 * i / 60, 200 + 120 * math.sin(math.pi * i / 60)) for i in range(61)]
        d.polygon(upper + lower, fill=on)
        d.ellipse([108, 108, 292, 292], fill=off)
        d.ellipse([130, 130, 270, 270], fill=on)
        d.ellipse([180, 138, 220, 262], fill=off)
    elif name == 'sloth':              # cobweb
        spokes = [math.tau * n / 8 - math.pi / 8 for n in range(8)]
        for a in spokes:
            d.line([(200, 200), (200 + 185 * math.cos(a), 200 + 185 * math.sin(a))], fill=on, width=11)
        for r in (48, 92, 136, 176):
            for a, b in zip(spokes, spokes[1:] + spokes[:1]):
                if b < a:
                    b += math.tau
                m = (a + b) / 2
                p0 = (200 + r * math.cos(a), 200 + r * math.sin(a))
                p1 = (200 + r * .72 * math.cos(m), 200 + r * .72 * math.sin(m))
                p2 = (200 + r * math.cos(b), 200 + r * math.sin(b))
                pts = [tuple((1 - i / 20) ** 2 * p0[k] + 2 * (1 - i / 20) * (i / 20) * p1[k]
                             + (i / 20) ** 2 * p2[k] for k in (0, 1)) for i in range(21)]
                d.line(pts, fill=on, width=9, joint='curve')
    elif name == 'sicnorp':            # deal-with-it sunglasses, in blocks
        def block(x, y, w, h, fill=on):
            d.rectangle([20 + x * 24, 130 + y * 24, 20 + (x + w) * 24 - 1, 130 + (y + h) * 24 - 1], fill=fill)
        block(0, 0, 15, 1)
        for left in (1, 9):
            block(left, 1, 5, 2)
            block(left + 1, 3, 3, 1)
        block(6, 1, 3, 1)
        for x, y in [(2, 1), (3, 2), (10, 1), (11, 2)]:
            block(x, y, 1, 1, off)     # glints
    else:                              # chicken drumstick
        # meat: wide and round at the top, narrowing smoothly into a short bone
        big, small = (158, 158, 108), (268, 268, 34)
        for i in range(121):
            t = i / 120
            x = big[0] + (small[0] - big[0]) * t
            r = big[2] + (small[2] - big[2]) * t ** .75
            d.ellipse([x - r, x - r, x + r, x + r], fill=on)
        d.line([(280, 280), (326, 326)], fill=on, width=28)
        for x, y in [(342, 318), (318, 342)]:
            d.ellipse([x - 21, y - 21, x + 21, y + 21], fill=on)
    img = Image.new('RGBA', (400, 400), shade(color, .85, 45) + (0,))
    img.putalpha(mask)
    return img

# ---------------------------------------------------------------- binding scene
FONT = next(p for p in ['/usr/share/fonts/truetype/dejavu/DejaVuSerif-Bold.ttf',
                        '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'] if os.path.exists(p))
TEXT_SIZE = 26
SYMBOL_OPACITY = 0.75

def caption(img, color, name, amount):
    shadow = clear()                   # soft shade behind the words, instead of an outline
    ImageDraw.Draw(shadow).ellipse([W / 2 - 205, 168, W / 2 + 205, 244], fill=(0, 0, 0, 215))
    img.alpha_composite(fade(glow(shadow, 14), amount))
    text = clear()
    d = ImageDraw.Draw(text)
    font = ImageFont.truetype(FONT, TEXT_SIZE)
    for row, line in enumerate([f'The sin of {name.capitalize()}', 'was bound to you.']):
        d.text((W / 2, 190 + row * 29), line, font=font, anchor='mm',
               fill=shade(color, .3, 190) + (255,))
    img.alpha_composite(fade(text, amount))

def bind_frame(i, f, card, emblem):
    color = RGB[i]
    cx, cy = W // 2, 104
    img = background(color, ease((f + 1) / 4), i, f)
    bump = {4: 12, 5: 5, SLAM: -8, SLAM + 1: -3}.get(f, 0)
    ch = int(116 + 58 * ease(f / 4) + bump)
    cw = int(ch * card.width / card.height)
    sx, sy = {SLAM: (7, -4), SLAM + 1: (-5, 3), SLAM + 2: (3, -1)}.get(f, (0, 0))
    cx, cy = cx + sx, cy + sy

    if f >= SLAM:
        opening = ease((f - SLAM + 1) / 4)
        img.alpha_composite(magic_circle(color, cx, cy, int(70 + 62 * opening), f, opening))
    scaled = card.resize((cw, ch), Image.LANCZOS)
    halo = Image.new('RGBA', (W, H), color + (0,))
    halo.paste(color + (255,), (cx - cw // 2, cy - ch // 2), scaled.getchannel('A'))
    img.alpha_composite(halo.filter(ImageFilter.GaussianBlur(9 if f < SLAM else 14)))

    back, front = chain_layers(color, cx, cy, cw, f)
    amount = ease(f / 5)
    img.alpha_composite(back)
    img.alpha_composite(orbit(color, cx, cy, cw / 2 + 20, 16, f, False, amount))
    img.alpha_composite(scaled, (cx - cw // 2, cy - ch // 2))
    shadow = clear()
    shadow.paste((0, 0, 0, 160), (2, 5), front.getchannel('A'))
    img.alpha_composite(shadow)
    img.alpha_composite(front)
    img.alpha_composite(orbit(color, cx, cy, cw / 2 + 20, 16, f, True, amount))

    if f in (SLAM, SLAM + 1):
        img.alpha_composite(Image.new('RGBA', (W, H), shade(color, 1, 150) + (170 if f == SLAM else 60,)))
    # The sin's symbol: bursts in, flashes, then fades while growing
    steps = {SLAM + 1: (150, 1.0), SLAM + 2: (170, 1.0), SLAM + 3: (176, .55), SLAM + 4: (180, 1.0),
             SLAM + 5: (188, .8), SLAM + 6: (198, .55), SLAM + 7: (208, .34), SLAM + 8: (218, .16)}
    if f in steps:
        size, alpha = steps[f]
        big = emblem.resize((size, size), Image.LANCZOS)
        stamp = clear()
        stamp.alpha_composite(big, (cx - size // 2, cy - size // 2))
        img.alpha_composite(fade(stamp, alpha * SYMBOL_OPACITY))
    if f >= SLAM + 5:
        caption(img, color, SINS[i], ease((f - SLAM - 4) / 5))
    return img

def aura(color, f):
    """One frame of the moving backdrop behind the menu (256x144)."""
    y, x = np.mgrid[0:144, 0:256].astype(float)
    d = np.sqrt(((x - 128) / 128) ** 2 + ((y - 72) / 72) ** 2)
    c = np.array(color, float)
    pulse = 1 + .12 * math.sin(math.tau * f / AURA_FRAMES)
    rgb = c * np.clip((.18 + d * .55) * pulse, 0, 1)[..., None]
    rgb += np.random.RandomState(sum(color)).uniform(-2, 2, (144, 256))[..., None]
    alpha = np.clip(120 + d * 125, 0, 238)
    img = Image.fromarray(np.dstack([np.clip(rgb, 0, 255), alpha]).astype(np.uint8), 'RGBA')
    sparks = clear((256, 144))
    draw = ImageDraw.Draw(sparks)
    rng = random.Random(sum(color))
    light = shade(color, .6, 130)
    t0 = f / AURA_FRAMES
    for _ in range(55):                # rising embers
        px, py = rng.randrange(256), rng.randrange(144)
        t = (t0 + rng.random()) % 1
        dot(draw, px + math.sin(t * math.tau) * 3, py - t * 28, rng.choice([1.3, 1.8, 2.4]),
            light + (int(255 * math.sin(math.pi * t)),))
    for n in range(20):                # ring circling the card
        a = math.tau * (n + 2 * t0) / 20
        dot(draw, 128 + math.cos(a) * 44, 58 + math.sin(a) * 50, 2.6 if n % 2 == 0 else 1.6, light + (255,))
    img.alpha_composite(glow(sparks, 2, 2))
    img.alpha_composite(sparks)
    return img

def secret_card():
    """Sicnorp has no card in the reference picture, so draw one."""
    img = clear((CW * 2, CH * 3))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([14, 14, 378, 562], 18, fill=(9, 8, 12, 255), outline=(190, 190, 205, 255), width=6)
    d.rounded_rectangle([30, 30, 362, 546], 10, outline=(80, 80, 95, 255), width=3)
    badge = symbol('sicnorp', (190, 190, 205)).resize((230, 230), Image.LANCZOS)
    img.alpha_composite(badge, (81, 20))
    def line(text, y, size, fill):
        d.text((196, y), text, font=ImageFont.truetype(FONT, size), anchor='mm', fill=fill)
    line('SICNORP', 225, 52, (245, 245, 250))
    line('The Secret Sin', 266, 22, (170, 170, 185))
    line('BUFFS', 320, 22, (120, 230, 130))
    for n, text in enumerate(['+10 Hearts, x2 Damage', 'Speed and Resistance', 'No Debuffs']):
        line(text, 350 + n * 26, 20, (235, 235, 240))
    line('PASSIVES', 446, 22, (255, 215, 90))
    for n, text in enumerate(['Plot Armor', 'Skill Issue', 'Aura']):
        line(text, 476 + n * 26, 20, (235, 235, 240))
    return img

def bitmap(file, code, ascent, height):
    return {"type": "bitmap", "file": f"sevensins:{file}", "ascent": ascent,
            "height": height, "chars": [chr(code)]}

def main():
    for sub in ('card', 'bind', 'aura'):
        os.makedirs(f'{OUT}/textures/{sub}', exist_ok=True)
        for old in os.listdir(f'{OUT}/textures/{sub}'):
            os.remove(f'{OUT}/textures/{sub}/{old}')
    ref = Image.open(SRC)
    providers = []
    advance = lambda width, height, source: int(.5 + width * height / source) + 1
    spaces = {chr(0xF801): -1, chr(0xF802): -(2 * advance(CW, 64, CH) - 1),
              chr(0xF820): -(2 * advance(TW, 45, TH) - 1)}
    for s, h in enumerate(POP):
        spaces[chr(0xF810 + s)] = -(2 * advance(CW, h, CH) - 1)
    providers.append({"type": "space", "advances": spaces})
    for i, name in enumerate(SINS):
        card = secret_card() if i == SECRET else cut_card(ref, BOX[i])
        if i != SECRET:
            for t in range(6):
                x, y = (t % 2) * CW, (t // 2) * CH
                save(mark(card.crop((x, y, x + CW, y + CH))), f'{OUT}/textures/card/{name}_{t}.png')
                providers.append(bitmap(f'card/{name}_{t}.png', 0xE000 + i * 6 + t, 7 - (t // 2) * 64, 64))
                for s, h in enumerate(POP):
                    top = 7 - int(1.5 * (64 - h))
                    providers.append(bitmap(f'card/{name}_{t}.png', 0xE100 + s * 42 + i * 6 + t,
                                            top - (t // 2) * h, h))
        emblem = symbol(name, RGB[i])
        for f in range(FRAMES):
            frame = bind_frame(i, f, card, emblem)
            for t in range(4):
                x, y = (t % 2) * TW, (t // 2) * TH
                save(mark(frame.crop((x, y, x + TW, y + TH))), f'{OUT}/textures/bind/{name}_{f}_{t}.png', 256)
                providers.append(bitmap(f'bind/{name}_{f}_{t}.png', 0xE400 + (i * FRAMES + f) * 4 + t,
                                        42 if t < 2 else -3, 45))
        if i != SECRET:
            for f in range(AURA_FRAMES):
                save(mark(aura(RGB[i], f)), f'{OUT}/textures/aura/{name}_{f}.png', 128)
                providers.append(bitmap(f'aura/{name}_{f}.png', 0xE300 + i * AURA_FRAMES + f, 42, 90))
    with open(f'{OUT}/font/cards.json', 'w') as fh:
        json.dump({"providers": providers}, fh, indent=1)

if __name__ == '__main__':
    main()
