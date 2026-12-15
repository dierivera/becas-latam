"""Costa Rica Ministry of Foreign Affairs (RREE) scholarship list.

Reads the same public list endpoint the rree.go.cr page itself uses. We keep
only the listing metadata and a link back to the official page, as the site's
robots.txt asks for reference-style use.
"""
import html
import re
import time
from datetime import date
from urllib.parse import urlencode
from urllib.request import Request, urlopen

BASE = "https://www.rree.go.cr/"
ENDPOINT = BASE + "files/includes/content-load.php"
USER_AGENT = "BecasLATAMBot/0.1 (+https://www.clubstudiohq.com/becaslatam/)"
PAGE_SIZE = 25
MAX_PAGES = 40
PAUSE_SECONDS = 1.5

MONTHS = {
    "ENERO": 1, "FEBRERO": 2, "MARZO": 3, "ABRIL": 4, "MAYO": 5, "JUNIO": 6,
    "JULIO": 7, "AGOSTO": 8, "SEPTIEMBRE": 9, "SETIEMBRE": 9, "OCTUBRE": 10,
    "NOVIEMBRE": 11, "DICIEMBRE": 12,
}

INTERNATIONAL = "Internacional"
# When the ministry leaves the country blank, the title sometimes names it.
TITLE_COUNTRY_HINTS = (("malta", "Malta"), ("erasmus", "Unión Europea"))
# Multi-sponsor or non-country entries that would otherwise each become their own group.
INTERNATIONAL_BODIES = ("organización de los estados americanos",)


def normalize_country(raw, title):
    """One clean destination per scholarship, so the app's country picker stays tidy.

    'Francia/Unión Europea' -> 'Francia'; blank -> inferred from the title, else 'Internacional'.
    """
    country = (raw or "").split("/")[0].strip()
    if country.lower() in INTERNATIONAL_BODIES:
        return INTERNATIONAL
    if country:
        return country
    lowered = (title or "").lower()
    return next((name for hint, name in TITLE_COUNTRY_HINTS if hint in lowered), INTERNATIONAL)


ITEM_RE = re.compile(r"<li>(.*?)</li>", re.S)
HREF_RE = re.compile(r'href="([^"]+)"')
SPAN_RE = re.compile(r'<span class="(meta\w+)">(.*?)</span>', re.S)
DATE_RE = re.compile(r"([A-ZÁÉÍÓÚ]+)\s+(\d{1,2}),\s*(\d{4})", re.I)


def _clean(text):
    return re.sub(r"\s+", " ", html.unescape(re.sub(r"<[^>]+>", "", text))).strip()


def parse_deadline(text):
    """'Expira en DICIEMBRE  15, 2026' -> '2026-12-15' (None if unparseable)."""
    match = DATE_RE.search(text or "")
    if not match:
        return None
    month = MONTHS.get(match.group(1).upper())
    if not month:
        return None
    try:
        return date(int(match.group(3)), month, int(match.group(2))).isoformat()
    except ValueError:
        return None


def parse_page(markup):
    """Turn one page of list markup into a list of scholarship dicts."""
    items = []
    for block in ITEM_RE.findall(markup):
        href = HREF_RE.search(block)
        if not href:
            continue
        link = html.unescape(href.group(1))
        beca_id = re.search(r"beca=(\d+)", link)
        if not beca_id:
            continue
        spans = {}
        for key, value in SPAN_RE.findall(block):
            spans.setdefault(key, []).append(_clean(value))
        normal = spans.get("metaNormal", [])
        if any(i["id"] == "rree-cr:" + beca_id.group(1) for i in items):
            continue  # the ministry lists some calls twice
        items.append({
            "id": "rree-cr:" + beca_id.group(1),
            "source": "Ministerio de Relaciones Exteriores de Costa Rica",
            "country": normalize_country((spans.get("metaQuote") or [""])[0], (spans.get("metaTitle") or [""])[0]),
            "category": (spans.get("metaCategory") or [""])[0],
            "title": (spans.get("metaTitle") or [""])[0],
            "call_number": next((n.split(":", 1)[1].strip() for n in normal
                                 if n.lower().startswith(("número", "numero"))), ""),
            "criterion": next((n.split(":", 1)[1].strip() for n in normal
                               if n.lower().startswith("criterio")), ""),
            "deadline": parse_deadline((spans.get("metaDate") or [""])[0]),
            "url": BASE + link,
        })
    return items


def _fetch(offset):
    query = urlencode({
        "accion": "becas-estudio", "tipo_divulgacion": "BEC", "tipo_beca": 0,
        "area_estudio": 0, "pais_destino": 0, "organismo": 0, "modalidad": 0,
        "criterio": 0, "fechaDespues": "", "fechaAntes": "", "convocatoria": "",
        "palabra": "", "offset": offset, "limit": PAGE_SIZE,
    })
    request = Request(ENDPOINT + "?" + query, headers={"User-Agent": USER_AGENT})
    with urlopen(request, timeout=30) as response:
        return response.read().decode("utf-8", errors="replace")


def fetch_all():
    """Fetch every page politely; stop at the first short page."""
    results = []
    offset = 0
    for _ in range(MAX_PAGES):
        page = parse_page(_fetch(offset))
        results.extend(page)
        if len(page) < PAGE_SIZE:
            break
        offset += PAGE_SIZE  # the site's own pager steps by limit + 1, skipping one
        time.sleep(PAUSE_SECONDS)
    return results
