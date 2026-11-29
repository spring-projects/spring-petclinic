"""Gera docs/plano-gc/plano-gc.pdf a partir de plano.html.

Uso:  python docs/plano-gc/pdf/build.py [saida.pdf]
Requer: Google Chrome (ou Edge) e `pip install pypdf`.
O caminho do navegador pode ser informado na variavel de ambiente CHROME.

O PDF e gerado em duas passadas: a primeira descobre em que pagina cada
titulo caiu e a segunda preenche os numeros de pagina do indice
(marcadores {{pg:<id>}} ligados aos <h1|h2|h3 id="<id>">).
"""
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile

from pypdf import PdfReader

HERE = pathlib.Path(__file__).resolve().parent
SRC = HERE / "plano.html"
OUT = pathlib.Path(sys.argv[1]).resolve() if len(sys.argv) > 1 else HERE.parent / "plano-gc.pdf"

CANDIDATES = [
    os.environ.get("CHROME"),
    r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
    shutil.which("google-chrome"),
    shutil.which("chromium"),
    shutil.which("chromium-browser"),
    "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome",
]
CHROME = next((c for c in CANDIDATES if c and pathlib.Path(c).exists()), None)
if not CHROME:
    sys.exit("Chrome/Edge nao encontrado; informe o caminho na variavel CHROME.")

html = SRC.read_text(encoding="utf-8")
heads = {m.group(1): re.sub(r"<[^>]+>", "", m.group(2)).strip()
         for m in re.finditer(r'<h[123] id="([^"]+)"[^>]*>(.*?)</h[123]>', html)}


def render(pages):
    h = re.sub(r"\{\{pg:([^}]+)\}\}", lambda m: str(pages.get(m.group(1), "00")), html)
    # Arquivo temporario na mesma pasta, para os caminhos relativos das imagens funcionarem.
    fd, tmp = tempfile.mkstemp(suffix=".html", dir=HERE)
    os.close(fd)
    tmp = pathlib.Path(tmp)
    try:
        tmp.write_text(h, encoding="utf-8")
        subprocess.run([CHROME, "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                        "--allow-file-access-from-files", f"--print-to-pdf={OUT}", tmp.as_uri()],
                       check=True, capture_output=True, timeout=180)
    finally:
        tmp.unlink(missing_ok=True)


def norm(s):
    return re.sub(r"\s+", " ", s).strip()


render({})
pages = {}
for _ in range(2):
    texts = [norm(p.extract_text()) for p in PdfReader(str(OUT)).pages]
    pages, start = {}, 2  # pula capa e historico/indice
    for hid, title in heads.items():
        for i in range(start, len(texts)):
            if norm(title) in texts[i]:
                pages[hid] = i + 1
                start = i
                break
        else:
            print("Titulo nao encontrado no PDF:", hid, title)
    render(pages)
print(f"{OUT} ({len(PdfReader(str(OUT)).pages)} paginas)")
