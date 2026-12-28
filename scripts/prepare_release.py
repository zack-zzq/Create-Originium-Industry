"""Validate a v* tag against the shipped mod and expose one artifact to all three publishers."""
import hashlib
import os
import re
import subprocess
import tomllib
import uuid
from pathlib import Path
from zipfile import ZipFile


def notes_for(version: str) -> str:
    curated = Path(f"docs/releases/{version}.md")
    if curated.is_file():
        return curated.read_text(encoding="utf-8").strip()
    previous = subprocess.run(["git", "describe", "--tags", "--abbrev=0", "HEAD^"],
                              capture_output=True, text=True)
    commits = f"{previous.stdout.strip()}..HEAD" if previous.returncode == 0 else "HEAD"
    return subprocess.check_output(["git", "log", commits, "--no-merges", "--format=* %s (%h)"],
                                   text=True).strip()


def main() -> None:
    properties = Path("gradle.properties").read_text(encoding="utf-8")
    match = re.search(r"^mod_version=([0-9]+\.[0-9]+\.[0-9]+(?:-[A-Za-z0-9.-]+)?)$", properties, re.M)
    if not match or os.environ["GITHUB_REF_NAME"] != f"v{match[1]}":
        raise SystemExit("Release tag and mod_version must match")
    version = match[1]
    jar = Path(f"build/libs/create_originium_industry-{version}.jar")
    with ZipFile(jar) as package:
        metadata = tomllib.loads(package.read("META-INF/neoforge.mods.toml").decode())
        mod = metadata["mods"][0]
        if mod["modId"] != "create_originium_industry" or mod["version"] != version:
            raise SystemExit("Unexpected mod ID or version inside the JAR")
        package.getinfo(mod["logoFile"])
        package.getinfo("LICENSE")
        credits = Path("src/main/resources/COI-SOUND-CREDITS.txt")
        if package.read(credits.name) != credits.read_bytes():
            raise SystemExit("Packaged recording credits differ from the release source")
        for plan in ("factory", "fuel_line", "reactor", "dispatch", "station", "twin"):
            resource = f"data/create_originium_industry/structure/example/originium_{plan}.nbt"
            if package.read(resource) != (Path("src/main/resources") / resource).read_bytes():
                raise SystemExit(f"Packaged schematic differs from the release source: {resource}")
        if package.testzip():
            raise SystemExit("Corrupt JAR")

    notes = notes_for(version)
    if not notes:
        raise SystemExit("Missing release notes")
    digest = hashlib.sha256(jar.read_bytes()).hexdigest()
    Path(f"{jar}.sha256").write_text(f"{digest}  {jar.name}\n", encoding="ascii")
    delimiter = uuid.uuid4().hex
    with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as output:
        print(f"version={version}", f"filepath={jar}", f"notes<<{delimiter}", notes, delimiter,
              sep="\n", file=output)
    print(f"{jar.name}  SHA-256 {digest}")


if __name__ == "__main__":
    main()
