"""Generate the PowerTV launcher icons, Android TV banner and splash icon.

Channel artwork is not bundled; runtime logos are fetched from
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
TV_FILL = (8, 24, 35)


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


def launcher_background_master(size: int) -> Image.Image:
    """Full-bleed background matching ic_launcher_background.xml."""
    image = Image.new("RGB", (size, size), BG_TOP)
    draw = ImageDraw.Draw(image)
    center = size / 2
    for radius, color in (
        (38, (10, 34, 43)),
        (28, (13, 44, 53)),
        (18, (16, 54, 63)),
    ):
        r = size * radius / 108
        draw.ellipse((center - r, center - r, center + r, center + r), fill=color)
    return image


def draw_launcher_tv(draw: ImageDraw.ImageDraw, size: int, tv_width: float) -> None:
    """Draw the larger TV/play mark used by the adaptive launcher foreground."""
    scale = tv_width / 54.0
    cx = cy = size / 2

    def x(unit: float) -> float:
        return cx + (unit - 54) * scale

    def y(unit: float) -> float:
        return cy + (unit - 54) * scale

    stroke = max(1, round(4 * scale))
    draw.rounded_rectangle(
        (x(27), y(36), x(81), y(72)),
        radius=6 * scale,
        fill=TV_FILL,
        outline=TEAL,
        width=stroke,
    )
    antenna = 2.4 * scale
    draw.ellipse(
        (x(54) - antenna, y(31) - antenna, x(54) + antenna, y(31) + antenna),
        fill=TEAL,
    )
    draw.polygon(((x(47), y(44)), (x(68), y(54)), (x(47), y(64))), fill=TEAL)
    draw.line(((x(42), y(78)), (x(66), y(78))), fill=TEAL, width=stroke)
    cap = stroke / 2
    for unit in (42, 66):
        draw.ellipse(
            (x(unit) - cap, y(78) - cap, x(unit) + cap, y(78) + cap),
            fill=TEAL,
        )


def make_launcher_icons() -> None:
    """Generate the adaptive foreground and legacy API 23-25 launcher icons."""
    # Adaptive foreground: 108 dp layer at xxxhdpi, transparent outside the mark.
    # 504/864 of the canvas = 63 dp wide, filling the 72 dp visible mask
    # (about 87%) while keeping the rounded TV mark inside the circle.
    foreground_hi = Image.new("RGBA", (864, 864), (0, 0, 0, 0))
    draw_launcher_tv(ImageDraw.Draw(foreground_hi), 864, 504)
    foreground = foreground_hi.resize((432, 432), Image.Resampling.LANCZOS)
    foreground.save(RES / "drawable-xxxhdpi" / "ic_launcher_foreground.png", optimize=True)

    # Legacy icons fill the normal icon canvas with the same artwork.
    master_hi = launcher_background_master(864)
    draw_launcher_tv(ImageDraw.Draw(master_hi), 864, 604)
    round_hi = master_hi.convert("RGBA")
    mask = Image.new("L", (864, 864), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, 863, 863), fill=255)
    round_hi.putalpha(mask)
    master = master_hi.resize((432, 432), Image.Resampling.LANCZOS)
    round_master = round_hi.resize((432, 432), Image.Resampling.LANCZOS)

    for density, size in {
        "mdpi": 48,
        "hdpi": 72,
        "xhdpi": 96,
        "xxhdpi": 144,
        "xxxhdpi": 192,
    }.items():
        out_dir = RES / f"mipmap-{density}"
        out_dir.mkdir(parents=True, exist_ok=True)
        master.resize((size, size), Image.Resampling.LANCZOS).save(
            out_dir / "ic_launcher.png", optimize=True
        )
        round_master.resize((size, size), Image.Resampling.LANCZOS).save(
            out_dir / "ic_launcher_round.png", optimize=True
        )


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
    make_launcher_icons()
    make_banner()
    make_splash_icon()
    print("Generated app icon, TV banner and splash icon.")
