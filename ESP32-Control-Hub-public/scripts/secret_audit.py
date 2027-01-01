import re
import subprocess
import sys
from pathlib import Path

patterns = [
    re.compile(r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----"),
    re.compile(r"\b(?:ghp|gho|ghu|ghs|ghr)_[A-Za-z0-9]{30,}\b"),
    re.compile(r"\bgithub_pat_[A-Za-z0-9_]{40,}\b"),
    re.compile(r"\bAKIA[0-9A-Z]{16}\b"),
    re.compile(r"(?i)\b(?:password|device[_-]?token|api[_-]?key|secret)\b\s*[:=]\s*['\"]([^'\"]{12,})['\"]"),
]
forbidden = re.compile(r"(?i)(^|/)(?:secrets?\.h|\.env(?:\..*)?|[^/]+\.(?:pem|p12|pfx|jks|keystore))$")
failed = False
files = subprocess.check_output(["git", "ls-files", "-z"]).decode().split("\0")
for name in filter(None, files):
    if forbidden.search(name.replace("\\", "/")):
        print(f"forbidden credential file tracked: {name}"); failed = True; continue
    path = Path(name)
    try: data = path.read_text(encoding="utf-8")
    except (UnicodeError, OSError): continue
    for regex in patterns:
        if regex.search(data):
            print(f"possible credential pattern in tracked file: {name}"); failed = True; break
history = subprocess.check_output(["git", "log", "-p", "--all", "--format=%H"], stderr=subprocess.DEVNULL).decode("utf-8", "ignore")
if any(regex.search(history) for regex in patterns):
    print("possible credential pattern in Git history; inspect matching commit locally")
    failed = True
if failed:
    sys.exit(1)
print("tracked-file and Git-history secret scan passed")
