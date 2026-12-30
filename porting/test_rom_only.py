"""Optional private parity check. Pass a lawfully owned USA ROM and an existing
compatible locally generated reference asset file. No game data is in this test.
Usage: python porting/test_rom_only.py path/to/rom path/to/local/reference.dat
Requires Python 3.10 and PyYAML 6.0.3.
"""
import hashlib
from pathlib import Path
import sys
from tempfile import TemporaryDirectory
import time

sys.dont_write_bytecode = True
sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "app/src/main/python"))
from ooc_rom_extract import extract

def main():
    if len(sys.argv) != 3:
        raise SystemExit(__doc__)
    source, expected = (Path(p).read_bytes() for p in sys.argv[1:])
    with TemporaryDirectory() as tmp:
        for invalid in (b"invalid", bytes(1048576)):
            try:
                extract(invalid, tmp)
                raise AssertionError("Invalid ROM accepted")
            except ValueError:
                pass
        for label, payload in (("unheadered", source), ("copier header", bytes(512) + source)):
            start = time.monotonic()
            actual = extract(payload, tmp)
            assert actual == expected, "Local reference mismatch"
            assert not list(Path(tmp).iterdir()), "Temporary files retained"
            print(label, "same SHA-256:", hashlib.sha256(actual).hexdigest(),
                  "elapsed seconds:", round(time.monotonic()-start,2))

if __name__ == "__main__":
    main()