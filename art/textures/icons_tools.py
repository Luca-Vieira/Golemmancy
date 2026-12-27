"""Ícones: ferramentas e armas do golem (leva A). Rodar: python art/textures/icons_tools.py"""
from iconkit import icon

# Cabo diagonal comum: de baixo à esquerda até o meio, com anel de latão perto da cabeça.

icon([
    '................',
    '..............I.',
    '.............Ii.',
    '............Ii..',
    '...........Ii...',
    '..........Ii....',
    '.........Ii.....',
    '....a...Ii......',
    '.....a.Ij.......',
    '......bbj.......',
    '......Lbbc......',
    '.....Ll...c.....',
    '....Ll..........',
    '...ab...........',
    '...bc...........',
    '................',
], 'golem_sword')

icon([
    '................',
    '......iII.......',
    '.....iIIIi......',
    '....iIiiIIb.....',
    '....iIjiibw.....',
    '.....ijjbwW.....',
    '.......wW.......',
    '......wW........',
    '.....wW.........',
    '....wW..........',
    '...wW...........',
    '..aW............',
    '..bc............',
    '................',
    '................',
    '................',
], 'golem_axe')

import math

HANDLE = [  # cabo diagonal comum (madeira com anel e ponta de latão)
    '................',
    '................',
    '................',
    '................',
    '................',
    '........bw......',
    '.......wW.......',
    '......wW........',
    '.....wW.........',
    '....wW..........',
    '...wW...........',
    '..wW............',
    '.aW.............',
    '.bc.............',
    '................',
    '................',
]


def rotated_head(fill, hi, mid, lo, cx=9.0, cy=4.0):
    """Cabeça perpendicular ao cabo: fill(u, v) diz o tom (0 claro, 1 médio, 2 escuro, None vazio).
    u corre ao longo da cabeça (de cima/esquerda para baixo/direita); v sobe ao longo do cabo."""
    rows = [list(r) for r in HANDLE]
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            u = (dx + dy) / math.sqrt(2)
            v = (dx - dy) / math.sqrt(2)
            t = fill(u, v)
            if t is not None:
                rows[y][x] = (hi, mid, lo)[t]
    return [''.join(r) for r in rows]


def pick(u, v):
    base = 0.9 - 0.11 * u * u
    if abs(u) > 5.0 or v < base - 0.1 or v > base + 1.7:
        return None
    return 0 if v > base + 0.9 else (1 if abs(u) < 4.2 else 2)


for name, hi, mid, lo in (('stone_pickaxe_part', 'S', 's', 't'), ('iron_pickaxe_part', 'I', 'i', 'j'),
                          ('diamond_pickaxe_part', 'D', 'd', 'e')):
    icon(rotated_head(pick, hi, mid, lo), name)


def sledge(u, v):
    if abs(u) > 3.7 or v < -1.3 or v > 2.3:
        return None
    if abs(u) > 2.9:
        return 2
    return 0 if v > 1.2 else 1


icon(rotated_head(sledge, 'S', 's', 't', cx=9.5, cy=3.5), 'golem_hammer')

icon([
    '................',
    '..........iI....',
    '.........iIII...',
    '.........iIIIi..',
    '..........jiIi..',
    '.........bWjj...',
    '........wW......',
    '.......wW.......',
    '......wW........',
    '.....wW.........',
    '....wW..........',
    '...wW...........',
    '..aW............',
    '..bc............',
    '................',
    '................',
], 'golem_shovel')


icon([
    '................',
    '.............D..',
    '............Dd..',
    '...........Dde..',
    '..........bde...',
    '.........wb.....',
    '........wW......',
    '.......wW.......',
    '......wW........',
    '.....wW.........',
    '....wW..........',
    '...wW...........',
    '..wW............',
    '.aW.............',
    '.bc.............',
    '................',
], 'golem_spear')

icon([
    '................',
    '.....IIIIIi.....',
    '....IIIIiiij....',
    '....IIiiiiij....',
    '....Iiiiiijj....',
    '.....iiiijjj....',
    '......jjbb......',
    '.......wW.......',
    '......wW........',
    '.....wW.........',
    '....wW..........',
    '...wW...........',
    '..aW............',
    '..bc............',
    '................',
    '................',
], 'golem_cleaver')

icon([
    '................',
    '.........aab....',
    '........ab..b...',
    '........b...b...',
    '.........b.bc...',
    '..........bc....',
    '.........bc.....',
    '........bc......',
    '.......bc.......',
    '......bc........',
    '.....bc.........',
    '....bc..........',
    '...ab...........',
    '..abc...........',
    '...c............',
    '................',
], 'wrench')

icon([
    '................',
    '..........UU....',
    '.........UuuU...',
    '.........UuuU...',
    '..........UU....',
    '.........ab.....',
    '........ac......',
    '.......wW.......',
    '......wW........',
    '.....wW.........',
    '....wW..........',
    '...wW...........',
    '..aW............',
    '..bc............',
    '................',
    '................',
], 'recall_wand')

icon([
    '................',
    '.............wn.',
    '............wW.n',
    '...........wW..n',
    '..........wW...n',
    '.........wW....n',
    '........wW.....n',
    '.......wW......n',
    '......wW.......n',
    '.....wW........n',
    '....wW.........n',
    '...aW.......rnnn',
    '..abc.......RIn.',
    '..bc.........n..',
    '................',
    '................',
], 'fishing_rod_part')

icon([
    '................',
    '........nNnNn...',
    '.......nN.n.Nn..',
    '.......N.n.n.N..',
    '.......n.n.n.n..',
    '.......Nn.n.nN..',
    '........nNnNn...',
    '.......bW.......',
    '......wW........',
    '.....wW.........',
    '....wW..........',
    '...wW...........',
    '..aW............',
    '..bc............',
    '................',
    '................',
], 'bug_net')

icon([
    '................',
    '..........i.....',
    '.........iIj....',
    '........iIj.....',
    '.......iIj..i...',
    '......iIj..iIj..',
    '.......jb.iIj...',
    '........biIj....',
    '.......bab......',
    '......rr.rr.....',
    '.....rRr.rRr....',
    '.....rR...Rr....',
    '......rr.rr.....',
    '................',
    '................',
    '................',
], 'golem_shears')

icon([
    '................',
    '...cbbbbbbbbc...',
    '...bwwwbwwwWb...',
    '...bwwwbwwwWb...',
    '...bwwwbwwwWb...',
    '...bbbbabbbbb...',
    '...bwwwbwwwWb...',
    '...bwwwbwwwWb...',
    '....bwwbwwWb....',
    '....bwwbwwWb....',
    '.....bwbwWb.....',
    '......bbbb......',
    '.......bb.......',
    '................',
    '................',
    '................',
], 'golem_shield')

def bow(u, v):
    r = pick(u, v)
    if r is not None:
        return r
    if abs(u) <= 4.4 and abs(v + 1.7) < 0.42:
        return 3  # corda
    return None


def rotated_head4(fill, tones, cx, cy):
    rows = [list(r) for r in HANDLE]
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            t = fill((dx + dy) / math.sqrt(2), (dx - dy) / math.sqrt(2))
            if t is not None:
                rows[y][x] = tones[t]
    return [''.join(r) for r in rows]


rows = rotated_head4(bow, 'wWxn', 9.0, 4.0)
rows[9] = rows[9][:5] + 'b' + rows[9][6:]   # gatilho de latão
icon(rows, 'golem_crossbow')

icon([
    '................',
    '..........y.....',
    '.........yYy....',
    '........yYoY....',
    '.......yYooy....',
    '......bbYoy.....',
    '.....bhhby......',
    '....bhjjhb......',
    '...rRhhhhb......',
    '..rRRRhhb.......',
    '..rRRRRb........',
    '...RRRcl........',
    '.....ll.........',
    '....ll..........',
    '................',
    '................',
], 'golem_flamethrower')

icon([
    '................',
    '.........kkk....',
    '...C.....k.k....',
    '..Ck..CCCCCk....',
    '..Ck.CCkkkkK....',
    '...CkCkkkkkKK...',
    '....CkkkkkkK.U..',
    '.....kkkkkkK....',
    '.....kkkkkKK..U.',
    '.....KkkkKKK....',
    '......KKKKK...U.',
    '................',
    '................',
    '................',
    '................',
    '................',
], 'watering_can')

icon([
    '................',
    '................',
    '...hhhhhhhhh....',
    '...hbbbbbbbh....',
    '...hbjjjjjbh....',
    '...hbjSssjbh....',
    '...hbjsstjbhI...',
    '...hbjSstjbhII..',
    '...hbjjjjjbhI...',
    '...hbbbbbbbh....',
    '...hhhhhhhhh....',
    '.....h...h......',
    '................',
    '................',
    '................',
    '................',
], 'block_breaker')

PLACER = [  # garra (1 2 3 = claro, médio, escuro) segurando um bloco de tábuas
    '................',
    '......1222......',
    '.....1#22#3.....',
    '....12.##.23....',
    '...12......23...',
    '...2.wwwwwW.3...',
    '...2.WWWWWx.3...',
    '...2.wwwwwW.3...',
    '...2.WWWWWx.3...',
    '...22.xxxx.33...',
    '....2......3....',
    '................',
    '................',
    '................',
    '................',
    '................',
]
icon([r.replace('1', 'a').replace('2', 'b').replace('3', 'c').replace('#', 'c') for r in PLACER], 'block_placer')
icon([r.replace('1', 'C').replace('2', 'k').replace('3', 'K').replace('#', 'z') for r in PLACER], 'advanced_block_placer')

icon([
    '................',
    '................',
    '..wwwwwwwwwwww..',
    '..wWWWWWWWWWWW..',
    '..wNnNnNnNnNnW..',
    '..wnNnNnNnNnNW..',
    '..wNnNnNnNnNnW..',
    '..wnNnNnNnNnNW..',
    '..wWWWWWWWWWWW..',
    '..xxxxxxxxxxxx..',
    '................',
    '................',
    '................',
    '................',
    '................',
    '................',
], 'golem_sieve')
