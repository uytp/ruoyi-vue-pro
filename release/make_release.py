import sys
import os, shutil, zipfile, glob
ROOT = sys.argv[1] if len(sys.argv) > 1 else r"D:\MyProjects"
OUT = os.path.join(ROOT, "release", "TongYongCaiWu")
if os.path.exists(OUT):
    shutil.rmtree(OUT)
os.makedirs(OUT)

def cp(src, dst, ignore=None):
    print("copy", src)
    shutil.copytree(src, os.path.join(OUT, dst), ignore=ignore)

# runtimes
cp(os.path.join(ROOT, "tools", "jdk17"), "runtime\\jdk")
cp(os.path.join(ROOT, "tools", "redis"), "runtime\\redis", ignore=shutil.ignore_patterns("*.rdb", "*.log"))
my = os.path.join(ROOT, "tools", "mysql")
for sub in ("bin", "lib", "share"):
    cp(os.path.join(my, sub), "runtime\\mysql\\" + sub, ignore=shutil.ignore_patterns("*.pdb", "*debug*", "*.lib"))

# nginx
with zipfile.ZipFile(os.path.join(ROOT, "downloads", "nginx.zip")) as z:
    z.extractall(os.path.join(OUT, "runtime"))
ng = glob.glob(os.path.join(OUT, "runtime", "nginx-*"))[0]
os.rename(ng, os.path.join(OUT, "runtime", "nginx"))
shutil.rmtree(os.path.join(OUT, "runtime", "nginx", "html"))
cp(os.path.join(ROOT, "src", "tycw-ui", "dist-prod"), "runtime\\nginx\\html")
open(os.path.join(OUT, "runtime", "nginx", "conf", "nginx.conf"), "w", encoding="utf-8").write(r"""worker_processes 1;
events { worker_connections 1024; }
http {
    include mime.types;
    default_type application/octet-stream;
    sendfile on;
    client_max_body_size 50m;
    server {
        listen 8090;
        server_name localhost;
        location / {
            root html;
            index index.html;
            try_files $uri $uri/ /index.html;
        }
        location /admin-api/ {
            proxy_pass http://127.0.0.1:48080/admin-api/;
            proxy_set_header Host $host;
            proxy_set_header X-Real-IP $remote_addr;
            proxy_read_timeout 300s;
        }
    }
}
""")

# app + db
os.makedirs(os.path.join(OUT, "app"))
shutil.copy(os.path.join(ROOT, "src", "tycw-server", "tycw-server", "target", "tycw-server.jar"), os.path.join(OUT, "app", "server.jar"))
shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)), "port.yaml"), os.path.join(OUT, "app", "port.yaml"))
os.makedirs(os.path.join(OUT, "db"))
shutil.copy(os.path.join(ROOT, "downloads", "fms-db.sql"), os.path.join(OUT, "db", "init.sql"))
for d in ("data", "logs"):
    os.makedirs(os.path.join(OUT, d))

import sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from bat_templates import INSTALL, START, STOP
for name, body in (("1-install.bat", INSTALL), ("2-start.bat", START), ("3-stop.bat", STOP)):
    open(os.path.join(OUT, name), "w", encoding="ascii", newline="\r\n").write(body)

open(os.path.join(OUT, "使用说明.txt"), "w", encoding="utf-8").write("""通用财务 安装使用说明
================
运行环境：Windows 10/11 64 位，内存 4GB 以上。不需要另外安装 Java、数据库。

1. 把整个文件夹解压到一个没有中文和空格的路径，例如 D:\\TongYongCaiWu
2. 第一次使用：双击“1-install.bat”，等它显示“安装完成”
3. 以后每次使用：双击“2-start.bat”，浏览器会自动打开 http://localhost:8090
4. 不用时：双击“3-stop.bat”

默认账号：admin  密码：admin123  （登录后请尽快修改）
数据保存在 data 文件夹，备份时先停止再复制整个 data 文件夹。
占用端口：8090（网页）、48080（服务）、3306（数据库）、6379（缓存），请确保没有被其他程序占用。
故障日志在 logs 文件夹。
""")

shutil.copy(os.path.join(os.path.dirname(os.path.abspath(__file__)), "THIRD_PARTY_LICENSES.txt"), os.path.join(OUT, "THIRD_PARTY_LICENSES.txt"))
print("zipping...")
zp = os.path.join(ROOT, "release", "TongYongCaiWu.zip")
if os.path.exists(zp):
    os.remove(zp)
shutil.make_archive(zp[:-4], "zip", os.path.join(ROOT, "release"), "TongYongCaiWu")
print("ZIP MB", os.path.getsize(zp) // (1024 * 1024))
print("RELEASE DONE")
