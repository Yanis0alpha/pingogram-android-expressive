"""Generate the login mask fonts (python3 with fonttools, from repository root)."""
from math import cos, sin, pi
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

# Every font has the same advance and only U+2022: the editable text stays bullets.
for name, lobes, depth in [('flower', 6, .19), ('sun', 10, .13), ('clover', 4, .21),
                           ('cookie', 8, .09), ('spark', 4, .32), ('puff', 5, .14)]:
    fb = FontBuilder(1000, isTTF=True)
    fb.setupGlyphOrder(['.notdef', 'bullet'])
    fb.setupCharacterMap({0x2022: 'bullet'})
    pen = TTGlyphPen(None)
    for i in range(160):
        angle = -2 * pi * i / 160
        radius = 390 * (1 + depth * cos(lobes * angle)) / (1 + depth)
        point = round(480 + radius * cos(angle)), round(320 + radius * sin(angle))
        (pen.lineTo if i else pen.moveTo)(point)
    pen.closePath()
    glyph = pen.glyph()
    fb.setupGlyf({'.notdef': TTGlyphPen(None).glyph(), 'bullet': glyph})
    fb.setupHorizontalMetrics({'.notdef': (960, 0), 'bullet': (960, glyph.xMin)})
    fb.setupHorizontalHeader(ascent=800, descent=-200)
    family = 'Pingogram Mask ' + name.title()
    fb.setupNameTable({'familyName': family, 'styleName': 'Regular', 'fullName': family,
                       'psName': family.replace(' ', '')})
    fb.setupOS2(sTypoAscender=800, sTypoDescender=-200, usWinAscent=800, usWinDescent=200)
    fb.setupPost()
    fb.save(f'feature/auth/src/main/res/font/mask_{name}.ttf')
