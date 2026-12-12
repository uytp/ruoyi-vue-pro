# -*- coding: utf-8 -*-
"""把 release\\TongYongCaiWu 打成 MSI。用法: python build_msi.py [ROOT] [VERSION]"""
import os, sys, subprocess, shutil
ROOT = sys.argv[1] if len(sys.argv) > 1 else r"D:\MyProjects"
VER = sys.argv[2] if len(sys.argv) > 2 else "1.0.0"
WIX = os.path.join(ROOT, "tools", "wix")
SRC = os.path.join(ROOT, "release", "TongYongCaiWu")
HERE = os.path.dirname(os.path.abspath(__file__))
OBJ = os.path.join(ROOT, "release", "msi-obj")
OUT = os.path.join(ROOT, "release", f"TongYongCaiWu-{VER}.msi")
shutil.rmtree(OBJ, ignore_errors=True); os.makedirs(OBJ)
# 只打包安装需要的东西，运行时生成的数据/日志不打包
STAGE = os.path.join(OBJ, "stage")
def ign(d, names):
    rel = os.path.relpath(d, SRC)
    if rel == ".": return [n for n in names if n in ("1-install.bat",)] and []
    return []
shutil.copytree(SRC, STAGE, ignore=shutil.ignore_patterns(".installed", "*.log", "my.ini"))
for sub in ("data", "logs"):
    p = os.path.join(STAGE, sub); shutil.rmtree(p, ignore_errors=True); os.makedirs(p)
    open(os.path.join(p, "keep.txt"), "w").write("")
# MSI 不保留空目录：给每个空目录放占位文件
for r, ds, fs in os.walk(STAGE):
    if not ds and not fs:
        open(os.path.join(r, "keep.txt"), "w").write("")
for sub in ("logs", "temp"):
    d = os.path.join(STAGE, "runtime", "nginx", sub); os.makedirs(d, exist_ok=True)
    open(os.path.join(d, "keep.txt"), "w").write("")
icon = os.path.join(ROOT, "src", "tycw-ui", "public", "favicon.ico")
def run(args):
    print(">", os.path.basename(args[0])); r = subprocess.run(args, capture_output=True, text=True, encoding="gbk", errors="ignore")
    print(r.stdout[-1500:], r.stderr[-800:])
    if r.returncode: sys.exit("FAILED " + str(r.returncode))
run([os.path.join(WIX, "heat.exe"), "dir", STAGE, "-nologo", "-gg", "-sfrag", "-srd", "-sreg", "-scom", "-cg", "AppFiles", "-dr", "INSTALLFOLDER", "-var", "var.SrcDir", "-out", os.path.join(OBJ, "Files.wxs")])
run([os.path.join(WIX, "candle.exe"), "-nologo", "-arch", "x64", f"-dSrcDir={STAGE}", f"-dVersion={VER}", f"-dIconFile={icon}", "-out", OBJ + "\\", os.path.join(HERE, "Product.wxs"), os.path.join(OBJ, "Files.wxs")])
run([os.path.join(WIX, "light.exe"), "-nologo", "-sval", "-spdb", "-cultures:zh-CN", "-b", STAGE, "-out", OUT, os.path.join(OBJ, "Product.wixobj"), os.path.join(OBJ, "Files.wixobj")])
print("MSI MB", os.path.getsize(OUT) // 1048576); print("MSI DONE", OUT)
