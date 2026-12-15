"""Run every source, merge, and write data/becas.json.

A source that fails keeps its previous entries, so one broken site never
empties the app. Entries that expired more than KEEP_DAYS ago are dropped.
"""
import json
import sys
from datetime import date, datetime, timedelta, timezone
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent))
from sources import programs, rree_cr  # noqa: E402
from upload import upload_to_firestore  # noqa: E402

OUTPUT = Path(__file__).resolve().parent.parent / "data" / "becas.json"
KEEP_DAYS = 14
SOURCES = {"rree-cr": rree_cr.fetch_all, "programa": programs.fetch_all}


def load_previous():
    if not OUTPUT.exists():
        return []
    return json.loads(OUTPUT.read_text(encoding="utf-8")).get("becas", [])


def not_long_expired(item, today):
    deadline = item.get("deadline")
    if not deadline:
        return True
    return date.fromisoformat(deadline) >= today - timedelta(days=KEEP_DAYS)


def merge(previous, fresh_by_source):
    """Fresh data replaces a source's old entries; failed sources keep theirs."""
    merged = []
    for prefix, fresh in fresh_by_source.items():
        if fresh is None:
            merged.extend(i for i in previous if i["id"].startswith(prefix + ":"))
        else:
            merged.extend(fresh)
    unique = {}
    for item in merged:  # a call listed on two pages must appear once
        unique.setdefault(item["id"], item)
    return list(unique.values())


def main():
    today = date.today()
    previous = load_previous()
    fresh = {}
    for prefix, fetch in SOURCES.items():
        try:
            fresh[prefix] = fetch()
            print(f"{prefix}: {len(fresh[prefix])} entries")
        except Exception as error:  # keep going; report and reuse old data
            print(f"{prefix}: FAILED ({error})", file=sys.stderr)
            fresh[prefix] = None
    becas = [b for b in merge(previous, fresh) if not_long_expired(b, today)]
    becas.sort(key=lambda b: (b["deadline"] or "9999-12-31", b["title"]))
    payload = {
        "generated_at": datetime.now(timezone.utc).isoformat(timespec="seconds"),
        "count": len(becas),
        "becas": becas,
    }
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text(json.dumps(payload, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"wrote {len(becas)} entries to {OUTPUT}")
    if any(v is not None for v in fresh.values()):
        upload_to_firestore(becas)
    return 0 if any(v is not None for v in fresh.values()) else 1


if __name__ == "__main__":
    sys.exit(main())
