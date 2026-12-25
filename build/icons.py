"""Draws the app icon. Shapes are polygons in Android's 108-unit icon space, where the middle 72 units are visible."""
import io
import math

from PIL import Image, ImageDraw

SIZES = (108, 162, 216, 324, 432)
SMOOTH = 4
CLEAR = (0, 0, 0, 0)
RED, WHITE = "#FF000C", "#FFFFFF"

# File names of each icon layer inside the Termux:X11 APK, one per size.
BACKGROUND = ("G5", "R4", "uz", "wf", "qL")
FOREGROUND = ("Ye", "gC", "3_", "I0", "Ah")
MONOCHROME = ("T2", "zy", "vp", "Bw", "xH")
LEGACY = (("8e", "iG", "mQ", "4v", "-S"), ("Bp", "wR", "Js", "dv", "vE"))


def circle(x, y, radius):
    angles = (math.radians(degree) for degree in range(0, 360, 2))
    return [(x + radius * math.cos(a), y + radius * math.sin(a)) for a in angles]


def arc(x, y, radius, start, end, width):
    """A curved line with round ends. Angles are in degrees from straight down."""
    angles = (math.radians(degree) for degree in range(start, end + 1))
    return [circle(x + radius * math.sin(a), y + radius * math.cos(a), width / 2) for a in angles]


EYES = [circle(33.9, 47, 4), circle(77.3, 47, 4)]
MOUTH = arc(63.7, 40.3, 30.5, -27, 31, 3.4)
FACE = {"background": RED, "shapes": [(WHITE, points) for points in EYES + MOUTH]}


def draw(size, background, shapes):
    scale = size * SMOOTH / 108
    image = Image.new("RGBA", (size * SMOOTH, size * SMOOTH), background)
    canvas = ImageDraw.Draw(image)
    for color, points in shapes:
        canvas.polygon([(x * scale, y * scale) for x, y in points], fill=color)
    out = io.BytesIO()
    image.resize((size, size), Image.LANCZOS).save(out, "PNG")
    return out.getvalue()


def render(icon):
    background, shapes = icon["background"], icon["shapes"]
    layers = {
        BACKGROUND: (background, []),
        FOREGROUND: (CLEAR, shapes),
        MONOCHROME: (CLEAR, [(WHITE, points) for _, points in shapes]),
        **{names: (background, shapes) for names in LEGACY},
    }
    return {f"res/{name}.png": draw(size, *layer) for names, layer in layers.items() for name, size in zip(names, SIZES)}
