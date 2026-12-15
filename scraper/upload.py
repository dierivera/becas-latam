"""Mirror data/becas.json into the Firestore `becas` collection.

Needs FIREBASE_SERVICE_ACCOUNT (the service-account JSON, as text) in the
environment. Without it the step is skipped, so local runs still work.
"""
import json
import os
import re
import unicodedata

COLLECTION = "becas"
BATCH_LIMIT = 400  # Firestore allows 500 operations per batch


def doc_id(item_id):
    return re.sub(r"[^A-Za-z0-9_-]", "-", item_id)


def country_key(name):
    """'España' -> 'espana', so the app can group and query reliably."""
    plain = unicodedata.normalize("NFKD", name or "").encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "-", plain.lower()).strip("-") or "otros"


def upload_to_firestore(becas):
    raw = os.environ.get("FIREBASE_SERVICE_ACCOUNT", "").strip()
    if not raw:
        print("firestore: FIREBASE_SERVICE_ACCOUNT not set, skipping upload")
        return False
    import firebase_admin  # imported late: only needed in CI
    from firebase_admin import credentials, firestore

    firebase_admin.initialize_app(credentials.Certificate(json.loads(raw)))
    db = firestore.client()
    collection = db.collection(COLLECTION)

    wanted = {doc_id(b["id"]): {**b, "country_key": country_key(b["country"])} for b in becas}
    existing = {doc.id for doc in collection.select([]).stream()}

    operations = [("set", doc_id_, data) for doc_id_, data in wanted.items()]
    operations += [("delete", old, None) for old in existing - wanted.keys()]
    for start in range(0, len(operations), BATCH_LIMIT):
        batch = db.batch()
        for kind, key, data in operations[start:start + BATCH_LIMIT]:
            if kind == "set":
                batch.set(collection.document(key), data)
            else:
                batch.delete(collection.document(key))
        batch.commit()
    print(f"firestore: {len(wanted)} written, {len(existing - wanted.keys())} removed")
    return True
