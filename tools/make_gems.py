"""Draws the 32x32 gem textures. Usage: python3 make_gems.py <assets/sevensins dir>"""
import sys
from PIL import Image, ImageDraw

img = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(img)
edge, deep, dark, mid, light, shine = [(38, 6, 66), (84, 22, 140), (118, 38, 190),
                                       (164, 70, 232), (205, 135, 255), (247, 228, 255)]
top, ul, ur, ll, lr, bot = (15, 1), (6, 9), (25, 9), (8, 22), (23, 22), (15, 30)
a, b, c, e = (11, 11), (20, 11), (12, 20), (19, 20)
d.polygon([top, (16, 1), ur, lr, (16, 30), bot, ll, ul], fill=mid)
for points, colour in [([top, ul, a], light), ([top, a, b], shine), ([top, b, ur], mid),
                       ([ul, ll, c, a], mid), ([b, ur, lr, e], dark), ([a, b, e, c], light),
                       ([ll, bot, c], dark), ([c, e, bot], dark), ([e, lr, bot], deep)]:
    d.polygon(points, fill=colour)
for line in [[ul, a, top, b, ur], [a, c, ll], [b, e, lr], [c, bot, e]]:
    d.line(line, fill=deep)
d.line([top, (16, 1), ur, lr, (16, 30), bot, ll, ul, top], fill=edge)
# gold crown in the middle
d.polygon([(12, 18), (12, 13), (14, 15), (15, 12), (16, 12), (17, 15), (19, 13), (19, 18)],
          fill=(255, 205, 60), outline=(120, 70, 10))
d.line([(13, 16), (18, 16)], fill=(255, 245, 170))
# sparkles
for x, y in [(4, 4), (27, 25)]:
    d.line([(x - 2, y), (x + 2, y)], fill=light)
    d.line([(x, y - 2), (x, y + 2)], fill=light)
    d.point((x, y), fill=shine)
img.save(sys.argv[1] + '/textures/item/pride_gem.png')

# Lust: a dark crimson heart crystal
lust = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(lust)
edge, deep, dark, mid, light, shine = [(40, 0, 12), (92, 4, 34), (132, 8, 48),
                                       (182, 20, 66), (228, 72, 108), (255, 222, 230)]
outline = [(16, 8), (19, 5), (24, 4), (29, 8), (29, 15), (24, 22), (16, 29),
           (15, 29), (7, 22), (2, 15), (2, 8), (7, 4), (12, 5), (15, 8)]
d.polygon(outline, fill=mid)
d.polygon([(2, 8), (7, 4), (12, 5), (15, 8), (10, 13), (2, 13)], fill=light)
d.polygon([(2, 13), (10, 13), (15, 29), (7, 22), (2, 15)], fill=dark)
d.polygon([(29, 13), (21, 14), (16, 29), (24, 22), (29, 15)], fill=deep)
d.polygon([(21, 14), (29, 13), (29, 8), (24, 4), (19, 5), (16, 8)], fill=dark)
d.polygon([(10, 13), (16, 8), (21, 14), (16, 22)], fill=light)
for line in [[(2, 13), (10, 13), (15, 29)], [(29, 13), (21, 14), (16, 29)],
             [(10, 13), (16, 8), (21, 14), (16, 22), (10, 13)]]:
    d.line(line, fill=deep)
d.line(outline + outline[:1], fill=edge)
d.line([(6, 8), (9, 7)], fill=shine)
d.line([(5, 9), (5, 11)], fill=shine)
d.polygon([(13, 13), (15, 13), (16, 15), (17, 13), (19, 13), (19, 16), (16, 19), (13, 16)],
          fill=(255, 130, 160), outline=(110, 0, 36))
for x, y in [(28, 27), (3, 26)]:
    d.line([(x - 2, y), (x + 2, y)], fill=light)
    d.line([(x, y - 2), (x, y + 2)], fill=light)
    d.point((x, y), fill=shine)
lust.save(sys.argv[1] + '/textures/item/lust_gem.png')

# Wrath: a bright red flame crystal
wrath = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(wrath)
edge, deep, mid, light, shine = [(70, 4, 0), (165, 14, 8), (230, 34, 20), (255, 90, 50), (255, 225, 190)]
outline = [(17, 1), (19, 8), (24, 5), (24, 12), (28, 16), (27, 23), (21, 29), (16, 30),
           (10, 29), (5, 23), (4, 16), (8, 10), (9, 15), (12, 12), (13, 6)]
d.polygon(outline, fill=mid)
d.polygon([(17, 1), (13, 6), (12, 12), (9, 15), (8, 10), (4, 16), (5, 23), (10, 29), (13, 18)], fill=light)
d.polygon([(19, 8), (24, 5), (24, 12), (28, 16), (27, 23), (21, 29), (16, 30), (21, 19)], fill=deep)
d.line(outline + outline[:1], fill=edge)
d.polygon([(16, 11), (20, 18), (21, 23), (16, 27), (11, 23), (13, 17), (15, 19)], fill=(255, 160, 20), outline=(130, 40, 0))
d.polygon([(16, 18), (18, 22), (16, 25), (14, 22)], fill=(255, 235, 110))
d.line([(14, 6), (16, 3)], fill=shine)
d.line([(7, 17), (7, 20)], fill=shine)
for x, y in [(4, 5), (28, 28)]:
    d.line([(x - 2, y), (x + 2, y)], fill=light)
    d.line([(x, y - 2), (x, y + 2)], fill=light)
    d.point((x, y), fill=shine)
wrath.save(sys.argv[1] + '/textures/item/wrath_gem.png')

# Greed: a blue cut sapphire with a gold coin
greed = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(greed)
edge, deep, mid, light, shine = [(2, 14, 60), (12, 50, 150), (30, 100, 225), (90, 170, 255), (225, 242, 255)]
outline = [(9, 3), (22, 3), (29, 11), (29, 14), (16, 30), (15, 30), (2, 14), (2, 11)]
d.polygon(outline, fill=mid)
d.polygon([(9, 3), (22, 3), (20, 10), (11, 10)], fill=shine)
d.polygon([(9, 3), (11, 10), (2, 11)], fill=light)
d.polygon([(22, 3), (29, 11), (20, 10)], fill=deep)
d.polygon([(2, 13), (11, 11), (15, 30)], fill=light)
d.polygon([(29, 13), (20, 11), (16, 30)], fill=deep)
for line in [[(2, 12), (29, 12)], [(11, 10), (15, 30)], [(20, 10), (16, 30)]]:
    d.line(line, fill=deep)
d.line(outline + outline[:1], fill=edge)
d.ellipse([(11, 12), (20, 21)], fill=(255, 205, 60), outline=(120, 70, 10))
d.line([(15, 14), (15, 19)], fill=(150, 90, 10))
d.line([(13, 15), (14, 14)], fill=(255, 245, 170))
for x, y in [(4, 4), (27, 25)]:
    d.line([(x - 2, y), (x + 2, y)], fill=light)
    d.line([(x, y - 2), (x, y + 2)], fill=light)
    d.point((x, y), fill=shine)
greed.save(sys.argv[1] + '/textures/item/greed_gem.png')

# Envy: a green crystal with a watching eye
envy = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(envy)
edge, deep, mid, light, shine = [(2, 44, 14), (12, 110, 40), (35, 180, 70), (110, 235, 130), (230, 255, 232)]
outline = [(15, 1), (16, 1), (26, 8), (29, 18), (23, 27), (16, 30), (15, 30), (8, 27), (2, 18), (5, 8)]
d.polygon(outline, fill=mid)
d.polygon([(15, 1), (5, 8), (2, 18), (9, 16), (12, 8)], fill=light)
d.polygon([(16, 1), (26, 8), (29, 18), (22, 16), (19, 8)], fill=deep)
d.polygon([(8, 27), (16, 30), (23, 27), (16, 23)], fill=deep)
d.line(outline + outline[:1], fill=edge)
d.polygon([(7, 16), (11, 12), (16, 11), (20, 12), (24, 16), (20, 20), (15, 21), (11, 20)], fill=shine, outline=edge)
d.ellipse([(12, 12), (19, 20)], fill=(255, 220, 40), outline=(100, 80, 0))
d.line([(15, 13), (15, 19)], fill=edge, width=2)
d.point((14, 14), fill=(255, 255, 255))
for x, y in [(4, 3), (27, 27)]:
    d.line([(x - 2, y), (x + 2, y)], fill=light)
    d.line([(x, y - 2), (x, y + 2)], fill=light)
    d.point((x, y), fill=shine)
envy.save(sys.argv[1] + '/textures/item/envy_gem.png')

# Sloth: a grey stone with a sleeping crescent moon
sloth = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(sloth)
edge, deep, mid, light, shine = [(34, 36, 46), (88, 94, 112), (136, 144, 164), (184, 192, 210), (238, 242, 250)]
outline = [(10, 2), (21, 2), (28, 9), (29, 21), (21, 30), (10, 30), (2, 21), (3, 9)]
d.polygon(outline, fill=mid)
d.polygon([(10, 2), (21, 2), (19, 8), (11, 8)], fill=shine)
d.polygon([(10, 2), (11, 8), (8, 20), (2, 21), (3, 9)], fill=light)
d.polygon([(21, 2), (28, 9), (29, 21), (23, 20), (19, 8)], fill=deep)
d.polygon([(2, 21), (8, 20), (23, 20), (29, 21), (21, 30), (10, 30)], fill=deep)
d.line(outline + outline[:1], fill=edge)
d.ellipse([(9, 11), (21, 23)], fill=(255, 236, 160))
d.ellipse([(13, 9), (24, 20)], fill=mid)
d.line([(17, 9), (21, 9), (17, 13), (21, 13)], fill=(255, 255, 255))
for x, y in [(4, 3), (28, 27)]:
    d.line([(x - 2, y), (x + 2, y)], fill=light)
    d.line([(x, y - 2), (x, y + 2)], fill=light)
    d.point((x, y), fill=shine)
sloth.save(sys.argv[1] + '/textures/item/sloth_gem.png')

# Gluttony: a golden orange gem with a roast drumstick in the middle
glut = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(glut)
edge, deep, mid, light, shine = [(90, 36, 0), (196, 88, 0), (255, 150, 20), (255, 200, 70), (255, 244, 200)]
outline = [(10, 1), (21, 1), (29, 9), (30, 21), (22, 30), (9, 30), (1, 22), (2, 9)]
d.polygon(outline, fill=mid)
d.polygon([(10, 1), (21, 1), (19, 6), (11, 6)], fill=shine)
d.polygon([(10, 1), (11, 6), (6, 11), (6, 21), (1, 22), (2, 9)], fill=light)
d.polygon([(21, 1), (29, 9), (30, 21), (25, 20), (25, 11), (19, 6)], fill=deep)
d.polygon([(1, 22), (6, 21), (11, 26), (21, 26), (25, 20), (30, 21), (22, 30), (9, 30)], fill=deep)
d.polygon([(11, 6), (19, 6), (25, 11), (25, 20), (21, 26), (11, 26), (6, 21), (6, 11)], fill=(255, 214, 110))
d.line(outline + outline[:1], fill=edge)
# drumstick: meat with a dark rim so it stands out, then the bone
rim = (60, 22, 4)
white = [(18, 18), (19, 19), (20, 20), (19, 18), (20, 19),
         (21, 19), (22, 19), (21, 20), (22, 20), (19, 21), (20, 21), (19, 22), (20, 22)]
for x, y in white:
    d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=rim)
for point in white:
    d.point(point, fill=(255, 250, 232))
d.ellipse([8, 8, 19, 19], fill=(168, 74, 22), outline=rim)
d.polygon([(17, 10), (21, 19), (19, 21), (10, 17)], fill=(168, 74, 22))
d.line([(17, 10), (19, 14), (21, 19), (19, 21), (15, 19), (11, 18)], fill=rim)
d.line([(11, 13), (11, 12), (12, 11), (13, 10)], fill=(240, 160, 70))
d.line([(14, 17), (17, 18), (19, 19)], fill=(128, 50, 12))
# the bite: scalloped holes in the corner
def bite(img):
    px = img.load()
    holes = [(22, 4, 5), (27, 9, 5), (30, 15, 4)]
    inside = lambda x, y: any((x - cx) ** 2 + (y - cy) ** 2 <= r * r for cx, cy, r in holes)
    for y in range(32):
        for x in range(32):
            if inside(x, y):
                px[x, y] = (0, 0, 0, 0)
    for y in range(32):
        for x in range(32):
            if px[x, y][3] and any(inside(x + i, y + j) for i, j in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                px[x, y] = edge + (255,)

bite(glut)
for x, y in [(3, 29)]:
    d.line([(x - 2, y), (x + 2, y)], fill=light)
    d.line([(x, y - 2), (x, y + 2)], fill=light)
    d.point((x, y), fill=shine)
glut.save(sys.argv[1] + '/textures/item/gluttony_gem.png')

# Soul of Rebirth: a glowing soul inside a ring
soul = Image.new('RGBA', (32, 32))
d = ImageDraw.Draw(soul)
d.ellipse([2, 2, 29, 29], outline=(120, 70, 10), width=4)
d.ellipse([3, 3, 28, 28], outline=(255, 205, 60), width=2)
d.polygon([(16, 6), (20, 12), (23, 17), (22, 22), (18, 25), (13, 25), (9, 22), (9, 17), (13, 13)],
          fill=(120, 220, 255), outline=(30, 80, 160))
d.polygon([(16, 13), (19, 18), (18, 22), (14, 22), (13, 18)], fill=(232, 252, 255))
for x, y in [(16, 3), (3, 16), (28, 16), (16, 28)]:
    d.rectangle([x - 1, y - 1, x + 1, y + 1], fill=(255, 120, 220))
soul.save(sys.argv[1] + '/textures/item/soul_of_rebirth.png')
