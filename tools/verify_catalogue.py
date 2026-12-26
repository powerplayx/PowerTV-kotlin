"""Verify the bundled PowerTV catalogue and the SQL used by the Android app.

This is a desktop-side safety net. It exercises the real 44,614-row seed
against the same WHERE, LIKE ... ESCAPE, sorting and keyset-boundary SQL that
ChannelRepository/ChannelFilterSql use. It also simulates the on-device CRUD
flow on a temporary copy, leaving the bundled database byte-for-byte intact.
"""

from __future__ import annotations

import hashlib
import shutil
import sqlite3
import tempfile
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
ASSET_DB = ROOT / "app" / "src" / "main" / "assets" / "powertv-channels.sqlite"
PHP_DB = ROOT / "php" / "powertv-channels.sqlite"
PHP_CHANNELS = ROOT / "php" / "channels"
ASSETS = ROOT / "app" / "src" / "main" / "assets"

FROM = "FROM channels c LEFT JOIN favorites f ON f.channel_id = c.id"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1024 * 1024), b""):
            digest.update(chunk)
    return digest.hexdigest()


def escape_like(value: str) -> str:
    return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")


def where(filter_: dict) -> tuple[str, list[str]]:
    parts: list[str] = []
    args: list[str] = []
    query = filter_.get("query", "").strip()
    if query:
        parts.append("c.name LIKE ? ESCAPE '\\'")
        args.append("%" + escape_like(query) + "%")
    if filter_.get("category") is not None:
        parts.append("c.cat = ?")
        args.append(filter_["category"])
    if filter_.get("country") is not None:
        parts.append("c.country = ?")
        args.append(filter_["country"])
    if filter_.get("favoritesOnly"):
        parts.append("f.channel_id IS NOT NULL")
    return " AND ".join(parts), args


def order_by(descending: bool, reverse: bool = False) -> str:
    descending = (not descending) if reverse else descending
    direction = "DESC" if descending else "ASC"
    return f"c.name COLLATE NOCASE {direction}, c.id {direction}"


def boundary_sql(filter_: dict, descending: bool, name: str, cid: str, direction: int) -> tuple[str, list[str]]:
    base, args = where(filter_)
    greater = (not descending and direction > 0) or (descending and direction < 0)
    op = ">" if greater else "<"
    boundary = f"(c.name COLLATE NOCASE {op} ? OR (c.name COLLATE NOCASE = ? AND c.id {op} ?))"
    sql = boundary if not base else f"{base} AND {boundary}"
    return sql, args + [name, name, cid]


def ids(con: sqlite3.Connection, filter_: dict, descending: bool) -> list[tuple[str, str]]:
    sql, args = where(filter_)
    prefix = f"SELECT c.id, c.name {FROM}"
    if sql:
        prefix += f" WHERE {sql}"
    prefix += f" ORDER BY {order_by(descending)}"
    return con.execute(prefix, args).fetchall()


def adjacent(
    con: sqlite3.Connection,
    filter_: dict,
    descending: bool,
    name: str,
    cid: str,
    direction: int,
) -> str | None:
    sql, args = boundary_sql(filter_, descending, name, cid, direction)
    row = con.execute(
        f"SELECT c.id {FROM} WHERE {sql} "
        f"ORDER BY {order_by(descending, reverse=direction < 0)} LIMIT 1",
        args,
    ).fetchone()
    return row[0] if row else None


def main() -> None:
    assert ASSET_DB.is_file(), f"Missing bundled catalogue: {ASSET_DB}"
    assert ASSET_DB.read_bytes() == PHP_DB.read_bytes(), "Bundled seed differs from php/powertv-channels.sqlite"

    assets = [p for p in ASSETS.rglob("*") if p.is_file()]
    assert assets == [ASSET_DB], f"Unexpected files bundled in assets: {[p.name for p in assets]}"

    con = sqlite3.connect(f"file:{ASSET_DB.as_posix()}?mode=ro", uri=True)
    channel_count = con.execute("SELECT COUNT(*) FROM channels").fetchone()[0]
    category_count = con.execute("SELECT COUNT(*) FROM categories").fetchone()[0]
    country_count = con.execute("SELECT COUNT(*) FROM countries").fetchone()[0]
    assert (channel_count, category_count, country_count) == (44614, 20, 233), (
        channel_count,
        category_count,
        country_count,
    )

    http_rows = con.execute(
        "SELECT COUNT(*) FROM channels WHERE url LIKE 'http://%' OR url LIKE 'https://%'"
    ).fetchone()[0]
    yt_only_rows = con.execute(
        "SELECT COUNT(*) FROM channels WHERE COALESCE(url,'')='' "
        "AND COALESCE(youtube_urls,'')<>''"
    ).fetchone()[0]
    legacy_rows = con.execute(
        "SELECT COUNT(*) FROM channels WHERE COALESCE(url,'')<>'' "
        "AND url NOT LIKE 'http://%' AND url NOT LIKE 'https://%'"
    ).fetchone()[0]
    assert http_rows + yt_only_rows + legacy_rows == channel_count

    logos = con.execute("SELECT id, logo FROM channels").fetchall()
    relative_logos = 0
    absolute_logos = 0
    empty_logos = 0
    for _, logo in logos:
        if not logo:
            empty_logos += 1
        elif logo.startswith(("http://", "https://")):
            absolute_logos += 1
        else:
            relative_logos += 1
            assert logo.startswith("channels/"), f"Unexpected relative logo path: {logo!r}"
            assert (PHP_CHANNELS / Path(logo).name).is_file(), f"Server logo missing from php: {logo}"
    assert relative_logos == 652, relative_logos
    con.close()

    with tempfile.TemporaryDirectory(prefix="powertv-verify-", ignore_cleanup_errors=True) as temp_dir:
        copy = Path(temp_dir) / "powertv-test.sqlite"
        shutil.copyfile(ASSET_DB, copy)
        test = sqlite3.connect(copy)
        test.execute(
            "CREATE TABLE favorites (channel_id TEXT PRIMARY KEY, created_at INTEGER NOT NULL DEFAULT 0)"
        )
        # Favourite rows used by the keyset/sort checks.
        test.execute("INSERT INTO favorites(channel_id, created_at) VALUES ('0', 1)")
        test.execute("INSERT INTO favorites(channel_id, created_at) VALUES ('1', 1)")
        test.execute("INSERT INTO favorites(channel_id, created_at) VALUES ('2', 1)")
        test.execute(
            "INSERT INTO channels(id,name,url,logo,logo_remote,logo_source,cat,cat_name,country,country_name,flag,lang,group_name,hd,source,is_geo_blocked,worldstv_nsfw) "
            "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
            (
                "local-test",
                "100% TV_Test",
                "https://example.com/live.m3u8",
                "channels/test.png",
                "",
                "in-app",
                "news",
                "News",
                "US",
                "United States",
                "🇺🇸",
                "English",
                "Test group",
                0,
                "in-app",
                0,
                0,
            ),
        )
        test.commit()

        filters = [
            {},
            {"query": "news"},
            {"query": "100%"},
            {"category": "news"},
            {"country": "US"},
            {"favoritesOnly": True},
            {"query": "tv", "category": "news", "country": "US"},
            {"query": "tv", "category": "news", "country": "US", "favoritesOnly": True},
        ]

        checks = 0
        for filter_ in filters:
            for descending in (False, True):
                ordered = ids(test, filter_, descending)
                if filter_.get("query") == "100%":
                    assert any(cid == "local-test" for cid, _ in ordered), (
                        "LIKE escaping failed: inserted % / _ channel was not found"
                    )
                if not ordered:
                    continue
                positions = sorted({0, 1, len(ordered) // 2, max(0, len(ordered) - 2), len(ordered) - 1})
                for pos in positions:
                    cid, name = ordered[pos]
                    for direction in (-1, 1):
                        expected = None
                        target = pos + direction
                        if 0 <= target < len(ordered):
                            expected = ordered[target][0]
                        actual = adjacent(test, filter_, descending, name, cid, direction)
                        assert actual == expected, (
                            "adjacent mismatch",
                            filter_,
                            descending,
                            pos,
                            direction,
                            expected,
                            actual,
                        )
                        checks += 1

        # Simulate the repository's insert -> favourite -> update -> delete flow.
        assert test.execute(
            "SELECT name FROM channels WHERE id='local-test'"
        ).fetchone()[0] == "100% TV_Test"
        assert test.execute("SELECT COUNT(*) FROM favorites WHERE channel_id='local-test'").fetchone()[0] == 0
        test.execute("INSERT INTO favorites(channel_id, created_at) VALUES ('local-test', 2)")
        test.execute("UPDATE channels SET name=?, url=? WHERE id=?", ("Renamed TV", "https://example.com/new.m3u8", "local-test"))
        assert test.execute("SELECT name, url FROM channels WHERE id='local-test'").fetchone() == (
            "Renamed TV",
            "https://example.com/new.m3u8",
        )
        test.execute("DELETE FROM favorites WHERE channel_id='local-test'")
        test.execute("DELETE FROM channels WHERE id='local-test'")
        test.commit()
        assert test.execute("SELECT COUNT(*) FROM channels").fetchone()[0] == channel_count
        assert test.execute("SELECT COUNT(*) FROM favorites WHERE channel_id='local-test'").fetchone()[0] == 0
        test.close()

    print(f"PASS: {channel_count:,} channels, {category_count} categories, {country_count} countries")
    print(f"      {http_rows:,} HTTP(S) streams, {yt_only_rows:,} YouTube-only fallbacks, {legacy_rows} legacy non-HTTP rows")
    print(f"      logos: {relative_logos} server paths (all present on server), {absolute_logos} absolute, {empty_logos} empty")
    print(f"      {checks} keyset adjacent-row checks passed with AZ/ZA sorting and combined filters")
    print("      insert / favorite / update / delete simulation passed")
    print(f"      seed SHA-256 {sha256(ASSET_DB)}")


if __name__ == "__main__":
    main()
