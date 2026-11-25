"""Prepares the user documentation for the release zip: one folder per language (EN, PT).

Usage (run by scripts\\build-release.ps1):
    uv run --with markdown --with pymupdf scripts/docs_to_pdf.py <project folder> <output folder> <version>

Each Markdown document is rendered to HTML (tables, code blocks, heading anchors) and printed to PDF with
Microsoft Edge (or Chrome) in headless mode. The explainer page is copied as HTML. EN files lose their
"-en" suffix; PT files get Portuguese names (PT_NAMES, e.g. README-pt.md -> PT\\LEIA-ME.pdf).

Each language's documents don't mention the other language's version: the "Português: ..." / "English: ..."
link at the top and the sentences in LANGUAGE_NOTES are removed. Links between the shipped documents point to
the files in the same folder (PDFs open at their first page); links to files that aren't in the zip, and to
GitHub, are removed (the text stays). The script stops if a link to the other language is left.
"""
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

import markdown
import pymupdf
from markdown.extensions.toc import TocExtension, slugify_unicode


# Shipped documents per language folder, relative to the project folder.
DOCS = {
    "EN": [
        "README.md", "RUNBOOK.md", "docs/QUICKSTART.md", "docs/SAMPLE-REPORT.md", "docs/ERRORS.md", "docs/GLOSSARY.md",
        "docs/explainer/sage-saft-entities-creator-explainer-en.html",
    ],
    "PT": [
        "README-pt.md", "RUNBOOK-pt.md", "docs/QUICKSTART-pt.md", "docs/SAMPLE-REPORT-pt.md", "docs/ERRORS-pt.md",
        "docs/GLOSSARY-pt.md",
        "docs/explainer/sage-saft-entities-creator-explainer-pt.html",
    ],
}

# The other-language link at the top of each document: "> Português: [X-pt.md](X-pt.md) · ..."
HEADER_LINK = re.compile(r"^(> )(?:Português|English): \[[^\]]*\]\([^)]*\)(?: · )?", re.MULTILINE)
# Sentences that only point to the other language's version.
LANGUAGE_NOTES = [
    "Each document has a Portuguese version (`-pt.md`). ",
    "Cada documento tem uma versão em inglês (sem `-pt`). ",
    " One HTML file per language (`-en`, `-pt`)",
    " Um ficheiro HTML por língua (`-en`, `-pt`)",
]

CSS = """
@page { size: A4; margin: 18mm 16mm; }
body { font-family: "Segoe UI", Arial, sans-serif; font-size: 10.5pt; line-height: 1.45; color: #1f2328; }
h1, h2, h3, h4 { line-height: 1.25; margin: 1.2em 0 .5em; break-after: avoid; }
h1 { font-size: 20pt; border-bottom: 1px solid #d0d7de; padding-bottom: .2em; }
h2 { font-size: 15pt; border-bottom: 1px solid #d0d7de; padding-bottom: .2em; }
h3 { font-size: 12.5pt; }
a { color: #0969da; text-decoration: none; }
code { font-family: Consolas, "Courier New", monospace; font-size: 9pt; background: #f2f4f6; padding: .1em .3em; border-radius: 3px; }
pre { background: #f6f8fa; border: 1px solid #d0d7de; border-radius: 4px; padding: 8px 10px; white-space: pre-wrap; word-break: break-word; }
pre code { background: none; padding: 0; }
table { border-collapse: collapse; margin: .8em 0; width: 100%; font-size: 9pt; }
th, td { border: 1px solid #d0d7de; padding: 4px 6px; vertical-align: top; text-align: left; }
th { background: #f6f8fa; }
tr { break-inside: avoid; }
blockquote { margin: .8em 0; padding: 0 .9em; color: #59636e; border-left: 3px solid #d0d7de; }
img { max-width: 100%; }
.doc-footer { margin-top: 2em; font-size: 8pt; color: #59636e; }

pre.mermaid { background: none; border: none; text-align: center; break-inside: avoid; }
pre.mermaid svg { max-width: 100%; max-height: 200mm; height: auto; }  /* leaves room for the heading above */
"""

# Mermaid flowcharts (```mermaid blocks) are drawn in the page before it is printed. Needs internet access.
MERMAID_URL = "https://cdn.jsdelivr.net/npm/mermaid@11.4.1/dist/mermaid.min.js"
MERMAID_BLOCK = re.compile(r'<pre><code class="language-mermaid">(.*?)</code></pre>', re.DOTALL)
MERMAID_SCRIPT = f"""<script src="{MERMAID_URL}"></script>
<script>
mermaid.initialize({{ startOnLoad: false, theme: "neutral", flowchart: {{ htmlLabels: true }} }});
mermaid.run({{ querySelector: "pre.mermaid" }}).then(() => document.body.setAttribute("data-mermaid", "done"));
</script>"""

ANCHOR_RE = re.compile(r'<a href="([^"]*)"([^>]*)>(.*?)</a>', re.DOTALL)


# Portuguese file names in the PT folder (from each document's title; no accents, so any unzip tool keeps them).
PT_NAMES = {
    "README-pt": "LEIA-ME",
    "RUNBOOK-pt": "MANUAL-DE-OPERACAO",
    "QUICKSTART-pt": "GUIA-RAPIDO",
    "SAMPLE-REPORT-pt": "COMO-LER-O-RELATORIO",
    "ERRORS-pt": "MENSAGENS-E-ERROS",
    "GLOSSARY-pt": "GLOSSARIO",
    "sage-saft-entities-creator-explainer-pt": "COMO-FUNCIONA",
}


def shipped_name(doc: str) -> str:
    """README.md -> README.pdf; README-pt.md -> LEIA-ME.pdf; ...-explainer-en.html -> ...-explainer.html"""
    p = Path(doc)
    if p.stem.endswith("-pt") and p.stem not in PT_NAMES:
        sys.exit(f"No Portuguese file name for {doc}: add it to PT_NAMES.")
    stem = PT_NAMES.get(p.stem) or re.sub(r"-en$", "", p.stem)
    return stem + (".pdf" if p.suffix == ".md" else p.suffix)


def find_browser() -> str:
    candidates = [
        r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Microsoft\Edge\Application\msedge.exe",
        r"C:\Program Files\Google\Chrome\Application\chrome.exe",
    ]
    for c in candidates:
        if Path(c).exists():
            return c
    for name in ("msedge", "chrome"):
        found = shutil.which(name)
        if found:
            return found
    sys.exit("Microsoft Edge or Google Chrome is needed to print the PDFs.")


def rewrite_links(page_html: str, source: Path, project: Path, lang: str) -> str:
    """Points links at the shipped files in the same folder.

    A link to a file that isn't in the zip (or to GitHub) is removed and its text kept. Same-page anchors and
    other web links are kept.
    """
    own = set(DOCS[lang])
    other = {d for l, docs in DOCS.items() if l != lang for d in docs}

    def repl(m):
        href, attrs, text = m.group(1), m.group(2), m.group(3)
        if href.startswith("#"):
            return m.group(0)
        if re.match(r"^[a-z]+:", href):
            return text if "github.com" in href else m.group(0)
        target = href.split("#", 1)[0]
        resolved = (source.parent / target).resolve()
        try:
            rel = resolved.relative_to(project).as_posix()
        except ValueError:
            return text
        if rel in own:
            name = shipped_name(rel)
            # Link text that is the file name ("RUNBOOK-pt.md", "docs/QUICKSTART.md") shows the shipped name.
            if re.sub(r"</?code>", "", text).strip().rsplit("/", 1)[-1] == Path(rel).name:
                text = name
            return f'<a href="{name}"{attrs}>{text}</a>'
        if rel in other:
            sys.exit(f"{source.name}: link to the other language's version left: {href}")
        return text
    return ANCHOR_RE.sub(repl, page_html)


def fix_list_indent(text: str) -> str:
    """Reads lists the way GitHub does.

    GitHub continues a numbered list item with a 3-space indent; Python-Markdown needs 4. And a new list item
    right after an indented paragraph must be preceded by a blank line, or Python-Markdown joins it to the
    paragraph.
    """
    lines, fenced = [], False
    for line in text.split("\n"):
        if line.startswith("```"):
            fenced = not fenced
        if not fenced:
            if re.match(r"^ {3}\S", line):
                line = " " + line
            if re.match(r"^(\d+\.|[-*]) ", line) and lines and lines[-1].startswith("    ") and lines[-1].strip():
                lines.append("")
        lines.append(line)
    return "\n".join(lines)


def strip_language_mentions(text: str) -> str:
    text = HEADER_LINK.sub(r"\1", text)
    for note in LANGUAGE_NOTES:
        text = text.replace(note, "")
    return text


def render_markdown(source: Path, project: Path, lang: str, version: str) -> str:
    md = markdown.Markdown(extensions=[
        "tables", "fenced_code", "sane_lists",
        TocExtension(slugify=slugify_unicode, toc_depth="1-6"),
    ])
    text = source.read_text(encoding="utf-8").replace("\r\n", "\n")
    body = md.convert(fix_list_indent(strip_language_mentions(text)))
    body = rewrite_links(body, source, project, lang)
    body, charts = MERMAID_BLOCK.subn(r'<pre class="mermaid">\1</pre>', body)
    title = Path(shipped_name(source.name)).stem
    return (f'<!doctype html><html lang="{lang.lower()}"><head><meta charset="utf-8"><title>{title}</title>'
            f'<style>{CSS}</style></head><body>{body}'
            f'<p class="doc-footer">Sage-Saft-Entities-Creator {version}</p>'
            f'{MERMAID_SCRIPT if charts else ""}</body></html>')


def print_pdf(browser: str, html_file: Path, pdf_file: Path, profile: Path) -> None:
    subprocess.run([
        browser, "--headless=new", "--disable-gpu", "--no-first-run", "--disable-extensions",
        f"--user-data-dir={profile}", "--no-pdf-header-footer", "--virtual-time-budget=15000",
        f"--print-to-pdf={pdf_file}", html_file.as_uri(),
    ], check=True, capture_output=True, timeout=120)
    if not pdf_file.exists() or pdf_file.stat().st_size == 0:
        sys.exit(f"PDF not created: {pdf_file}")
    relink_pdf(pdf_file)


def relink_pdf(pdf_file: Path) -> None:
    """Makes the links to the other shipped files relative.

    The browser turns a relative link into an absolute file path (the temporary folder the HTML was in), which
    would break once the zip is extracted. Each such link becomes a link to the file name alone, in the same folder.
    """
    doc = pymupdf.open(pdf_file)
    changed = False
    for page in doc:
        for link in page.get_links():
            target = link.get("file")
            if link.get("kind") not in (pymupdf.LINK_LAUNCH, pymupdf.LINK_GOTOR) or not target:
                continue
            name = target.replace("\\", "/").rsplit("/", 1)[-1].split("#", 1)[0]
            page.delete_link(link)
            if name.lower().endswith(".pdf"):
                page.insert_link({"kind": pymupdf.LINK_GOTOR, "from": link["from"], "file": name, "page": 0})
            else:
                page.insert_link({"kind": pymupdf.LINK_LAUNCH, "from": link["from"], "file": name})
            changed = True
    if changed:
        doc.saveIncr()
    doc.close()


def main() -> None:
    if len(sys.argv) != 4:
        sys.exit(__doc__)
    project = Path(sys.argv[1]).resolve()
    out = Path(sys.argv[2]).resolve()
    version = sys.argv[3]

    browser = find_browser()
    with tempfile.TemporaryDirectory() as tmp:
        tmp = Path(tmp)
        profile = tmp / "profile"
        for lang, docs in DOCS.items():
            folder = out / lang
            folder.mkdir(parents=True, exist_ok=True)
            for doc in docs:
                source = project / doc
                target = folder / shipped_name(doc)
                if source.suffix == ".md":
                    page = tmp / f"{lang}-{source.stem}.html"
                    page.write_text(render_markdown(source, project, lang, version), encoding="utf-8")
                    print_pdf(browser, page, target, profile)
                    with pymupdf.open(target) as pdf:
                        if re.search(r"flowchart (LR|TD|TB|RL|BT)", "".join(p.get_text() for p in pdf)):
                            sys.exit(f"{doc}: a flowchart was printed as text (Mermaid didn't load; "
                                     f"internet access to {MERMAID_URL} is needed).")
                else:
                    shutil.copyfile(source, target)
                print(f"  {doc} -> {lang}/{target.name}")


if __name__ == "__main__":
    main()
