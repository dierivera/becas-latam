"""Recurring official scholarship programs, checked weekly.

Most governments publish their programs as prose pages rather than as a
structured list, so we keep a small reviewed registry (programs.json) of
official pages. Each run fetches every page once (our own User-Agent, a polite
delay, robots-allowed paths only) and keeps only the programs whose page still
answers. No deadline is guessed: the app shows these as "consulta la
convocatoria vigente" and links to the official page.
"""
import json
import time
from pathlib import Path
from urllib.request import Request, urlopen

USER_AGENT = "BecasLATAMBot/0.1 (+https://www.clubstudiohq.com/becaslatam/)"
REGISTRY = Path(__file__).with_name("programs.json")
PAUSE_SECONDS = 2.0
TIMEOUT_SECONDS = 30


def _is_alive(url):
    request = Request(url, headers={"User-Agent": USER_AGENT})
    try:
        with urlopen(request, timeout=TIMEOUT_SECONDS) as response:
            return 200 <= response.status < 300
    except OSError as error:
        print(f"programs: {url} unreachable ({error})")
        return False


def fetch_all():
    items = []
    for entry in json.loads(REGISTRY.read_text(encoding="utf-8")):
        time.sleep(PAUSE_SECONDS)
        if not _is_alive(entry["url"]):
            continue
        items.append({
            "id": "programa:" + entry["id"],
            "source": entry["source"],
            "country": entry["country"],
            "category": entry["category"],
            "title": entry["title"],
            "call_number": "",
            "criterion": "Consulta la convocatoria vigente",
            "deadline": None,
            "url": entry["url"],
        })
    return items
