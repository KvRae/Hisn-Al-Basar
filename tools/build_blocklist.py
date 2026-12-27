#!/usr/bin/env python3
"""Turns a hosts file into sites/src/main/assets/blocklist.bin.

Usage: tools/build_blocklist.py hosts.txt sites/src/main/assets/blocklist.bin
Source: https://raw.githubusercontent.com/StevenBlack/hosts/master/alternates/porn-only/hosts (MIT)

Format: sorted signed 64-bit big-endian FNV-1a hashes of domain names (see BlockList.kt).
"""
import re
import struct
import sys

# Shared services must never be blocked as a whole, whatever the source list says.
NEVER = {
    "google.com", "youtube.com", "facebook.com", "instagram.com", "x.com", "twitter.com",
    "reddit.com", "tumblr.com", "tiktok.com", "telegram.org", "whatsapp.com", "wikipedia.org",
    "blogspot.com", "wordpress.com", "github.io", "cloudfront.net", "amazonaws.com", "akamaihd.net",
}


def fnv1a(text):
    value = 0xCBF29CE484222325
    for byte in text.encode("ascii"):
        value = ((value ^ byte) * 0x100000001B3) & 0xFFFFFFFFFFFFFFFF
    return value - (1 << 64) if value >> 63 else value


def main(source, target):
    domains = set()
    for line in open(source, encoding="utf-8"):
        parts = line.split("#")[0].split()
        if len(parts) != 2 or parts[0] != "0.0.0.0":
            continue
        name = parts[1].lower().rstrip(".").removeprefix("www.")
        if re.fullmatch(r"[a-z0-9_-]+(\.[a-z0-9_-]+)+", name) and name not in NEVER \
                and not re.fullmatch(r"[0-9.]+", name):
            domains.add(name)
    # A blocked parent already covers its subdomains.
    kept = [d for d in domains
            if not any(d.split(".", i)[-1] in domains for i in range(1, d.count(".")))]
    hashes = sorted({fnv1a(d) for d in kept})
    with open(target, "wb") as out:
        out.write(struct.pack(f">{len(hashes)}q", *hashes))
    print(f"{len(domains)} domains, {len(hashes)} entries")


main(*sys.argv[1:])
