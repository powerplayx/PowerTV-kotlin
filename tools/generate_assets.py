"""Generate the PowerTV launcher icon, Android TV banner and splash icon.

The channel database is copied from ../php verbatim; this script deliberately
does not copy any channel logo files.  Runtime channel logos are fetched from
https://powerplayx.com/PowerTV/ by the app.
"""

from pathlib import Path
from PIL import Image, ImageDraw, ImageFont


ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"

BG_TOP = (6, 17, 29)
BG_BOTTOM = (9, 34, 47)
TEAL = (76, 224, 210)
TEAL_DARK = (29, 116, 123)
WHITE = (239, 247, 255)
MUTED = (146, 174, 199)


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    candidates = [
        Path("C:/Windows/Fonts/segoeuib.ttf" if bold else "C:/Windows/Fonts/segoeui.ttf"),
        Path("C:/Windows/Fonts/arialbd.ttf" if bold else "C:/Windows/Fonts/arial.ttf"),
        Path("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf")
        if bold
        else Path("/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"),
    ]
    for candidate in candidates:
        if candidate.exists():
            return ImageFont.truetype(str(candidate), size=size)
    return ImageFont.load_default()


def gradient(width: int, height: int) -> Image.Image:
    image = Image.new("RGB", (width, height), BG_TOP)
    pixels = image.load()
    for y in range(height):
        t = y / max(1, height - 1)
        blend = tuple(int(BG_TOP[i] * (1 - t) + BG_BOTTOM[i] * t) for i in range(3))
        for x in range(width):
            pixels[x, y] = blend
    return image


def tv_device(draw: ImageDraw.ImageDraw, cx: int, cy: int, scale: float) -> None:
    """Draw a rounded TV, feet and play button centred at (cx, cy)."""
    sw, sh = int(240 * scale), int(160 * scale)
    x0, y0 = cx - sw // 2, cy - sh // 2
    radius = int(28 * scale)
    draw.rounded_rectangle(
        (x0, y0, x0 + sw, y0 + sh), radius=radius, fill=(10, 29, 43), outline=TEAL, width=int(10 * scale)
    )
    draw.line(
        [(cx - int(36 * scale), y0 + sh + int(25 * scale)), (cx + int(36 * scale), y0 + sh + int(25 * scale))],
        fill=TEAL,
        width=int(10 * scale),
    )
    # Antenna nub makes the TV mark readable at small launcher sizes.
    draw.ellipse(
        (cx - int(7 * scale), y0 - int(17 * scale), cx + int(7 * scale), y0 - int(3 * scale)),
        fill=TEAL,
    )
    play = [
        (cx - int(30 * scale), cy - int(39 * scale)),
        (cx + int(45 * scale), cy),
        (cx - int(30 * scale), cy + int(39 * scale)),
    ]
    draw.polygon(play, fill=TEAL)


def make_icon() -> None:
    size = 512
    image = gradient(size, size)
    draw = ImageDraw.Draw(image)
    # Soft halo behind the TV mark.
    for radius, alpha in ((210, 24), (175, 34), (140, 42)):
        overlay = Image.new("RGBA", image.size, (0, 0, 0, 0))
        od = ImageDraw.Draw(overlay)
        od.ellipse((256 - radius, 248 - radius, 256 + radius, 248 + radius), fill=(*TEAL, alpha))
        image = Image.alpha_composite(image.convert("RGBA"), overlay).convert("RGB")
    draw = ImageDraw.Draw(image)
    tv_device(draw, 256, 238, 0.86)
    draw.text((256, 430), "PowerTV", font=font(48, bold=True), fill=WHITE, anchor="mm")
    out = RES / "drawable-xxxhdpi" / "app_icon.png"
    image.save(out, optimize=True)
    out2 = RES / "drawable-nodpi" / "app_icon.png"
    image.resize((256, 256), Image.Resampling.LANCZOS).save(out2, optimize=True)


def make_banner() -> None:
    # 640x360 = 320x180dp at xhdpi, the size Android TV expects.
    width, height = 640, 360
    image = gradient(width, height)
    draw = ImageDraw.Draw(image)
    overlay = Image.new("RGBA", image.size, (0, 0, 0, 0))
    od = ImageDraw.Draw(overlay)
    od.ellipse((-120, -90, 350, 360), fill=(*TEAL_DARK, 115))
    od.ellipse((360, 90, 760, 480), fill=(18, 90, 125, 95))
    image = Image.alpha_composite(image.convert("RGBA"), overlay).convert("RGB")
    draw = ImageDraw.Draw(image)
    # Left-aligned wordmark and promise; the TV lives on the right.
    draw.text((42, 82), "PowerTV", font=font(62, bold=True), fill=WHITE)
    draw.text((45, 162), "LIVE TV, BUILT FOR", font=font(20, bold=True), fill=TEAL)
    draw.text((45, 190), "THE BIG SCREEN", font=font(20, bold=True), fill=TEAL)
    draw.text((45, 246), "44,000+ channels  ·  Remote ready", font=font(17), fill=MUTED)
    tv_device(draw, 492, 154, 0.57)
    draw.rounded_rectangle((434, 287, 550, 318), radius=15, fill=TEAL)
    draw.text((492, 303), "ANDROID TV", font=font(12, bold=True), fill=(5, 24, 34), anchor="mm")
    out = RES / "drawable-xhdpi" / "tv_banner.png"
    image.save(out, optimize=True)


def make_splash_icon() -> None:
    """Make an Android 12+ splash icon that survives the circular mask.

    The system displays windowSplashScreenAnimatedIcon on a 288dp canvas but
    exposes only the central 192dp circle. The full launcher icon (including
    its PowerTV wordmark) therefore has to sit smaller than that circle; using
    app_icon directly cuts the bottom of the wordmark off. Keep the same art
    at 600/864 of the canvas, centred, transparent outside the 192dp safe
    circle so an OEM square mask also shows a clean circular badge.
    """
    size = 864
    icon_size = 600
    canvas = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    icon = Image.open(RES / "drawable-xxxhdpi" / "app_icon.png").convert("RGBA")
    icon = icon.resize((icon_size, icon_size), Image.Resampling.LANCZOS)
    offset = (size - icon_size) // 2
    canvas.alpha_composite(icon, (offset, offset))
    mask = Image.new("L", (size, size), 0)
    safe_radius = size // 3
    ImageDraw.Draw(mask).ellipse(
        (
            size // 2 - safe_radius,
            size // 2 - safe_radius,
            size // 2 + safe_radius,
            size // 2 + safe_radius,
        ),
        fill=255,
    )
    canvas.putalpha(mask)
    out = RES / "drawable-nodpi" / "splash_icon.png"
    canvas.save(out, optimize=True)


if __name__ == "__main__":
    make_icon()
    make_banner()
    make_splash_icon()
    print("Generated app icon, TV banner and splash icon.")
