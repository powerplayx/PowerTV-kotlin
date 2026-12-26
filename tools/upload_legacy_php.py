"""Upload the legacy PHP player to powerplayx.com/PowerTV/ over FTP(S).

Credentials are never stored in this repository. Provide them through the
environment (recommended) or command-line options:

    POWERTV_FTP_HOST=powerplayx.com
    POWERTV_FTP_USER=your-ftp-user
    POWERTV_FTP_PASSWORD=your-ftp-password
    python tools/upload_legacy_php.py --dry-run
    python tools/upload_legacy_php.py

Use --tls for explicit FTPS where the server supports it. Each file is first
stored under a temporary name and then renamed over the destination, so the
live index.php is not truncated while it is being uploaded.
"""

from __future__ import annotations

import argparse
import ftplib
import os
import sys
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
DEFAULT_LOCAL = ROOT / "php"
DEFAULT_REMOTE = "/PowerTV/"


def connect(host: str, port: int, user: str, password: str, use_tls: bool) -> ftplib.FTP:
    if use_tls:
        ftp: ftplib.FTP = ftplib.FTP_TLS()
        ftp.connect(host, port, timeout=40)
        ftp.login(user, password)
        ftp.prot_p()
    else:
        ftp = ftplib.FTP()
        ftp.connect(host, port, timeout=40)
        ftp.login(user, password)
    ftp.set_pasv(True)
    return ftp


def ensure_remote_directory(ftp: ftplib.FTP, remote_root: str, relative_parent: str) -> None:
    ftp.cwd("/")
    for part in [p for p in (remote_root + "/" + relative_parent).split("/") if p]:
        try:
            ftp.cwd(part)
        except ftplib.error_perm:
            ftp.mkd(part)
            ftp.cwd(part)


def collect_files(local_root: Path) -> list[Path]:
    return sorted(
        path
        for path in local_root.rglob("*")
        if path.is_file()
        and path.name.lower().endswith((".log", ".tmp", ".idsig")) is False
        and path.name != ".DS_Store"
    )


def upload_one(ftp: ftplib.FTP, remote_root: str, local_root: Path, path: Path) -> None:
    relative = path.relative_to(local_root)
    remote_parent = relative.parent.as_posix()
    ensure_remote_directory(ftp, remote_root, "" if remote_parent == "." else remote_parent)
    final_name = relative.name
    temp_name = f".{final_name}.powerplayx-upload"
    with path.open("rb") as handle:
        ftp.storbinary(f"STOR {temp_name}", handle, blocksize=64 * 1024)
    try:
        try:
            ftp.delete(final_name)
        except ftplib.error_perm:
            pass
        ftp.rename(temp_name, final_name)
    except Exception:
        try:
            ftp.delete(temp_name)
        except Exception:
            pass
        raise


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--host", default=os.environ.get("POWERTV_FTP_HOST", "powerplayx.com"))
    parser.add_argument("--port", type=int, default=int(os.environ.get("POWERTV_FTP_PORT", "21")))
    parser.add_argument("--user", default=os.environ.get("POWERTV_FTP_USER", ""))
    parser.add_argument("--password", default=os.environ.get("POWERTV_FTP_PASSWORD", ""))
    parser.add_argument("--remote", default=os.environ.get("POWERTV_FTP_REMOTE", DEFAULT_REMOTE))
    parser.add_argument("--local", type=Path, default=DEFAULT_LOCAL)
    parser.add_argument("--tls", action="store_true", help="Use explicit FTPS (AUTH TLS)")
    parser.add_argument("--dry-run", action="store_true", help="List files without connecting")
    args = parser.parse_args()

    local_root = args.local.resolve()
    if not (local_root / "index.php").is_file():
        parser.error(f"{local_root} does not contain index.php")
    if not args.remote.startswith("/"):
        parser.error("--remote must be an absolute FTP path such as /PowerTV/")

    files = collect_files(local_root)
    total_bytes = sum(path.stat().st_size for path in files)
    print(f"{len(files)} files, {total_bytes:,} bytes -> {args.host}:{args.port}{args.remote}")
    if args.dry_run:
        for path in files:
            print(f"  {path.relative_to(local_root).as_posix()}  ({path.stat().st_size:,} bytes)")
        return 0
    if not args.user or not args.password:
        print(
            "Missing FTP credentials. Set POWERTV_FTP_USER and POWERTV_FTP_PASSWORD, "
            "or pass --user/--password.\nNothing was uploaded.",
            file=sys.stderr,
        )
        return 2

    ftp = connect(args.host, args.port, args.user, args.password, args.tls)
    try:
        for index, path in enumerate(files, start=1):
            upload_one(ftp, args.remote, local_root, path)
            print(f"[{index:03d}/{len(files):03d}] uploaded {path.relative_to(local_root).as_posix()}")
    finally:
        try:
            ftp.quit()
        except Exception:
            ftp.close()
    print("Upload complete.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
