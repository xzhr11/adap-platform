#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
把项目 README.md 转换成《代码说明文档》Word 版（带封面、目录式标题、表格与运行截图）。

用法：
    python tools/build_doc.py

依赖：python-docx
"""

import os
import re

from docx import Document
from docx.enum.section import WD_SECTION
from docx.enum.table import WD_TABLE_ALIGNMENT
from docx.enum.text import WD_ALIGN_PARAGRAPH, WD_BREAK, WD_LINE_SPACING
from docx.oxml import OxmlElement
from docx.oxml.ns import qn
from docx.shared import Cm, Pt, RGBColor

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
README = os.path.join(ROOT, "README.md")
OUT = os.path.join(os.path.dirname(ROOT), "代码说明文档.docx")  # 与项目同级目录 8/ 下

BODY_FONT = "宋体"
HEAD_FONT = "黑体"
CODE_FONT = "Consolas"


def set_font(run, name, size=None, bold=None, color=None):
    run.font.name = name
    run._element.rPr.rFonts.set(qn("w:eastAsia"), name)
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if color is not None:
        run.font.color.rgb = color


def shade(paragraph, hex_fill="F4F5F7"):
    p_pr = paragraph._p.get_or_add_pPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), hex_fill)
    p_pr.append(shd)



def set_table_no_borders(table):
    """封面信息表：显式清掉四条外框与内部线，只保留两列文字排版。"""
    tbl_pr = table._tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "none")
        el.set(qn("w:sz"), "0")
        el.set(qn("w:space"), "0")
        borders.append(el)
    tbl_pr.append(borders)


def set_table_borders(table, sz=4):
    tbl = table._tbl
    tbl_pr = tbl.tblPr
    borders = OxmlElement("w:tblBorders")
    for edge in ("top", "left", "bottom", "right", "insideH", "insideV"):
        el = OxmlElement(f"w:{edge}")
        el.set(qn("w:val"), "single")
        el.set(qn("w:sz"), str(sz))
        el.set(qn("w:space"), "0")
        el.set(qn("w:color"), "B9C2C7")
        borders.append(el)
    tbl_pr.append(borders)
    tbl_w = OxmlElement("w:tblW")
    tbl_w.set(qn("w:type"), "pct")
    tbl_w.set(qn("w:w"), "5000")
    tbl_pr.append(tbl_w)


def cell_shade(cell, hex_fill="EEF2F1"):
    tc_pr = cell._tc.get_or_add_tcPr()
    shd = OxmlElement("w:shd")
    shd.set(qn("w:val"), "clear")
    shd.set(qn("w:color"), "auto")
    shd.set(qn("w:fill"), hex_fill)
    tc_pr.append(shd)


def init_styles(doc):
    normal = doc.styles["Normal"]
    normal.font.name = BODY_FONT
    normal.font.size = Pt(10.5)
    normal.element.rPr.rFonts.set(qn("w:eastAsia"), BODY_FONT)
    normal.paragraph_format.line_spacing = 1.5
    normal.paragraph_format.space_after = Pt(4)

    for name, size, before, after in (("Heading 1", 16, 20, 10),
                                      ("Heading 2", 13, 14, 6),
                                      ("Heading 3", 11.5, 10, 4)):
        st = doc.styles[name]
        st.font.name = HEAD_FONT
        st.element.rPr.rFonts.set(qn("w:eastAsia"), HEAD_FONT)
        st.font.size = Pt(size)
        st.font.bold = True
        st.font.color.rgb = RGBColor(0x1F, 0x2A, 0x2E)
        st.paragraph_format.space_before = Pt(before)
        st.paragraph_format.space_after = Pt(after)
        st.paragraph_format.line_spacing = 1.3


def add_cover(doc):
    for _ in range(3):
        doc.add_paragraph()

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    set_font(p.add_run("《智能系统开发》期末大作业"), HEAD_FONT, 16, True)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(18)
    set_font(p.add_run("电动车辅助驾驶感知与预警平台"), HEAD_FONT, 26, True)

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(10)
    set_font(p.add_run("代码说明文档"), BODY_FONT, 15, False, RGBColor(0x55, 0x60, 0x66))

    p = doc.add_paragraph()
    p.alignment = WD_ALIGN_PARAGRAPH.CENTER
    p.paragraph_format.space_before = Pt(6)
    set_font(p.add_run("Spring Boot + Spring MVC + MyBatis + MySQL · Vue 3 · YOLOv8"),
             BODY_FONT, 10.5, False, RGBColor(0x77, 0x82, 0x88))

    for _ in range(4):
        doc.add_paragraph()

    info = [("姓　　名", "【待填写】"),
            ("学　　号", "【待填写】"),
            ("班　　级", "【待填写】"),
            ("申报轨道", "轨道 B（AI 辅助开发）"),
            ("Git 仓库", "【待填写：Gitee 公开仓库地址】"),
            ("完成日期", "2026 年 12 月")]
    table = doc.add_table(rows=len(info), cols=2)
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    table.autofit = False
    table.columns[0].width = Cm(4.6)
    # 封面信息不画表格线，只靠对齐成两列文字
    table.columns[1].width = Cm(9.6)
    set_table_no_borders(table)
    for row, (key, value) in zip(table.rows, info):
        row.cells[0].width = Cm(4.2)
        row.cells[1].width = Cm(9.5)
        kp = row.cells[0].paragraphs[0]
        kp.alignment = WD_ALIGN_PARAGRAPH.CENTER
        set_font(kp.add_run(key), BODY_FONT, 10.5)
        vp = row.cells[1].paragraphs[0]
        vp.alignment = WD_ALIGN_PARAGRAPH.CENTER
        set_font(vp.add_run(value), BODY_FONT, 10.5)

    doc.add_section(WD_SECTION.NEW_PAGE)


def add_runs_with_markup(paragraph, text, size=10.5, base_bold=False):
    """处理 **加粗** 与 `代码` 两种行内标记"""
    tokens = re.split(r"(\*\*[^*]+\*\*|`[^`]+`)", text)
    for token in tokens:
        if not token:
            continue
        if token.startswith("**") and token.endswith("**"):
            run = paragraph.add_run(token[2:-2])
            set_font(run, BODY_FONT, size, True)
        elif token.startswith("`") and token.endswith("`"):
            run = paragraph.add_run(token[1:-1])
            set_font(run, CODE_FONT, size - 0.5, base_bold)
            run.font.color.rgb = RGBColor(0x1F, 0x6F, 0x6B)
        else:
            run = paragraph.add_run(token)
            set_font(run, BODY_FONT, size, base_bold)


def add_table(doc, rows):
    header = [c.strip() for c in rows[0].strip().strip("|").split("|")]
    body = [[c.strip() for c in r.strip().strip("|").split("|")] for r in rows[2:]]
    table = doc.add_table(rows=1, cols=len(header))
    table.alignment = WD_TABLE_ALIGNMENT.CENTER
    set_table_borders(table)

    for idx, text in enumerate(header):
        cell = table.rows[0].cells[idx]
        cell_shade(cell)
        cell.paragraphs[0].alignment = WD_ALIGN_PARAGRAPH.CENTER
        set_font(cell.paragraphs[0].add_run(text.replace("**", "")), HEAD_FONT, 9.5, True)

    for row_data in body:
        cells = table.add_row().cells
        for idx, text in enumerate(row_data[:len(header)]):
            para = cells[idx].paragraphs[0]
            para.paragraph_format.line_spacing = 1.15
            add_runs_with_markup(para, text, size=9.5)

    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def add_code_block(doc, lines):
    for idx, line in enumerate(lines):
        para = doc.add_paragraph()
        para.paragraph_format.line_spacing = 1.1
        para.paragraph_format.space_after = Pt(0)
        para.paragraph_format.left_indent = Cm(0.4)
        shade(para)
        run = para.add_run(line if line else " ")
        set_font(run, CODE_FONT, 9)
    doc.add_paragraph().paragraph_format.space_after = Pt(2)


def add_image(doc, path, alt):
    if not os.path.exists(path):
        para = doc.add_paragraph()
        set_font(para.add_run(f"[缺少截图：{path}]"), BODY_FONT, 10, False, RGBColor(0xC0, 0x39, 0x2B))
        return
    para = doc.add_paragraph()
    para.alignment = WD_ALIGN_PARAGRAPH.CENTER
    para.paragraph_format.space_before = Pt(6)
    para.paragraph_format.space_after = Pt(4)
    para.add_run().add_picture(path, width=Cm(15.4))
    cap = doc.add_paragraph()
    cap.alignment = WD_ALIGN_PARAGRAPH.CENTER
    cap.paragraph_format.space_after = Pt(10)
    set_font(cap.add_run(f"图：{alt}（系统真实运行截图）"), BODY_FONT, 9, False,
             RGBColor(0x6B, 0x76, 0x7C))


def convert(doc):
    with open(README, "r", encoding="utf-8") as fp:
        lines = fp.read().splitlines()

    in_code = False
    code_buf = []
    table_buf = []
    skip_first_h1 = True
    first_h2 = True

    def flush_table():
        nonlocal table_buf
        if table_buf:
            add_table(doc, table_buf)
            table_buf = []

    for raw in lines:
        line = raw.rstrip()

        if line.startswith("```"):
            if in_code:
                add_code_block(doc, code_buf)
                code_buf = []
                in_code = False
            else:
                flush_table()
                in_code = True
            continue
        if in_code:
            code_buf.append(line)
            continue

        if line.startswith("|"):
            table_buf.append(line)
            continue
        flush_table()

        if not line.strip():
            continue
        if line.strip() == "---":
            continue

        if line.startswith("《智能系统开发》期末大作业 ·"):
            continue
        if line.startswith("# "):
            if skip_first_h1:
                skip_first_h1 = False
                continue
            doc.add_heading(line[2:].strip().replace("`", "").replace("**", ""), level=1)
            continue
        if line.startswith("## "):
            title = line[3:].strip().replace("`", "").replace("**", "")
            if title.startswith("一、"):
                first_h2 = False
            doc.add_heading(title, level=1)
            continue
        if line.startswith("### "):
            doc.add_heading(line[4:].strip().replace("`", "").replace("**", ""), level=2)
            continue

        m = re.match(r"!\[(.*?)\]\((.*?)\)", line.strip())
        if m:
            alt, rel = m.group(1), m.group(2)
            add_image(doc, os.path.join(ROOT, rel), alt)
            continue

        stripped = line.strip()
        if stripped.startswith("- ") or re.match(r"^\d+\.\s", stripped):
            text = re.sub(r"^(-\s|\d+\.\s)", "", stripped)
            para = doc.add_paragraph(style="List Bullet" if stripped.startswith("- ") else "List Number")
            para.paragraph_format.line_spacing = 1.4
            para.paragraph_format.space_after = Pt(2)
            add_runs_with_markup(para, text)
            continue

        para = doc.add_paragraph()
        para.paragraph_format.first_line_indent = Cm(0.74)
        para.paragraph_format.line_spacing = 1.5
        add_runs_with_markup(para, stripped)


def main():
    doc = Document()
    section = doc.sections[0]
    section.page_height = Cm(29.7)
    section.page_width = Cm(21.0)
    section.top_margin = Cm(2.4)
    section.bottom_margin = Cm(2.2)
    section.left_margin = Cm(2.6)
    section.right_margin = Cm(2.4)

    init_styles(doc)
    add_cover(doc)
    convert(doc)

    footer = doc.sections[0].footer.paragraphs[0]
    footer.alignment = WD_ALIGN_PARAGRAPH.CENTER
    set_font(footer.add_run("电动车辅助驾驶感知与预警平台 · 代码说明文档"), BODY_FONT, 8,
             False, RGBColor(0x9A, 0xA4, 0xA9))

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    doc.save(OUT)
    print("已生成:", OUT)


if __name__ == "__main__":
    main()
