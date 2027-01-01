"""Verify the native/Java menu indices and raw PAR values without a game ROM."""
import pathlib,re
root=pathlib.Path(__file__).resolve().parents[1]
c=(root/"app/jni/src/src/quick_cheats.h").read_text()
j=(root/"app/src/main/java/com/dishii/zelda3/QuickControls.java").read_text()
native=re.findall(r'\[(QC_\w+)\] = \{0x([0-9a-f]+),0x([0-9a-f]+),QC_MODE_\w+,(\d+)\}, // ([^\n]+)',c)
java=re.findall(r'new CheatSpec\("[^"]+", "([^"]+)", (\d+), \d+\), // (QC_\w+)',j)
assert len(native)==len(java)==43
codes=set()
for (name,addr,value,group,code),(jcode,jgroup,jname) in zip(native,java):
    assert (name,group,code)==(jname,jgroup,jcode),(name,jname)
    if code=="Adaptive":continue
    for part in code.split(" + "):
        assert re.fullmatch(r"7E[0-9A-F]{6}",part),part
        assert part not in codes,part
        codes.add(part)
    assert int(code[:6],16)-0x7e0000==int(addr,16),name
    assert int(code[6:8],16)==int(value,16),name
# Forty source selections; the two-byte rupee selection has two PAR lines.
assert len(codes)==41
print("43 menu choices: 40 source effects, 3 adaptive variants, matching JNI indices and PAR values.")

menu=(root/"app/src/main/java/com/dishii/zelda3/CheatMenu.java").read_text()
order=[int(x) for x in re.search(r'int\[\] ORDER = \{([^}]+)\}',menu).group(1).split(',')]
assert sorted(order)==list(range(43))
sections=[int(s) for s in re.findall(r'new CheatSpec\("[^"]+", "[^"]+", \d+, (\d+)\)',j)]
assert len(sections)==43
assert [sections.count(i) for i in range(5)]==[10,5,17,4,7]
print("All 43 cheats have exactly one display position and category.")
