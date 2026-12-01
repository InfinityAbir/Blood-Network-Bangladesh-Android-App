"""
Builds the Play Store image set from real emulator captures.

  store-assets/playstore/real/screens/*.png         cropped device captures (status bar removed)
  store-assets/playstore/real/NN-*.html             editable 1080x1920 slide masters
  store-assets/playstore/real/NN-*-1080x1920.png    rendered slides (upload order)
  store-assets/blood-network-icon-512.png           store icon from the real launcher vector
  store-assets/blood-network-feature-1024x500.png   feature graphic

Run:  python store-assets/_tools/build_store_assets.py
"""
import os
import re
import subprocess
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
STORE = ROOT / "store-assets"
RAW = STORE / "_shots" / "raw"
REAL = STORE / "playstore" / "real"
SCREENS = REAL / "screens"
RENDER = STORE / "_render"

EDGE = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
STATUS_BAR = 112  # px of AOSP status bar at 1080x2400 / 420dpi

# A few captures are mid-scroll; trim a little more off the top so no text line is sliced.
EXTRA_TOP = {"result": 58}

SLIDES = [
    ("01", "landing", "01-landing.png", "Blood Network Bangladesh",
     'Find blood donors<br>across <span class="r">Bangladesh</span>',
     "A free blood donation network for every district"),
    ("02", "dashboard", "02-dashboard.png", "Your dashboard",
     'One app for <span class="r">donors</span><br>and patients',
     "Donors, requests, matches and alerts in one place"),
    ("03", "find-blood", "05-results.png", "Find Blood",
     'Search donors by<br>group and <span class="r">district</span>',
     "Filter by blood group, division, district and upazila"),
    ("04", "request-blood", "12-request-blood.png", "Request Blood",
     'Post a blood request<br>in <span class="r">a minute</span>',
     "Hospital, units, urgency and contact in one short form"),
    ("05", "my-requests", "06-requests.png", "My Requests",
     'Track every request<br>to <span class="r">fulfilment</span>',
     "See what is open, partially fulfilled and completed"),
    ("06", "my-matches", "08-matches.png", "My Matches",
     'Get matched with<br><span class="r">urgent</span> requests',
     "Respond to requests that fit your group and location"),
    ("07", "notifications", "09-notifications.png", "Notifications",
     'Instant alerts when<br>blood is <span class="r">needed</span>',
     "Push notifications the moment a nearby patient needs you"),
    ("08", "eligibility", "10-eligibility.png", "Eligibility check",
     'Check your donation<br><span class="r">eligibility</span>',
     "A quick self-check built on standard donation guidelines"),
    ("09", "result", "08-eligibility-result.png", "Instant result",
     'Know your score<br>before you <span class="r">donate</span>',
     "Clear eligibility score with guidance for your next donation"),
    ("10", "donor-profile", "11-donor-profile.png", "Donor profile",
     'Keep your donor<br>profile <span class="r">up to date</span>',
     "Blood group, area, availability and last donation date"),
    ("11", "assistant", "13-chatbot.png", "AI Assistant",
     'Ask the assistant<br><span class="r">anything</span>',
     "Answers about donation, eligibility and compatibility"),
    ("12", "about", "14-about.png", "About",
     'Built in Bangladesh,<br>for <span class="r">Bangladesh</span>',
     "Blood Network Bangladesh is built and maintained locally"),
]

TEMPLATE = """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8">
<style>
  @font-face {{ font-family: 'SlideSans'; src: local('Segoe UI Semibold'), local('Segoe UI'); }}
  * {{ margin:0; padding:0; box-sizing:border-box; }}
  html, body {{ width:1080px; height:1920px; overflow:hidden; }}
  body {{
    background:
      radial-gradient(680px 420px at 8% 0%, #FFE9E7 0%, rgba(255,233,231,0) 62%),
      radial-gradient(760px 460px at 96% 6%, #FFF0EE 0%, rgba(255,240,238,0) 60%),
      #FFF8F7;
    font-family:'Segoe UI', Arial, sans-serif;
    display:flex; flex-direction:column; align-items:center;
  }}
  .pill {{
    margin-top:66px; background:#FCE3E1; color:#B3261E;
    font-size:30px; font-weight:700; letter-spacing:.2px;
    padding:14px 38px; border-radius:100px;
  }}
  h1 {{
    margin:24px 44px 0; font-size:92px; line-height:1.14; font-weight:800;
    letter-spacing:-1.8px; color:#1C1211; text-align:center;
  }}
  h1 .r {{ color:#C62828; }}
  .sub {{ margin-top:20px; font-size:33px; line-height:1.3; font-weight:500;
          color:#6E6260; text-align:center; padding:0 90px; }}
  .phone {{
    margin-top:44px; width:664px; height:1381px; border:12px solid #17100F;
    border-radius:62px; background:#0B0F1A; overflow:hidden;
    box-shadow:0 26px 64px rgba(120,0,0,.22);
  }}
  .phone img {{ display:block; width:640px; height:1357px; object-fit:cover; object-position:top; }}
</style></head>
<body>
  <div class="pill">{pill}</div>
  <h1>{title}</h1>
  <div class="sub">{sub}</div>
  <div class="phone"><img src="screens/{shot}.png"></div>
</body></html>
"""


def crop_screens():
    SCREENS.mkdir(parents=True, exist_ok=True)
    used = {}
    for num, slug, raw_name, *_ in SLIDES:
        src = RAW / raw_name
        if not src.exists():
            sys.exit(f"missing capture: {src}")
        dst = SCREENS / f"{slug}.png"
        im = Image.open(src).convert("RGB")
        w, h = im.size
        top = STATUS_BAR + EXTRA_TOP.get(slug, 0)
        im.crop((0, top, w, h)).save(dst, "PNG")
        used[slug] = (w, h - top)
    return used


def render(html_path, out_path, w, h):
    subprocess.run(
        [EDGE, "--headless=new", "--disable-gpu", "--hide-scrollbars",
         "--force-device-scale-factor=1", f"--window-size={w},{h}",
         "--virtual-time-budget=4000", f"--screenshot={out_path}",
         Path(html_path).as_uri()],
        check=True, capture_output=True,
    )


def main():
    sizes = crop_screens()
    print("cropped:", sizes["landing"])

    for num, slug, _raw, pill, title, sub in SLIDES:
        html = TEMPLATE.format(pill=pill, title=title, sub=sub, shot=slug)
        hp = REAL / f"{num}-{slug}.html"
        hp.write_text(html, encoding="utf-8")
        out = REAL / f"{num}-{slug}-1080x1920.png"
        render(hp, out, 1080, 1920)
        with Image.open(out) as im:
            print(f"{out.name:34} {im.size[0]}x{im.size[1]}  {out.stat().st_size//1024} KB")

    icon_html = RENDER / "icon.html"
    icon_out = STORE / "blood-network-icon-512.png"
    render(icon_html, icon_out, 512, 512)
    with Image.open(icon_out) as im:
        print(f"{icon_out.name:34} {im.size[0]}x{im.size[1]}")

    feat_html = RENDER / "feature.html"
    feat_out = STORE / "blood-network-feature-1024x500.png"
    render(feat_html, feat_out, 1024, 500)
    with Image.open(feat_out) as im:
        print(f"{feat_out.name:34} {im.size[0]}x{im.size[1]}")


if __name__ == "__main__":
    main()
