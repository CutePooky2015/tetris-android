"""生成软件著作权登记用「源代码样本」：前 30 页 + 后 30 页，每页 50 行。

用法：python tools/make_copyright_sample.py
输出：docs/copyright/源代码样本.txt
"""
from __future__ import annotations

from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "src" / "com" / "pookywu" / "tetris"
OUT = ROOT / "docs" / "copyright" / "源代码样本.txt"
PAGE_LINES = 50
PAGES_PER_END = 30
SOFTWARE = "方块消消乐"
VERSION = "V1.2.0"


def collect_lines() -> list[str]:
    lines: list[str] = []
    for f in sorted(SRC.glob("*.java")):
        lines.append(f"// ==================== {f.name} ====================")
        lines.extend(f.read_text(encoding="utf-8").splitlines())
    return lines


def main() -> None:
    all_lines = collect_lines()
    need = PAGE_LINES * PAGES_PER_END
    if len(all_lines) <= need * 2:
        sample = all_lines
        how = f"全文（共 {len(all_lines)} 行）"
    else:
        sample = all_lines[:need] + all_lines[-need:]
        how = f"前 {need} 行 + 后 {need} 行（全文共 {len(all_lines)} 行）"

    pages = [sample[i:i + PAGE_LINES] for i in range(0, len(sample), PAGE_LINES)]
    out: list[str] = []
    for idx, page in enumerate(pages, 1):
        # 页眉（排版为 PDF 时建议放到页眉区）
        out.append(f"【{index_header(idx, len(pages))}】 软件名称：{SOFTWARE}  版本：{VERSION}")
        out.extend(page)
        out.append("")  # 页间空行仅作分隔
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("\n".join(out) + "\n", encoding="utf-8")
    print(f"written {OUT}")
    print(f"source: {how}; pages: {len(pages)} ({PAGE_LINES} lines/page)")


def index_header(idx: int, total: int) -> str:
    return f"第 {idx} / {total} 页"


if __name__ == "__main__":
    main()
