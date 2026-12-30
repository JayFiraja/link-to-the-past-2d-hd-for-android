#!/usr/bin/env python3
"""Local-only comparison of already rendered PPMs and serialized game states.
No game data or image generation, no network. Numerical metrics are diagnostics;
any non-identical visual output still requires inspection on the target device.
"""
import argparse
import hashlib
import json
import math
import re
import struct
import unittest
from pathlib import Path


def ppm_bytes(data):
    pos = 0
    tokens = []
    while len(tokens) < 4:
        while pos < len(data) and data[pos] in b" \t\r\n":
            pos += 1
        if pos >= len(data):
            raise ValueError("Incomplete PPM header")
        if data[pos] == 35:
            pos = data.find(b"\n", pos)
            if pos < 0:
                raise ValueError("Unterminated PPM comment")
            continue
        end = pos
        while end < len(data) and data[end] not in b" \t\r\n#":
            end += 1
        tokens.append(data[pos:end])
        pos = end
    if tokens[0] != b"P6" or tokens[3] != b"255":
        raise ValueError("Expected 8-bit binary P6 PPM")
    w, h = map(int, tokens[1:3])
    if w <= 0 or h <= 0 or w*h > 50_000_000:
        raise ValueError("Invalid dimensions")
    if pos >= len(data) or data[pos] not in b" \t\r\n":
        raise ValueError("PPM raster delimiter missing")
    pos += 2 if data[pos:pos+2] == b"\r\n" else 1
    pixels = data[pos:]
    if len(pixels) != 3*w*h:
        raise ValueError("PPM raster length mismatch")
    return w, h, pixels


def compare_ppm(a, b, tile=64):
    aw, ah, ap = ppm_bytes(a)
    bw, bh, bp = ppm_bytes(b)
    if (aw, ah) != (bw, bh):
        raise ValueError("Frame dimensions differ; no resizing allowed")
    width, height = aw, ah
    num = width * height
    ntiles = (width + tile - 1)//tile
    squares = absolute = 0
    max_error = 0
    above = [0, 0, 0, 0, 0]
    limits = [0, 2, 8, 16, 32]
    sums = {}
    for k in range(num):
        i = 3*k
        dr, dg, db = (abs(ap[i+c] - bp[i+c]) for c in range(3))
        err = max(dr, dg, db)
        max_error = max(max_error, err)
        total = dr + dg + db
        absolute += total
        squares += dr*dr + dg*dg + db*db
        for j, threshold in enumerate(limits):
            above[j] += err > threshold
        tx, ty = (k % width)//tile, (k//width)//tile
        key = ty*ntiles + tx
        old, n = sums.get(key, (0, 0)); sums[key] = (old + total, n+3)
    mse = squares / (num*3)
    worst = sorted(sums.items(), key=lambda kv: kv[1][0]/kv[1][1], reverse=True)[:5]
    return dict(width=width, height=height, exact_pixels=above[0] == 0,
                reference_sha256=hashlib.sha256(ap).hexdigest(), target_sha256=hashlib.sha256(bp).hexdigest(),
                mean_absolute_error=absolute/(num*3), rmse=math.sqrt(mse),
                psnr_db=10*math.log10(255**2/mse) if mse else None,
                max_channel_error=max_error,
                percent_pixels_above={str(t): 100*n/num for t,n in zip(limits, above)},
                worst_tiles=[dict(x=(k%ntiles)*tile,y=(k//ntiles)*tile,mean_absolute_error=s/n) for k,(s,n) in worst])


def state_parts(data):
    if len(data) < 32:
        raise ValueError("State header too short")
    v, frames, log_len, inputs, since, flags, snap_len, replay_frame = struct.unpack_from("<8I", data)
    # StateRecorder_Save: header, input log, optional base snapshot, final snapshot.
    if v != 1 or not snap_len:
        raise ValueError("Unexpected state format")
    offset = 32+log_len
    base_len = snap_len if flags&1 else 0
    if offset+base_len+snap_len != len(data):
        raise ValueError("State length mismatch")
    return {"header":data[:32],"input_log":data[32:offset],"base_snapshot":data[offset:offset+base_len],"final_snapshot":data[offset+base_len:]}


# Verified by state_layout_check.c with Windows x64, Android x86_64 and ARM64.
# Offsets are for the pinned v1 snapshot serializer (275465 bytes), not arbitrary
# saves. We do NOT modify or discard data; report raw and padding-only diffs.
SNAPSHOT_BYTES = 275465
DSP_START = 27 + 65536 + 40
DMA_START = DSP_START + 3024 + 15
PADDING = ({DMA_START+i for i in (178,179,185,186,187,188,189,190,191)} |
           {DSP_START+128+86*c+i for c in range(8) for i in (5,45,49,55,67,73,85)} |
           {DSP_START+i for i in (823,851,3022,3023)})


def compare_state(a,b):
    aa, bb = state_parts(a),state_parts(b)
    parts={}
    for name, data in aa.items():
        other=bb[name]
        diff=[i for i,(x,y) in enumerate(zip(data,other)) if x!=y]
        size_diff=abs(len(data)-len(other))
        known_padding=PADDING if name.endswith("snapshot") and len(data)==len(other)==SNAPSHOT_BYTES else set()
        nonpadding=sum(i not in known_padding for i in diff)+size_diff
        parts[name]=dict(exact=data==other,reference_bytes=len(data),target_bytes=len(other),
                         differing_bytes=len(diff)+size_diff,nonpadding_differing_bytes=nonpadding,
                         reference_sha256=hashlib.sha256(data).hexdigest(),target_sha256=hashlib.sha256(other).hexdigest())
    return dict(exact=a==b,all_serialized_fields_match=all(not x["nonpadding_differing_bytes"] for x in parts.values()),parts=parts)


def parse_runtime(text):
    m=re.search(r'drawn=(\d+)/(\d+) module=(\d+) area=([a-f\d]+) link=(-?\d+),(-?\d+) avg ([\d.]+) ms worst ([\d.]+) ms gl error[ =]+([a-f\d]+)',text,re.I)
    p=re.search(r'phases=(\d+)',text,re.I)
    if not (m and p):
        return None
    return dict(drawn=int(m[1]),frames=int(m[2]),module=int(m[3]),area=int(m[4],16),x=int(m[5]),y=int(m[6]),avg_ms=float(m[7]),worst_ms=float(m[8]),gl_error=int(m[9],16),phases=int(p[1]))


def runtime_equal(expected,actual):
    keys=('drawn','frames','module','area','x','y','phases')
    return bool(expected and actual and expected['gl_error']==actual['gl_error']==0 and all(expected[k]==actual[k] for k in keys))


class Tests(unittest.TestCase):
    def test_raster_delimiter(self):
        self.assertEqual(ppm_bytes(b"P6\n# comment\n1 1\n255\n\n \r"),(1,1,b"\n \r"))
    def test_exact_and_error(self):
        a=b"P6\n1 1\n255\n\x00\x01\x02"; b=b"P6\n1 1\n255\n\x00\x04\x02"
        self.assertTrue(compare_ppm(a,a)["exact_pixels"])
        r=compare_ppm(a,b)
        self.assertEqual(r["mean_absolute_error"],1)
        self.assertEqual(r["percent_pixels_above"]["2"],100)
        self.assertEqual(r["max_channel_error"],3)
    def test_bad_ppm(self):
        with self.assertRaises(ValueError): ppm_bytes(b"P6\n1 1\n255\n\x01")
        with self.assertRaises(ValueError): compare_ppm(b"P6\n1 1\n255\nabc",b"P6\n2 1\n255\nabcdef")
    def test_save(self):
        a=struct.pack("<8I",1,10,1,0,0,1,2,0)+b"abcde"
        b=a[:-1]+b"x"
        self.assertTrue(compare_state(a,a)["exact"])
        self.assertFalse(compare_state(a,b)["exact"])
        self.assertEqual(compare_state(a,b)["parts"]["final_snapshot"]["differing_bytes"],1)
        self.assertTrue(compare_state(a,b)["parts"]["base_snapshot"]["exact"])
    def test_runtime_parse(self):
        a=parse_runtime("drawn=120/180 module=9 area=2c link=1,2 avg 4.1 ms worst 5.4 ms gl error 0\nparity phases=5 first_error=0")
        b=parse_runtime("drawn=120/180 module=9 area=2c link=1,2 avg 8.1 ms worst 13.4 ms GL error=0 phases=5")
        self.assertTrue(runtime_equal(a,b))
        b['phases']=1; self.assertFalse(runtime_equal(a,b))
    def test_verified_padding_only(self):
        data=bytearray(SNAPSHOT_BYTES); header=struct.pack("<8I",1,10,0,0,0,0,SNAPSHOT_BYTES,0)
        a=header+data
        data[DMA_START+178]=1;data[DSP_START+128+5]=1
        b=header+data; r=compare_state(a,b)
        self.assertFalse(r["exact"]); self.assertTrue(r["all_serialized_fields_match"])
        data[DMA_START+176]=1
        self.assertFalse(compare_state(a,header+data)["all_serialized_fields_match"])



def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--self-test",action="store_true")
    parser.add_argument("--reference",type=Path)
    parser.add_argument("--target",type=Path)
    parser.add_argument("--manifest",type=Path,default=Path(__file__).resolve().parents[1]/"app/src/debug/assets/parity_cases.json")
    parser.add_argument("--output",type=Path)
    args=parser.parse_args()
    if args.self_test:
        test=unittest.TextTestRunner(verbosity=2).run(unittest.defaultTestLoader.loadTestsFromTestCase(Tests))
        raise SystemExit(not test.wasSuccessful())
    if not(args.reference and args.target and args.output):
        parser.error("Provide --reference, --target, --output")
    report={"core":[],"ppu":[],"visual":[]}
    for ref in range(13):
        name=f"save{10+ref}.sav"; a=args.reference/"saves"/name; b=args.target/"saves"/name
        row={"ref":ref,"status":"missing"}
        if a.is_file() and b.is_file():
            row.update(compare_state(a.read_bytes(),b.read_bytes()));row["status"]="exact" if row["exact"] else "verified_padding_only" if row["all_serialized_fields_match"] else "inspect_state_difference"
        report["core"].append(row)
        name=f"ppu-ref-{ref:02d}.ppm";a=args.reference/name;b=args.target/name
        row={"ref":ref,"status":"missing"}
        if a.is_file() and b.is_file():
            row.update(compare_ppm(a.read_bytes(),b.read_bytes()));row["status"]="exact" if row["exact_pixels"] else "visual_review_required"
        report["ppu"].append(row)
    reference_log=args.reference/"parity-windows.json"
    baseline={r["case"]:r for r in json.loads(reference_log.read_text(encoding="utf-8-sig"))} if reference_log.is_file() else {}
    for case in json.loads(args.manifest.read_text(encoding="utf-8-sig")):
        name=f"parity-{case['id']}.ppm";a=args.reference/name;b=args.target/name
        row={"case":case["id"],"status":"missing"}
        if a.is_file() and b.is_file():
            row.update(compare_ppm(a.read_bytes(),b.read_bytes()))
            ref=baseline.get(case["id"],{}); target_log=args.target/f"graphics-{case['id']}.log"
            expected=parse_runtime(ref.get("state","")+"\n"+ref.get("phases","")) if ref.get("exit")==0 else None
            actual=parse_runtime(target_log.read_text(encoding="utf-8-sig")) if target_log.is_file() else None
            row.update(reference_runtime=expected,target_runtime=actual,runtime_matches=runtime_equal(expected,actual))
            if not row['runtime_matches']:row['status']='inspect_runtime_difference'
            else:row['status']='exact' if row['exact_pixels'] else 'visual_review_required'
        report["visual"].append(row)
    args.output.write_text(json.dumps(report,indent=2)+"\n",encoding="utf-8")
    for kind in report:
        print(kind, {k:sum(r["status"]==k for r in report[kind]) for k in set(r["status"] for r in report[kind])})

if __name__=="__main__": main()
