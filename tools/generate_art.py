#!/usr/bin/env python3
"""Generate original transparent Hybrid 2D sprite atlases for ODD ZOMBIES.

Requires Pillow. Each character sheet is 4 columns x 4 rows:
rows = down, left, right, up; columns = four walk-cycle frames.
"""
from PIL import Image, ImageDraw
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "app/src/main/assets/generated"
OUT.mkdir(parents=True, exist_ok=True)
S = 128

def soldier_frame(phase):
    im = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    cx = 64
    stride = (0, 1, 0, -1)[phase]
    sway = (-1, 0, 1, 0)[phase]
    d.ellipse((35, 84, 94, 103), fill=(0, 0, 0, 75))
    for side in (-1, 1):
        ox = side * 12
        knee = 68 + (stride * 4 if side == 1 else -stride * 4)
        foot = cx + ox + (stride * 5 if side == 1 else -stride * 5)
        d.rounded_rectangle((cx+ox-7, 56, cx+ox+7, knee+5), radius=5, fill=(36,49,49,255), outline=(10,18,21,255), width=2)
        d.polygon(((cx+ox-7,knee),(cx+ox+7,knee),(foot+7,86),(foot-7,86)), fill=(48,58,54,255), outline=(12,18,20,255))
        d.rounded_rectangle((foot-9,81,foot+9,93), radius=4, fill=(22,27,27,255), outline=(5,9,10,255), width=2)
        d.line((foot-5,87,foot+5,87), fill=(101,105,91,255), width=2)
    d.rounded_rectangle((43+sway,31,85+sway,65), radius=13, fill=(31,46,47,255), outline=(8,15,18,255), width=3)
    d.rounded_rectangle((78+sway,36,91+sway,62), radius=5, fill=(70,80,61,255), outline=(15,22,20,255), width=2)
    d.line((82+sway,40,87+sway,56), fill=(128,132,94,255), width=2)
    for side in (-1,1):
        ax = cx + side*23
        elbow = 49 + (stride*3 if side == -1 else -stride*3)
        d.line((cx+side*14,39,ax,elbow), fill=(15,22,22,255), width=13)
        d.line((cx+side*14,39,ax,elbow), fill=(76,86,71,255), width=8)
        d.ellipse((ax-5,elbow-5,ax+5,elbow+5), fill=(33,42,39,255), outline=(9,15,16,255), width=2)
    d.rounded_rectangle((47+sway,34,81+sway,61), radius=8, fill=(74,87,63,255), outline=(14,21,20,255), width=3)
    d.rounded_rectangle((53+sway,39,75+sway,56), radius=4, fill=(43,57,49,255), outline=(111,119,81,255), width=2)
    d.ellipse((39+sway,34,54+sway,47), fill=(90,101,74,255), outline=(15,21,20,255), width=2)
    d.ellipse((75+sway,34,90+sway,47), fill=(90,101,74,255), outline=(15,21,20,255), width=2)
    for px in (53,69):
        d.rounded_rectangle((px+sway,52,px+9+sway,61), radius=2, fill=(111,91,59,255), outline=(27,29,24,255), width=1)
        d.line((px+2+sway,55,px+7+sway,55), fill=(190,166,102,255), width=1)
    d.rounded_rectangle((56+sway,23,72+sway,34), radius=4, fill=(170,133,100,255), outline=(33,27,24,255), width=2)
    d.ellipse((47+sway,10,81+sway,37), fill=(171,134,103,255), outline=(18,23,24,255), width=3)
    d.pieslice((43+sway,6,85+sway,34), 180, 360, fill=(49,62,62,255), outline=(10,16,18,255), width=3)
    d.arc((47+sway,9,81+sway,33), 190, 350, fill=(132,143,119,255), width=2)
    d.line((49+sway,24,79+sway,24), fill=(18,26,27,255), width=3)
    d.ellipse((55+sway,26,59+sway,30), fill=(205,181,141,255))
    d.ellipse((68+sway,26,72+sway,30), fill=(205,181,141,255))
    d.ellipse((43+sway,21,49+sway,29), fill=(31,39,39,255), outline=(138,147,119,255), width=1)
    d.line((80+sway,12,87+sway,4), fill=(22,30,30,255), width=2)
    d.line((82,49,94,27), fill=(8,12,14,255), width=9)
    d.line((82,49,94,27), fill=(47,57,57,255), width=5)
    d.line((91,32,101,13), fill=(24,29,30,255), width=4)
    d.line((98,17,104,8), fill=(12,16,18,255), width=3)
    d.rounded_rectangle((80,45,88,57), radius=2, fill=(90,76,48,255), outline=(18,23,23,255), width=1)
    d.line((83,50,89,51), fill=(192,163,91,255), width=1)
    d.line((55+sway,37,74+sway,37), fill=(155,158,112,255), width=2)
    d.line((57+sway,46,71+sway,46), fill=(21,29,27,255), width=2)
    d.ellipse((60+sway,43,66+sway,49), fill=(171,146,86,255))
    d.rectangle((32,48,38,52), fill=(190,151,82,255))
    d.rectangle((90,47,96,51), fill=(190,151,82,255))
    return im

def tank_frame(phase):
    im = soldier_frame(phase)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((38,29,89,68), radius=12, fill=(49,58,58,255), outline=(15,21,22,255), width=4)
    d.rounded_rectangle((44,35,83,61), radius=8, fill=(82,77,57,255), outline=(151,132,83,255), width=3)
    d.polygon(((40,34),(51,29),(57,43),(48,51)), fill=(120,98,62,255), outline=(25,28,25,255))
    d.polygon(((79,29),(91,35),(84,52),(75,44)), fill=(120,98,62,255), outline=(25,28,25,255))
    d.rectangle((57,41,68,54), fill=(33,43,45,255), outline=(169,145,85,255), width=2)
    d.line((59,45,66,45), fill=(218,184,104,255), width=2)
    d.line((59,50,66,50), fill=(218,184,104,255), width=2)
    return im


def medic_frame(phase):
    im = soldier_frame(phase)
    d = ImageDraw.Draw(im)
    d.rounded_rectangle((43,31,87,66), radius=10, fill=(57,72,68,255), outline=(16,23,23,255), width=3)
    d.rounded_rectangle((51,37,78,60), radius=5, fill=(183,190,166,255), outline=(36,51,49,255), width=2)
    d.rectangle((60,40,68,57), fill=(47,131,127,255))
    d.rectangle((55,45,73,52), fill=(47,131,127,255))
    d.rounded_rectangle((82,31,99,59), radius=5, fill=(44,93,91,255), outline=(12,25,27,255), width=3)
    d.line((87,36,94,36), fill=(168,201,180,255), width=2)
    d.line((87,41,94,41), fill=(168,201,180,255), width=2)
    return im


def zombie_frame(phase):
    im = Image.new("RGBA", (S,S), (0,0,0,0))
    d = ImageDraw.Draw(im)
    cx = 64
    sway = (-2,0,2,0)[phase]
    lurch = (-1,2,1,-2)[phase]
    d.ellipse((33,84,96,104), fill=(0,0,0,80))
    for side in (-1,1):
        x = cx + side*12 + (lurch*3 if side == 1 else -lurch*2)
        d.polygon(((x-8,53),(x+8,53),(x+10,78),(x+4,87),(x-8,80)), fill=(47,52,43,255), outline=(14,18,16,255))
        d.line((x-4,62,x+2,72), fill=(117,123,82,255), width=3)
        d.rounded_rectangle((x-9,81,x+8,93), radius=4, fill=(28,31,26,255), outline=(7,10,10,255), width=2)
    d.polygon(((45+sway,31),(57+sway,27),(76+sway,31),(87+sway,46),(82+sway,69),(69+sway,64),(58+sway,72),(42+sway,61),(39+sway,43)), fill=(60,67,49,255), outline=(12,16,14,255))
    d.polygon(((46+sway,35),(63+sway,37),(78+sway,34),(75+sway,61),(60+sway,65),(46+sway,56)), fill=(90,78,55,255), outline=(22,25,20,255))
    for side in (-1,1):
        start=(cx+side*14,37); end=(cx+side*30,55+(phase%2)*3)
        d.line((start,end), fill=(39,48,39,255), width=12)
        d.line((start,end), fill=(108,113,73,255), width=7)
        d.ellipse((end[0]-5,end[1]-4,end[0]+5,end[1]+5), fill=(104,128,84,255), outline=(18,24,17,255), width=2)
        for k in range(3):
            d.line((end[0]+side*k-2,end[1]+2,end[0]+side*k-6,end[1]+10), fill=(165,172,126,255), width=2)
    d.rounded_rectangle((55+sway,22,73+sway,36), radius=4, fill=(99,127,83,255), outline=(13,19,15,255), width=2)
    d.ellipse((43+sway,7+lurch,84+sway,37+lurch), fill=(104,132,87,255), outline=(12,18,14,255), width=3)
    d.polygon(((47+sway,11+lurch),(56+sway,5+lurch),(70+sway,8+lurch),(80+sway,16+lurch),(72+sway,19+lurch),(60+sway,15+lurch)), fill=(61,76,54,255))
    d.ellipse((49+sway,22+lurch,56+sway,29+lurch), fill=(214,75,52,255), outline=(46,22,19,255), width=1)
    d.ellipse((68+sway,21+lurch,76+sway,28+lurch), fill=(240,171,68,255), outline=(29,25,17,255), width=2)
    d.ellipse((71+sway,23+lurch,74+sway,26+lurch), fill=(12,15,12,255))
    d.polygon(((52+sway,29+lurch),(76+sway,28+lurch),(70+sway,39+lurch),(58+sway,37+lurch)), fill=(47,54,41,255), outline=(15,18,13,255))
    for tx in (58,64,70):
        d.line((tx+sway,31+lurch,tx+sway,35+lurch), fill=(212,204,160,255), width=2)
    d.line((51+sway,17+lurch,58+sway,25+lurch,54+sway,33), fill=(52,81,62,255), width=2)
    d.line((76+sway,37,69+sway,46,77+sway,56), fill=(33,42,30,255), width=2)
    d.polygon(((45,51),(53,56),(49,64),(42,59)), fill=(132,137,89,255))
    d.line((63,40,70,47), fill=(151,159,103,255), width=2)
    return im

def make_sheet(filename, draw_frame):
    sheet = Image.new("RGBA", (S*4,S*4), (0,0,0,0))
    # Row order matches Java direction mapping: down, left, right, up.
    for row, rotation in enumerate((180,90,-90,0)):
        for col in range(4):
            frame = draw_frame(col)
            if rotation:
                frame = frame.rotate(rotation, resample=Image.Resampling.BICUBIC, center=(S//2,S//2), expand=False)
            sheet.alpha_composite(frame, (col*S,row*S))
    sheet.save(OUT/filename, optimize=True)

def runner_frame(phase):
    im = zombie_frame(phase)
    d = ImageDraw.Draw(im)
    d.line((37,48,26,34,20,25), fill=(112,128,75,255), width=6)
    d.line((83,49,97,37,106,28), fill=(112,128,75,255), width=6)
    d.line((26,34,21,28), fill=(202,83,54,255), width=3)
    d.line((97,37,105,30), fill=(202,83,54,255), width=3)
    return im


def brute_frame(phase):
    im = zombie_frame(phase)
    d = ImageDraw.Draw(im)
    d.ellipse((25,27,103,78), fill=(55,61,44,255), outline=(15,20,15,255), width=4)
    d.polygon(((31,38),(23,24),(43,29),(50,44)), fill=(103,91,57,255), outline=(18,22,17,255))
    d.polygon(((97,38),(106,24),(84,29),(78,44)), fill=(103,91,57,255), outline=(18,22,17,255))
    d.rounded_rectangle((43,38,86,74), radius=11, fill=(70,75,49,255), outline=(20,25,17,255), width=4)
    d.line((50,48,80,48), fill=(137,135,85,255), width=3)
    d.line((50,58,80,58), fill=(137,135,85,255), width=3)
    d.polygon(((53,66),(60,82),(65,67)), fill=(177,172,129,255), outline=(26,27,19,255))
    d.polygon(((69,66),(76,82),(80,65)), fill=(177,172,129,255), outline=(26,27,19,255))
    return im


def make_props():
    t=96
    atlas=Image.new("RGBA",(t*4,t*2),(0,0,0,0))
    for idx in range(8):
        tile=Image.new("RGBA",(t,t),(0,0,0,0)); d=ImageDraw.Draw(tile)
        if idx==0:
            d.rounded_rectangle((8,8,88,88),radius=7,fill=(55,67,67),outline=(145,157,143),width=4)
            d.rectangle((17,17,79,79),outline=(26,36,38),width=3)
            d.line((18,18,78,78),fill=(116,129,112),width=5);d.line((78,18,18,78),fill=(116,129,112),width=5)
            d.ellipse((43,43,53,53),fill=(174,150,91),outline=(18,25,24),width=2)
        elif idx==1:
            d.ellipse((22,10,74,30),fill=(135,101,57),outline=(24,29,28),width=3)
            d.rectangle((22,20,74,77),fill=(80,92,76),outline=(24,29,28),width=3)
            d.ellipse((22,67,74,87),fill=(51,64,57),outline=(24,29,28),width=3)
            for yy in (34,62): d.line((24,yy,72,yy),fill=(169,156,111),width=4)
        elif idx==2:
            d.polygon(((10,66),(86,66),(76,82),(20,82)),fill=(40,50,47),outline=(12,17,18))
            d.rectangle((10,30,86,67),fill=(83,86,61),outline=(15,20,19),width=3)
            for xx in range(4,100,22): d.polygon(((xx,32),(xx+12,32),(xx-8,65),(xx-20,65)),fill=(206,156,71))
        elif idx==3:
            d.rounded_rectangle((9,15,87,84),radius=8,fill=(49,62,65),outline=(155,166,151),width=4)
            d.rectangle((20,26,76,49),fill=(24,37,39),outline=(98,121,112),width=2)
            for xx in range(27,72,9): d.line((xx,54,xx,76),fill=(133,145,125),width=3)
            d.ellipse((65,19,78,32),fill=(204,87,55),outline=(22,22,19),width=2)
        elif idx==4:
            d.ellipse((23,21,73,71),fill=(31,42,42),outline=(151,154,127),width=4)
            d.ellipse((34,32,62,60),fill=(211,142,54),outline=(74,46,26),width=3)
            d.ellipse((40,38,56,54),fill=(255,212,115));d.rectangle((45,69,51,92),fill=(79,91,78))
        elif idx==5:
            d.rounded_rectangle((7,20,89,79),radius=18,fill=(53,65,68),outline=(135,146,135),width=4)
            d.rounded_rectangle((19,29,77,70),radius=12,fill=(24,35,38),outline=(80,94,90),width=3)
            d.line((26,37,64,63),fill=(126,72,57),width=4);d.line((68,36,40,64),fill=(126,72,57),width=4)
            for x in (21,75): d.ellipse((x-6,39,x+6,51),fill=(195,174,117))
        elif idx==6:
            d.rectangle((3,12,93,86),fill=(76,83,78),outline=(17,24,24),width=4)
            d.line((7,36,89,36),fill=(121,127,109),width=3);d.line((48,15,48,34),fill=(28,37,36),width=3)
            for x in (18,75): d.rectangle((x,65,x+8,73),fill=(47,57,54))
        else:
            d.rectangle((5,5,91,91),fill=(43,55,57),outline=(121,133,124),width=3)
            d.rounded_rectangle((18,18,78,78),radius=8,fill=(19,29,31),outline=(91,106,102),width=3)
            for xx in range(27,75,10): d.line((xx,23,xx,73),fill=(116,126,114),width=3)
        atlas.alpha_composite(tile,((idx%4)*t,(idx//4)*t))
    atlas.save(OUT/"industrial_props_4x2.png", optimize=True)

make_sheet("scout_walk_4x4.png", soldier_frame)
make_sheet("tank_walk_4x4.png", tank_frame)
make_sheet("medic_walk_4x4.png", medic_frame)
make_sheet("drifter_walk_4x4.png", zombie_frame)
make_sheet("runner_walk_4x4.png", runner_frame)
make_sheet("brute_walk_4x4.png", brute_frame)
make_props()
print("Generated distinct survivor, infected and industrial object atlases in", OUT)
