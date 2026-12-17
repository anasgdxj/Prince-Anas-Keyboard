#!/usr/bin/env python3
"""Rebuild the APK ZIP from an extraction bundle without decoding ZIP filenames."""
from __future__ import annotations
import argparse, struct, zipfile
from pathlib import Path

LOCAL=b"PK\\x03\\x04"; CENTRAL=b"PK\\x01\\x02"; EOCD=b"PK\\x05\\x06"; DESCRIPTOR=b"PK\\x07\\x08"

def strip_unicode_path(extra):
    out=bytearray(); pos=0
    while pos+4<=len(extra):
        field_id,size=struct.unpack_from("<HH",extra,pos); end=pos+4+size
        if end>len(extra): raise ValueError("Malformed ZIP extra field")
        if field_id!=0x7075: out.extend(extra[pos:end])
        pos=end
    if pos!=len(extra): raise ValueError("Trailing bytes in ZIP extra fields")
    return bytes(out)

def repack(source,destination,prefix):
    raw=source.read_bytes(); eocd_pos=raw.rfind(EOCD,max(0,len(raw)-65557))
    if eocd_pos<0: raise ValueError("EOCD not found")
    sig,disk,cd_disk,disk_count,total_count,cd_size,cd_offset,comment_len=struct.unpack_from("<4s4H2LH",raw,eocd_pos)
    if disk or cd_disk or disk_count!=total_count or total_count==0xFFFF or cd_offset==0xFFFFFFFF or cd_size==0xFFFFFFFF:
        raise ValueError("ZIP64 or multi-disk bundle unsupported")
    if eocd_pos+22+comment_len!=len(raw): raise ValueError("Unexpected trailing data")
    local_parts=[]; central_parts=[]; out_offset=0; count=0; total_size=0; pos=cd_offset
    for _ in range(total_count):
        if raw[pos:pos+4]!=CENTRAL: raise ValueError("Invalid central directory entry")
        fixed=bytearray(raw[pos:pos+46]); fn,ex,cm=struct.unpack_from("<HHH",fixed,28)
        ns=pos+46; old_name=raw[ns:ns+fn]; es=ns+fn; old_extra=raw[es:es+ex]; comment=raw[es+ex:es+ex+cm]; end=es+ex+cm
        if end>len(raw): raise ValueError("Truncated central entry")
        if not old_name.startswith(prefix): pos=end; continue
        new_name=old_name[len(prefix):]
        if not new_name or new_name.endswith(b"/"): pos=end; continue
        flags=struct.unpack_from("<H",fixed,8)[0]; method=struct.unpack_from("<H",fixed,10)[0]
        csize,usize=struct.unpack_from("<II",fixed,20); old_off=struct.unpack_from("<I",fixed,42)[0]
        if 0xFFFFFFFF in (csize,usize,old_off): raise ValueError("ZIP64 entry encountered")
        if method not in (0,8): raise ValueError(f"Unsupported compression method {method}")
        if raw[old_off:old_off+4]!=LOCAL: raise ValueError("Invalid local header")
        lf=bytearray(raw[old_off:old_off+30]); lfn,lex=struct.unpack_from("<HH",lf,26)
        lns=old_off+30; lname=raw[lns:lns+lfn]; les=lns+lfn; lextra=raw[les:les+lex]
        if lname!=old_name: raise ValueError("Central/local filename mismatch")
        new_lextra=strip_unicode_path(lextra); new_cextra=strip_unicode_path(old_extra)
        struct.pack_into("<H",lf,26,len(new_name)); struct.pack_into("<H",lf,28,len(new_lextra))
        rec=bytes(lf)+new_name+new_lextra
        ds=les+lex; de=ds+csize
        if de>len(raw): raise ValueError("Payload out of bounds")
        rec+=raw[ds:de]
        if flags&8: rec+=raw[de:de+(16 if raw[de:de+4]==DESCRIPTOR else 12)]
        new_off=out_offset; local_parts.append(rec); out_offset+=len(rec)
        struct.pack_into("<I",fixed,42,new_off); struct.pack_into("<H",fixed,28,len(new_name)); struct.pack_into("<H",fixed,30,len(new_cextra))
        central_parts.append(bytes(fixed)+new_name+new_cextra+comment)
        count+=1; total_size+=usize; pos=end
    if pos!=cd_offset+cd_size: raise ValueError("Central directory size mismatch")
    if not count: raise ValueError(f"No entries under prefix {prefix!r}")
    cd_off=out_offset; cd_blob=b"".join(central_parts)
    out=b"".join(local_parts)+cd_blob+struct.pack("<4s4H2LH",EOCD,0,0,count,count,len(cd_blob),cd_off,0)
    destination.parent.mkdir(parents=True,exist_ok=True); destination.write_bytes(out)
    with zipfile.ZipFile(destination) as z:
        bad=z.testzip()
        if bad is not None: raise ValueError(f"CRC failure: {bad!r}")
        if len(z.infolist())!=count: raise ValueError("Entry count mismatch")
    return count,total_size

def main():
    p=argparse.ArgumentParser(); p.add_argument("source",type=Path); p.add_argument("destination",type=Path)
    p.add_argument("--prefix",default="keyboard_prince_fahoodi_analysis/apk_extracted/")
    a=p.parse_args(); count,size=repack(a.source,a.destination,a.prefix.encode("ascii"))
    print(f"RAW_NAME_REPACK_ENTRIES={count}")
    print(f"RAW_NAME_REPACK_UNCOMPRESSED_BYTES={size}")
    print(f"RAW_NAME_REPACK_OUTPUT_BYTES={a.destination.stat().st_size}")
if __name__=="__main__": main()
