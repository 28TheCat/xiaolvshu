"""Windows local stack launcher. Run via the root PowerShell script."""
from concurrent.futures import ThreadPoolExecutor
from http.client import HTTPConnection, HTTPException
import os
from pathlib import Path
import shutil
import socket
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from zipfile import ZipFile

from dev import ROOT, read_credentials, run_compose

BACKEND = ROOT / "backend"
FRONTEND = ROOT / "frontend"
LOGS = ROOT / "logs" / "dev"
JAVA = dict(zip(("auth", "gateway", "comment", "oss", "user", "kv", "search",
                 "note", "user-relation", "distributed-id-generator", "data-align",
                 "count", "notification"), range(8080, 8093)))
APPS = {**JAVA, "frontend": 5173}
INFRA = {"mysql": 13306, "redis": 6379, "nacos": 8848, "nacos-grpc": 9848,
         "cassandra": 9042, "zookeeper": 2181, "minio": 19000, "elasticsearch": 9200,
         "rocketmq-namesrv": 9876, "rocketmq-broker": 10911, "canal": 11111,
         "xxl-job": 18083}
HOST = "127.0.0.1"


def listening(port):
    try:
        with socket.create_connection((HOST, port), timeout=1):
            return True
    except OSError:
        return False


def probe(item):
    name, port = item
    if name in INFRA:
        return listening(port)
    conn = HTTPConnection(HOST, port, timeout=3)
    try:
        conn.request("GET", "/" if name in ("frontend", "auth") else "/_dev/ready")
        response = conn.getresponse()
        if response.status != 200:
            return False
        body = response.read(65536)
        if name == "auth":
            return body == "认证服务运行中".encode()
        if name == "frontend":
            return b"/@vite/client" in body and b"/src/main.js" in body and "小红书".encode() in body
        return body == ("object-storage" if name == "oss" else name).encode()
    except (OSError, HTTPException):
        return False
    finally:
        conn.close()


def check(targets, timeout=0, children=None):
    deadline = time.monotonic() + timeout
    previous = None
    with ThreadPoolExecutor(max_workers=len(targets)) as pool:
        while True:
            results = list(pool.map(probe, targets.items()))
            for name, proc in (children or {}).items():
                if proc.poll() is not None:
                    raise RuntimeError(f"{name} 提前退出 ({proc.returncode})，请查看 {LOGS / name}.log")
            failed = [f"{k}:{p}" for (k, p), ok in zip(targets.items(), results) if not ok]
            if not failed:
                print("检查通过", " ".join(f"{k}:{p}" for k, p in targets.items()))
                return
            if time.monotonic() >= deadline:
                raise RuntimeError("检查失败 " + " ".join(failed) + f"，应用日志目录 {LOGS}")
            if failed != previous:
                print("等待就绪", " ".join(failed))
                previous = failed
            time.sleep(2)


def packages():
    jars = {}
    for name in JAVA:
        module = BACKEND / name
        if name != "gateway":
            module /= name + "-biz"
        suffix = "-exec" if name in ("user", "distributed-id-generator") else ""
        paths = list((module / "target").glob(f"{module.name}-[0-9]*{suffix}.jar"))
        if len(paths) != 1:
            raise RuntimeError(f"{module} 未找到唯一运行包 {paths}")
        jars[name] = paths[0]
    version = ET.parse(BACKEND / "gateway/pom.xml").findtext("{*}properties/{*}grpc.version")
    with ZipFile(jars["gateway"]) as jar:
        libs = [Path(p).name for p in jar.namelist() if p.startswith("BOOT-INF/lib/grpc-")]
    if f"grpc-netty-{version}.jar" not in libs or any(not p.endswith(f"-{version}.jar") for p in libs):
        raise RuntimeError(f"网关 gRPC 版本不一致，预期 {version}，实际 {libs}")
    print(f"网关 gRPC {version} 已核对，共 {len(libs)} 个组件")
    return jars


def launch(children, name, command, cwd):
    with (LOGS / f"{name}.log").open("wb") as log:
        children[name] = subprocess.Popen(command, cwd=cwd, stdin=subprocess.DEVNULL,
                                          stdout=log, stderr=subprocess.STDOUT,
                                          creationflags=subprocess.CREATE_NO_WINDOW)
    print(f"{name} PID {children[name].pid}")


def start():
    values = read_credentials()
    java = Path(os.environ["JAVA_HOME"]) / "bin/java.exe"
    if not java.is_file() or not shutil.which("mvn.cmd") or not shutil.which("node.exe"):
        raise RuntimeError("请检查 JAVA_HOME、Maven 和 Node.js")
    busy = [f"{k}:{p}" for k, p in JAVA.items() if listening(p)]
    if busy:
        raise RuntimeError("端口已占用 " + " ".join(busy) + "。请先检查 -Check，重建前使用 -Stop 停止脚本启动的应用。")
    vite = FRONTEND / "node_modules/vite/bin/vite.js"
    reuse = listening(APPS["frontend"])
    if reuse and not probe(("frontend", APPS["frontend"])):
        raise RuntimeError("5173 端口已被其他应用占用")
    LOGS.mkdir(parents=True, exist_ok=True)
    if run_compose(values, ["up", "-d", "--wait", "--wait-timeout", "180"]):
        raise RuntimeError("Docker Compose 启动失败，请检查 Docker Desktop 和容器状态")
    if not reuse and not vite.exists():
        subprocess.run(["npm.cmd", "ci"], cwd=FRONTEND, check=True)
    print("重新编译全部后端模块，日志", LOGS / "build.log")
    with (LOGS / "build.log").open("wb") as log:
        result = subprocess.run(["mvn.cmd", "-B", "-ntp", "-f", "backend/pom.xml",
                                 "clean", "package", "-Dmaven.test.skip=true"],
                                cwd=ROOT, stdout=log, stderr=subprocess.STDOUT)
    if result.returncode:
        raise RuntimeError(f"打包失败，请查看 {LOGS / 'build.log'}")
    run_apps(java, vite, reuse)


def run_apps(java, vite, reuse):
    jars = packages()
    check(INFRA, 180)
    children = {}
    try:
        for name, jar in jars.items():
            profile = "local" if name == "auth" else "dev"
            args = [java, "-XX:TieredStopAtLevel=1", "-jar", jar, f"--spring.profiles.active={profile}",
                    f"--server.port={JAVA[name]}", "--xhs.dev.readiness=true"]
            if name == "data-align":
                args += ["--table.shards=64", "--xxl.job.adminAddresses=http://127.0.0.1:18083"]
            launch(children, name, args, ROOT)
        if reuse:
            print("复用现有前端 5173")
        else:
            launch(children, "frontend", ["node.exe", vite, "--host", HOST, "--port", "5173",
                                          "--strictPort"], FRONTEND)
        check({**INFRA, **APPS}, 300, children)
    except BaseException:
        for proc in children.values():
            if proc.poll() is None:
                proc.terminate()
        for proc in children.values():
            proc.wait()
        raise
    print("开发环境已就绪 http://127.0.0.1:5173/")


if __name__ == "__main__":
    try:
        if sys.argv[1:] == ["check"]:
            check({**INFRA, **APPS})
        elif sys.argv[1:] == ["start"]:
            start()
        else:
            sys.exit("Usage: stack.py start|check")
    except (OSError, RuntimeError, ValueError, KeyError, subprocess.CalledProcessError) as error:
        sys.exit(f"开发环境错误 {error}")
