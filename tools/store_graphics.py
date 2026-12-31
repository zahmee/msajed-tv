"""Draws the Google Play graphics from the launcher icon of the app, so that both always match.

    python tools/store_graphics.py

Writes the icon, the feature graphic and the TV banner under app/src/main/play/listings/ar/graphics.
Needs Pillow and Microsoft Edge or Google Chrome, which does the drawing. The screenshots are not made here.
"""
import re
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
OUT = ROOT / "app/src/main/play/listings/ar/graphics"
A = "{http://schemas.android.com/apk/res/android}"
BROWSERS = [Path(p) for p in (
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
)]


def color(value: str) -> tuple[str, float]:
    """Android writes #AARRGGBB, SVG wants the opacity apart."""
    return ("#" + value[3:], int(value[1:3], 16) / 255) if len(value) == 9 else (value, 1.0)


def svg_parts(name: str) -> tuple[str, str]:
    """The gradients and the shapes of a vector drawable as SVG."""
    defs, shapes = [], []

    def gradient(node) -> str:
        key = f"{name}{len(defs)}"
        stops = [(i.get(A + "offset"), i.get(A + "color")) for i in node.findall("item")] or [
            (o, node.get(A + c)) for o, c in (("0", "startColor"), (".5", "centerColor"), ("1", "endColor")) if node.get(A + c)]
        body = "".join(f'<stop offset="{o}" stop-color="{color(c)[0]}" stop-opacity="{color(c)[1]}"/>' for o, c in stops)
        if node.get(A + "type") == "radial":
            at = f'cx="{node.get(A + "centerX")}" cy="{node.get(A + "centerY")}" r="{node.get(A + "gradientRadius")}"'
            defs.append(f'<radialGradient id="{key}" gradientUnits="userSpaceOnUse" {at}>{body}</radialGradient>')
        else:
            at = " ".join(f'{s}="{node.get(A + a)}"' for s, a in (("x1", "startX"), ("y1", "startY"), ("x2", "endX"), ("y2", "endY")))
            defs.append(f'<linearGradient id="{key}" gradientUnits="userSpaceOnUse" {at}>{body}</linearGradient>')
        return f"url(#{key})"

    def walk(node):
        for child in node:
            if child.tag == "group":
                shapes.append(f'<g transform="translate({child.get(A + "translateX", "0")} {child.get(A + "translateY", "0")})">')
                walk(child)
                shapes.append("</g>")
            elif child.tag == "path":
                found = child.find(".//gradient")
                fill, alpha = (gradient(found), 1.0) if found is not None else color(child.get(A + "fillColor") or "none")
                style = [f'fill="{fill}"', f'fill-opacity="{float(child.get(A + "fillAlpha", 1)) * alpha}"']
                if child.get(A + "fillType") == "evenOdd":
                    style.append('fill-rule="evenodd"')
                if child.get(A + "strokeColor"):
                    stroke, alpha = color(child.get(A + "strokeColor"))
                    style += [f'stroke="{stroke}"', f'stroke-opacity="{float(child.get(A + "strokeAlpha", 1)) * alpha}"',
                              f'stroke-width="{child.get(A + "strokeWidth")}"',
                              f'stroke-linecap="{child.get(A + "strokeLineCap", "butt")}"',
                              f'stroke-linejoin="{child.get(A + "strokeLineJoin", "miter")}"']
                path = re.sub(r"\s+", " ", child.get(A + "pathData"))
                shapes.append(f'<path d="{path}" {" ".join(style)}/>')

    walk(ET.parse(RES / f"drawable/{name}.xml").getroot())
    return "".join(defs), "".join(shapes)


def svg(view: str, *names: str) -> str:
    parts = [svg_parts(n) for n in names]
    return (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{view}"><defs>{"".join(d for d, _ in parts)}</defs>'
            f'{"".join(s for _, s in parts)}</svg>')


def star(cx: float, cy: float, r: float) -> str:
    """Two squares, one turned: the eightfold star of the app."""
    k = r * .7071
    return (f'<path d="M{cx},{cy - r} L{cx + r},{cy} {cx},{cy + r} {cx - r},{cy}Z M{cx - k},{cy - k}H{cx + k}V{cy + k}H{cx - k}Z"/>'
            f'<circle cx="{cx}" cy="{cy}" r="{r * .38}"/>')


def cover(width: int, height: int, line: str) -> str:
    """The TV banner and the feature graphic: the name on the left, the icon on the right, as in the banner of the app."""
    u = height / 360
    step = 80 * u
    stars = "".join(star(x * step, y, 46 * u) for x in range(int(width / step) + 2) for y in (4 * u, height - 4 * u))
    rule = '<div class="rule"><i></i><b></b><i></i></div>'
    return f"""<style>
      .cover{{position:relative;width:{width}px;height:{height}px;overflow:hidden;display:flex;align-items:center;justify-content:center;
        gap:{34 * u}px;background:radial-gradient(circle at 74% 34%,#128578 0,#03534B 38%,#001E22 100%)}}
      .cover>.stars{{position:absolute;inset:0;width:100%;height:100%;fill:none;stroke:#F4D490;stroke-opacity:.16;stroke-width:{1.1 * u}}}
      .text{{position:relative;text-align:center;direction:rtl;color:#FFF6D9}}
      h1{{margin:{10 * u}px 0 {4 * u}px;font:700 {56 * u}px/1.35 Noto}} p{{margin:0 0 {14 * u}px;font:400 {21 * u}px/1.5 Noto;color:#FFDF91}}
      .mark{{position:relative;width:{222 * u}px;height:{232 * u}px}} .mark svg{{width:100%;height:100%}}
      .rule{{display:flex;align-items:center;justify-content:center;gap:{12 * u}px}}
      .rule i{{width:{92 * u}px;height:{1.6 * u}px;background:linear-gradient(90deg,transparent,#F4D490)}}
      .rule i:last-child{{transform:scaleX(-1)}}
      .rule b{{width:{11 * u}px;height:{11 * u}px;background:#FFD278;transform:rotate(45deg)}}
    </style><div class="cover"><svg class="stars">{stars}</svg>
      <div class="text">{rule}<h1>شاشة المسجد</h1><p>{line}</p>{rule}</div>
      <div class="mark">{svg("22 21 64 66", "launcher_foreground")}</div></div>"""


def draw(name: str, width: int, height: int, body: str, mode: str):
    browser = next((b for b in BROWSERS if b.exists()), None) or sys.exit("Microsoft Edge or Google Chrome is needed")
    font = "".join(f'@font-face{{font-family:Noto;font-weight:{w};src:url("{(RES / f"font/noto_naskh_arabic_{f}.ttf").as_uri()}")}}'
                   for w, f in ((400, "regular"), (700, "bold")))
    with tempfile.TemporaryDirectory(ignore_cleanup_errors=True) as folder:
        page, shot = Path(folder, "page.html"), Path(folder, "shot.png")
        page.write_text(f'<!doctype html><meta charset="utf-8"><style>{font}*{{box-sizing:border-box}}body{{margin:0}}svg{{display:block}}</style>{body}',
                        encoding="utf-8")
        # A window lower than the picture plus the browser's own bars loses its last rows.
        subprocess.run([browser, "--headless=new", "--disable-gpu", "--hide-scrollbars", "--force-device-scale-factor=1",
                        "--allow-file-access-from-files", f"--user-data-dir={folder}/profile", "--virtual-time-budget=3000",
                        f"--window-size={width},{height + 200}", f"--screenshot={shot}", page.as_uri()],
                       check=True, capture_output=True, timeout=60)
        target = OUT / name / "1.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        with Image.open(shot) as picture:
            picture.crop((0, 0, width, height)).convert(mode).save(target, optimize=True)
        print(target.relative_to(ROOT), f"{width}x{height}")


if __name__ == "__main__":
    # The middle of the adaptive icon, which every launcher shows; the store rounds the corners itself.
    draw("icon", 512, 512, f'<div style="width:512px;height:512px">{svg("15 15 78 78", "launcher_background", "launcher_foreground")}</div>', "RGBA")
    draw("feature-graphic", 1024, 500, cover(1024, 500, "مواقيت الصلاة على تلفزيون المسجد"), "RGB")
    draw("tv-banner", 1280, 720, cover(1280, 720, "مواقيت الصلاة على تلفزيون المسجد"), "RGB")
