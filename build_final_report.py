# -*- coding: utf-8 -*-
"""퀴~즈 최종 보고서. 표지는 proposal_template.docx를 그대로 쓰고 값만 바꾼다."""
import os
import shutil
from copy import deepcopy

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH
from docx.oxml.ns import qn
from docx.shared import Cm, Inches, Pt, RGBColor
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.abspath(__file__))
TEMPLATE = os.path.join(ROOT, "proposal_template.docx")
OUT_DOCX = os.path.join(ROOT, "2022202060_최성윤_최종보고서.docx")
OUT_PDF = os.path.join(ROOT, "2022202060_최성윤_최종보고서.pdf")
ASSET = os.path.join(ROOT, "_report_assets")

NAVY = (31, 78, 121)
BLUE = (76, 148, 216)
BLUE_SOFT = (232, 243, 252)
AMBER = (180, 83, 9)
AMBER_BG = (255, 247, 237)
RED = (185, 28, 28)
GREEN = (5, 150, 105)
BG = (247, 248, 250)
INK = (17, 24, 39)
MUTED = (107, 114, 128)
LINE = (229, 231, 235)
TRACK = (226, 232, 240)
WHITE = (255, 255, 255)


def font(size, bold=False):
    path = r"C:\Windows\Fonts\malgunbd.ttf" if bold else r"C:\Windows\Fonts\malgun.ttf"
    return ImageFont.truetype(path, size)


def rr(draw, box, radius, fill, outline=None, width=1):
    draw.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)


def new_screen():
    image = Image.new("RGB", (390, 780), BG)
    draw = ImageDraw.Draw(image)
    draw.rectangle((0, 0, 389, 779), outline=LINE, width=2)
    draw.rectangle((0, 0, 389, 36), fill=NAVY)
    draw.text((16, 8), "9:41", font=font(16, True), fill=WHITE)
    return image, draw


def card(draw, box):
    rr(draw, box, 16, WHITE, LINE, 2)


def fab(draw):
    draw.ellipse((318, 700, 370, 752), fill=BLUE)
    draw.line((344, 714, 344, 738), fill=WHITE, width=4)
    draw.line((332, 726, 356, 726), fill=WHITE, width=4)


def switch(draw, x, y, on=True):
    color = BLUE if on else TRACK
    rr(draw, (x, y, x + 46, y + 26), 13, color)
    knob = x + 22 if on else x + 2
    draw.ellipse((knob, y + 2, knob + 22, y + 24), fill=WHITE)


def screen_list():
    image, draw = new_screen()
    draw.text((24, 52), "퀴~즈", font=font(32, True), fill=NAVY)
    draw.text((24, 92), "자격증 문제로 끄는 알람", font=font(16), fill=MUTED)
    draw.text((24, 132), "내 알람", font=font(16, True), fill=INK)
    draw.text((286, 132), "오답노트", font=font(16, True), fill=BLUE)
    alarms = [
        ("07:00", "토익  ·  매일  ·  10문제  ·  80%", True),
        ("07:30", "한국사  ·  매일  ·  10문제  ·  80%", True),
        ("21:00", "정보처리기사  ·  한 번  ·  5문제  ·  70%", False),
    ]
    y = 168
    for time_text, meta, enabled in alarms:
        card(draw, (16, y, 374, y + 108))
        ink = INK if enabled else MUTED
        draw.text((32, y + 18), time_text, font=font(30, True), fill=ink)
        draw.text((32, y + 62), meta, font=font(15), fill=MUTED)
        switch(draw, 308, y + 28, enabled)
        y += 120
    fab(draw)
    return image


def chip(draw, box, text, selected):
    fill = BLUE if selected else WHITE
    color = WHITE if selected else INK
    rr(draw, box, 10, fill, BLUE if selected else LINE, 2)
    f = font(15, True)
    tw = draw.textlength(text, font=f)
    draw.text((box[0] + (box[2] - box[0] - tw) / 2, box[1] + 10), text, font=f, fill=color)


def screen_edit():
    image, draw = new_screen()
    draw.text((24, 48), "←", font=font(24, True), fill=NAVY)
    title = "알람 설정"
    tw = draw.textlength(title, font=font(20, True))
    draw.text(((390 - tw) / 2, 52), title, font=font(20, True), fill=NAVY)
    period = "오전"
    tw = draw.textlength(period, font=font(16))
    draw.text(((390 - tw) / 2, 100), period, font=font(16), fill=MUTED)
    time_text = "07:00"
    tw = draw.textlength(time_text, font=font(48, True))
    draw.text(((390 - tw) / 2, 124), time_text, font=font(48, True), fill=INK)
    card(draw, (16, 196, 374, 620))
    draw.text((32, 212), "알람음", font=font(15), fill=MUTED)
    draw.text((250, 212), "기본 알람  ›", font=font(15, True), fill=INK)
    draw.text((32, 252), "도메인", font=font(15), fill=MUTED)
    chip(draw, (32, 280, 190, 320), "토익", True)
    chip(draw, (200, 280, 358, 320), "한국사", False)
    chip(draw, (32, 332, 190, 372), "운전면허", False)
    chip(draw, (200, 332, 358, 372), "정보처리기사", False)
    draw.text((32, 392), "문제 수", font=font(15), fill=MUTED)
    draw.text((320, 392), "10", font=font(15, True), fill=INK)
    rr(draw, (32, 424, 358, 432), 4, TRACK)
    rr(draw, (32, 424, 180, 432), 4, BLUE)
    draw.ellipse((168, 416, 192, 440), fill=BLUE)
    draw.text((32, 456), "목표 정답률", font=font(15), fill=MUTED)
    draw.text((300, 456), "80%", font=font(15, True), fill=INK)
    rr(draw, (32, 488, 358, 496), 4, TRACK)
    rr(draw, (32, 488, 250, 496), 4, BLUE)
    draw.ellipse((238, 480, 262, 504), fill=BLUE)
    draw.text((32, 524), "반복", font=font(15), fill=MUTED)
    chip(draw, (32, 554, 136, 594), "한 번", False)
    chip(draw, (144, 554, 248, 594), "매일", True)
    chip(draw, (256, 554, 358, 594), "요일", False)
    rr(draw, (16, 640, 374, 692), 12, BLUE)
    label = "저장"
    tw = draw.textlength(label, font=font(18, True))
    draw.text(((390 - tw) / 2, 654), label, font=font(18, True), fill=WHITE)
    return image


def screen_quiz():
    image, draw = new_screen()
    rr(draw, (16, 52, 374, 96), 12, AMBER_BG)
    draw.text((32, 64), "알람이 울리는 중", font=font(16, True), fill=AMBER)
    rr(draw, (16, 112, 92, 144), 16, BLUE_SOFT)
    draw.text((30, 118), "토익", font=font(15, True), fill=NAVY)
    draw.text((300, 118), "3 / 10", font=font(16, True), fill=INK)
    card(draw, (16, 160, 374, 620))
    prompt = "The report must be _____ before noon."
    draw.text((32, 180), prompt, font=font(18, True), fill=INK)
    options = ["submit", "submitting", "submits", "submitted"]
    y = 250
    for index, option in enumerate(options):
        selected = index == 3
        rr(draw, (32, y, 358, y + 64), 12, BLUE_SOFT if selected else WHITE, BLUE if selected else LINE, 2)
        draw.text((48, y + 18), f"{index + 1}.  {option}", font=font(18), fill=INK)
        y += 76
    rr(draw, (16, 660, 374, 712), 12, BLUE)
    label = "다음"
    tw = draw.textlength(label, font=font(18, True))
    draw.text(((390 - tw) / 2, 674), label, font=font(18, True), fill=WHITE)
    return image


def screen_result():
    image, draw = new_screen()
    rr(draw, (16, 52, 374, 96), 12, AMBER_BG)
    draw.text((32, 64), "알람이 울리는 중", font=font(16, True), fill=AMBER)
    card(draw, (16, 120, 374, 520))
    draw.text((32, 148), "이번 라운드 결과", font=font(16), fill=MUTED)
    draw.text((32, 184), "60%", font=font(56, True), fill=RED)
    draw.text((32, 264), "목표 80%   ·   6 / 10", font=font(18, True), fill=INK)
    rr(draw, (32, 320, 358, 430), 12, AMBER_BG)
    draw.text((48, 344), "목표에 못 미쳤습니다.", font=font(18, True), fill=AMBER)
    draw.text((48, 380), "틀린 4문제만 다시 풀면", font=font(16), fill=INK)
    draw.text((48, 406), "맞힌 문제는 맞은 채로 남습니다.", font=font(16), fill=INK)
    rr(draw, (16, 560, 374, 612), 12, BLUE)
    label = "오답 다시 풀기"
    tw = draw.textlength(label, font=font(18, True))
    draw.text(((390 - tw) / 2, 574), label, font=font(18, True), fill=WHITE)
    return image


def screen_calendar():
    image, draw = new_screen()
    draw.text((24, 48), "←", font=font(24, True), fill=NAVY)
    title = "오답노트"
    tw = draw.textlength(title, font=font(20, True))
    draw.text(((390 - tw) / 2, 52), title, font=font(20, True), fill=NAVY)
    draw.text((36, 112), "‹", font=font(32, True), fill=NAVY)
    month = "2026년 12월"
    tw = draw.textlength(month, font=font(20, True))
    draw.text(((390 - tw) / 2, 118), month, font=font(20, True), fill=INK)
    draw.text((334, 112), "›", font=font(32, True), fill=NAVY)
    weeks = ["일", "월", "화", "수", "목", "금", "토"]
    for index, name in enumerate(weeks):
        color = RED if index == 0 else MUTED
        draw.text((28 + index * 52, 170), name, font=font(14), fill=color)
    noted = {1, 2, 8, 15}
    today = 1
    start_col = 1  # 2026-12-01 is Tuesday
    for day in range(1, 32):
        pos = start_col + day - 1
        col = pos % 7
        row = pos // 7
        x = 18 + col * 52
        y = 204 + row * 52
        if day in noted:
            draw.ellipse((x, y, x + 40, y + 40), fill=BLUE_SOFT, outline=BLUE if day == today else None, width=2)
            color = NAVY
            used = font(16, True)
        else:
            color = INK
            used = font(16)
            if day == today:
                draw.ellipse((x, y, x + 40, y + 40), outline=BLUE, width=2)
        label = str(day)
        tw = draw.textlength(label, font=used)
        draw.text((x + (40 - tw) / 2, y + 8), label, font=used, fill=color)
    draw.text((24, 620), "색이 있는 날짜에 기록이 있습니다.", font=font(15), fill=MUTED)
    draw.text((24, 680), "전체 기록 삭제", font=font(16, True), fill=RED)
    return image


def screen_day():
    image, draw = new_screen()
    draw.text((24, 48), "←", font=font(24, True), fill=NAVY)
    title = "2026년 12월 1일 (화)"
    tw = draw.textlength(title, font=font(16, True))
    draw.text(((390 - tw) / 2, 54), title, font=font(16, True), fill=NAVY)
    draw.text((230, 100), "이 날짜 기록 삭제", font=font(14, True), fill=RED)
    card(draw, (16, 140, 374, 280))
    draw.text((32, 158), "07:05", font=font(28, True), fill=INK)
    draw.text((32, 204), "토익  ·  설정 07:00  ·  10문제", font=font(15), fill=MUTED)
    draw.text((32, 232), "틀린 문제 3  ·  알람 해제", font=font(15), fill=MUTED)
    draw.text((32, 258), "접기", font=font(15, True), fill=BLUE)
    draw.text((320, 258), "삭제", font=font(15, True), fill=RED)
    card(draw, (32, 296, 374, 380))
    draw.text((48, 314), "The report must be _____ before noon.", font=font(15), fill=INK)
    draw.text((48, 346), "1번 틀림 · 최종 맞춤", font=font(14, True), fill=AMBER)
    card(draw, (32, 396, 374, 480))
    draw.text((48, 414), "She has worked in this office _____ 2019.", font=font(15), fill=INK)
    draw.text((48, 446), "2번 틀림", font=font(14, True), fill=RED)
    return image


def save_screens():
    os.makedirs(ASSET, exist_ok=True)
    screens = {
        "list": screen_list(),
        "edit": screen_edit(),
        "quiz": screen_quiz(),
        "result": screen_result(),
        "calendar": screen_calendar(),
        "day": screen_day(),
    }
    paths = {}
    for name, image in screens.items():
        path = os.path.join(ASSET, name + ".png")
        image.save(path)
        paths[name] = path
    summary = Image.new("RGB", (1200, 820), WHITE)
    thumbs = [screens["list"], screens["quiz"], screens["calendar"]]
    x = 20
    for thumb in thumbs:
        fitted = thumb.resize((370, 740), Image.Resampling.LANCZOS)
        summary.paste(fitted, (x, 40))
        x += 400
    summary_path = os.path.join(ASSET, "summary.png")
    summary.save(summary_path)
    paths["summary"] = summary_path
    return paths


def set_run_font(run, size=None, bold=None, color=None):
    run.font.name = "Malgun Gothic"
    run._element.rPr.rFonts.set(qn("w:eastAsia"), "Malgun Gothic")
    if size is not None:
        run.font.size = Pt(size)
    if bold is not None:
        run.bold = bold
    if color is not None:
        run.font.color.rgb = RGBColor(*color)


def replace_blue(paragraph, text):
    blues = []
    for run in paragraph.runs:
        if run.font.color and run.font.color.rgb and str(run.font.color.rgb) == "4C94D8":
            blues.append(run)
    if not blues:
        raise RuntimeError("파란색 값을 찾지 못했습니다: " + paragraph.text)
    blues[0].text = text
    set_run_font(blues[0], color=(0x4C, 0x94, 0xD8))
    for run in blues[1:]:
        run.text = ""


def replace_image(document, path, width):
    inline = document.inline_shapes[0]._inline
    blip = inline.graphic.graphicData.pic.blipFill.blip
    part = document.part.related_parts[blip.embed]
    with open(path, "rb") as handle:
        part._blob = handle.read()
    document.inline_shapes[0].width = width
    document.inline_shapes[0].height = int(width * 820 / 1200)


def add_heading(document, text):
    paragraph = document.add_paragraph()
    paragraph.paragraph_format.space_before = Pt(12)
    paragraph.paragraph_format.space_after = Pt(6)
    run = paragraph.add_run(text)
    set_run_font(run, 16, True, NAVY)
    return paragraph


def add_sub(document, text):
    paragraph = document.add_paragraph()
    paragraph.paragraph_format.space_before = Pt(10)
    paragraph.paragraph_format.space_after = Pt(4)
    run = paragraph.add_run(text)
    set_run_font(run, 13, True, INK)
    return paragraph


def add_body(document, text):
    paragraph = document.add_paragraph()
    paragraph.paragraph_format.space_before = Pt(1)
    paragraph.paragraph_format.space_after = Pt(4)
    paragraph.paragraph_format.line_spacing = 1.12
    run = paragraph.add_run(text)
    set_run_font(run, 11, False, INK)
    return paragraph


def add_bullet(document, text):
    paragraph = document.add_paragraph()
    paragraph.paragraph_format.left_indent = Cm(0.6)
    paragraph.paragraph_format.space_before = Pt(0)
    paragraph.paragraph_format.space_after = Pt(2)
    run = paragraph.add_run("•  " + text)
    set_run_font(run, 11, False, INK)
    return paragraph


def shade(cell, hex_color):
    tc = cell._tc
    tcPr = tc.get_or_add_tcPr()
    shd = deepcopy(tcPr.makeelement(qn("w:shd"), {
        qn("w:fill"): hex_color,
        qn("w:val"): "clear",
    }))
    tcPr.append(shd)


def set_cell(cell, text, bold=False, color=INK, fill=None, size=10):
    cell.text = ""
    paragraph = cell.paragraphs[0]
    paragraph.paragraph_format.space_before = Pt(1)
    paragraph.paragraph_format.space_after = Pt(1)
    run = paragraph.add_run(text)
    set_run_font(run, size, bold, color)
    if fill:
        shade(cell, fill)


def add_table(document, headers, rows):
    table = document.add_table(rows=1 + len(rows), cols=len(headers))
    table.style = "Table Grid"
    for index, header in enumerate(headers):
        set_cell(table.rows[0].cells[index], header, True, WHITE, "1F4E79", 10)
    for r, row in enumerate(rows):
        for c, value in enumerate(row):
            set_cell(table.rows[r + 1].cells[c], value, False, INK, "F7F8FA" if r % 2 else "FFFFFF", 10)
    document.add_paragraph()
    return table


def add_picture(document, path, width):
    paragraph = document.add_paragraph()
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.space_before = Pt(4)
    paragraph.paragraph_format.space_after = Pt(2)
    run = paragraph.add_run()
    run.add_picture(path, width=width)


def add_caption(document, text):
    paragraph = document.add_paragraph()
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    paragraph.paragraph_format.space_after = Pt(8)
    run = paragraph.add_run(text)
    set_run_font(run, 10, False, MUTED)


def build():
    paths = save_screens()
    shutil.copyfile(TEMPLATE, OUT_DOCX)
    document = Document(OUT_DOCX)

    replace_blue(document.paragraphs[2], "퀴~즈")
    replace_blue(document.paragraphs[4], "시각, 알람음, 네 도메인, 문제 수, 목표 정답률을 설정한다.")
    replace_blue(document.paragraphs[5], "목표 정답률을 넘겨야 알람이 꺼지고, 기록은 날짜별 오답노트에 남는다.")
    values = [
        "알람 목록, 설정, 4지선다 풀이, 오답노트 달력",
        "목록, 알람 편집, 문제 풀이, 오답노트",
        "화면 이동, alarmId 전달, 풀이 화면 시작",
        "풀이 동안 알람음을 재생하는 포그라운드 서비스",
        "예약 알람을 받고, 부팅 후 예약을 다시 건다",
        "알람, 문제 400개, 세션, 풀이 기록을 저장한다",
        "AlarmManager로 정확 알람을 예약한다",
    ]
    for index, text in enumerate(values, start=1):
        replace_blue(document.tables[0].rows[index].cells[1].paragraphs[0], text)
    replace_image(document, paths["summary"], Inches(3.15))

    document.add_page_break()
    meta = document.add_paragraph()
    meta.paragraph_format.space_after = Pt(2)
    run = meta.add_run("2022202060  최성윤")
    set_run_font(run, 12, True, NAVY)
    sub = document.add_paragraph()
    sub.paragraph_format.space_after = Pt(8)
    run = sub.add_run("Android 앱 최종 보고서  ·  2026년 12월 1일")
    set_run_font(run, 11, False, MUTED)

    add_heading(document, "Introduction")
    add_body(document, "퀴~즈는 지정한 시각에 알람이 울리고, 자격증 연습 문제를 풀어 목표 정답률에 도달해야 알람이 꺼지는 Android 앱이다. 이름은 잠에서 깨울 때 끝소리를 올려 부르는 말에서 가져왔다. 구현 언어는 Java이고, 패키지는 com.quizalarm.app이다.")
    add_body(document, "알람을 끄려면 문제를 풀어야 하므로 기상 직후 짧은 학습이 이어진다. 알람마다 시각, 알람음, 도메인, 문제 수, 목표 정답률, 반복을 따로 둔다. 도메인은 토익, 한국사, 운전면허, 정보처리기사 네 가지이고, 각 도메인에 직접 작성한 4지선다 연습 문제 100개가 들어 있다. 공개된 기출 원문은 저작권 때문에 그대로 넣지 않았다.")
    add_body(document, "풀이가 끝나면 그 시각의 출제 문제와 틀린 횟수가 SQLite에 남는다. 오답노트는 달력으로 날짜를 고른 뒤 그날의 기록만 보여주고, 기록 한 건, 그날 전체, 노트 전체를 지울 수 있다.")

    add_heading(document, "Main Features")
    add_sub(document, "1. 알람 설정")
    add_body(document, "목록에서 알람을 추가하거나 카드를 눌러 편집한다. 시각, 기기의 알람음, 도메인, 문제 수(1~20), 목표 정답률(10% 간격), 반복(한 번, 매일, 요일)을 저장하면 다음 시각이 예약된다. 스위치로 켜고 끌 수 있고, 끄면 예약도 해제된다. 카드를 길게 누르면 시연용으로 그 알람을 바로 울릴 수 있다.")
    add_sub(document, "2. 목표 정답률로 알람 끄기")
    add_body(document, "알람이 울리면 고른 도메인에서 문제 수만큼 서로 다른 문제를 한 번 뽑는다. 한 알람 안에서는 같은 문제를 두 번 넣지 않는다. 라운드가 끝나면 정답률을 계산한다.")
    add_body(document, "정답률 = 현재까지 맞힌 문제 수 ÷ 처음에 뽑은 문제 수. 예를 들어 10문제, 목표 80%에서 1라운드에 6문제를 맞히면 60%이다. 목표 미만이면 틀린 4문제만 다시 나오고, 이미 맞힌 6문제는 맞은 상태로 남는다. 그 4문제 중 2문제를 맞히면 8/10 = 80%가 되어 알람음이 멈추고 화면을 닫을 수 있다. 1문제만 맞히면 70%이므로 남은 오답만 다시 나온다. 뒤로 가기로는 목표를 넘기 전에 풀이를 끝내지 못한다.")
    add_sub(document, "3. 날짜별 오답노트")
    add_body(document, "메인 화면의 오답노트를 누르면 달력이 나온다. 기록이 있는 날은 색으로 구분되고, 날짜를 누르면 그날 울린 알람만 본다. 각 기록에는 나온 문제, 라운드마다 고른 답, 틀린 횟수가 있다. 기록 한 건, 그 날짜 전체, 노트 전체를 삭제할 수 있다. 삭제는 풀이 기록만 지우고 알람 설정은 남긴다.")

    add_heading(document, "Technical Implementation")
    add_sub(document, "Activities와 Intents")
    add_bullet(document, "MainActivity: 알람 목록, 켜기·끄기, 오답노트로 이동. 진행 중 세션이 있으면 풀이 화면으로 돌아간다.")
    add_bullet(document, "AlarmEditActivity: Intent의 alarmId가 있으면 수정, 없으면 추가이다. 도메인 버튼은 두 줄이다.")
    add_bullet(document, "QuizActivity: 풀이와 라운드 결과를 한 화면의 두 상태로 보여 준다. 화면 잠금 위에서도 보이도록 두었다.")
    add_bullet(document, "WrongNoteActivity: 달력과 날짜별 목록을 한 화면에서 전환한다. 시스템 뒤로 가기는 날짜 화면에서 달력으로 돌아온다.")
    add_bullet(document, "AlarmReceiver가 명시적 Intent로 QuizActivity를 연다. alarmId만 넘기고, 화면은 SQLite에서 알람과 세션을 읽는다.")
    add_sub(document, "Service와 BroadcastReceiver")
    add_body(document, "AlarmReceiver는 AlarmManager의 알람과 BOOT_COMPLETED를 받는다. 알람이 오면 AlarmSoundService를 포그라운드로 시작한 뒤 풀이 화면을 연다. 한 번만 울리는 알람은 울린 뒤 끄고, 반복 알람은 다음 시각을 다시 예약한다. 기기를 다시 켜면 켜 둔 알람을 읽어 예약을 복구한다.")
    add_body(document, "AlarmSoundService는 고른 알람음을 반복 재생하고 알림으로 서비스를 유지한다. 여러 라운드로 풀이가 길어져도 화면이 가려지면 소리가 끊기지 않는다. 목표 정답률에 닿으면 QuizActivity가 서비스를 중지한다.")
    add_sub(document, "SQLite")
    add_body(document, "AppDatabase가 SQLiteOpenHelper로 quiz_alarm.db를 연다. 문제 원문은 assets/questions.json에 있고, 데이터베이스를 만들거나 올릴 때 questions 테이블로 넣는다. 알람 설정은 업그레이드 때 유지하고, 예전 문제만 400문제로 바꾼다.")
    add_table(document, ["테이블", "저장하는 내용"], [
        ["alarms", "시각, 켜짐, 알람음 URI, 도메인, 문제 수, 목표 정답률, 반복"],
        ["questions", "도메인, 지문, 보기 4개, 정답 번호. 도메인마다 100문제"],
        ["sessions", "출제 목록, 맞힌 문제, 대기열, 울린 시각, 도메인·시·분"],
        ["attempts", "세션, 라운드, 문제, 고른 보기, 맞힘 여부"],
    ])
    add_body(document, "새 알람이 울려도 지난 세션과 답안은 지우지 않는다. 그래서 오답노트가 지난 날짜를 보여줄 수 있다. 세션에는 울린 시각과 그때의 도메인·시각을 같이 저장해, 알람을 지운 뒤에도 노트가 남는다. 한 세션의 처음 출제는 문제 id와 지문이 겹치지 않게 뽑는다.")
    add_sub(document, "Widgets, Layouts, 그 밖의 구성")
    add_bullet(document, "목록은 RecyclerView와 카드, 편집은 ConstraintLayout과 SeekBar, 도메인 토글 버튼이다.")
    add_bullet(document, "풀이 화면은 지문, 보기 버튼 네 개, 진행 표시, 하단 동작 버튼이다.")
    add_bullet(document, "오답노트는 GridLayout으로 만든 달력과, 날짜별 RecyclerView이다.")
    add_bullet(document, "알람 예약은 AlarmManager의 정확 알람, 알람음 선택은 RingtoneManager를 쓴다.")
    add_sub(document, "주요 소스 파일")
    add_table(document, ["파일", "역할"], [
        ["MainActivity.java", "알람 목록과 오답노트 입구"],
        ["AlarmEditActivity.java", "알람 값 입력, 저장, 예약"],
        ["QuizActivity.java", "풀이, 정답률, 오답 반복, 알람 해제"],
        ["WrongNoteActivity.java", "달력, 날짜별 기록, 삭제"],
        ["AlarmReceiver.java", "알람 수신, 부팅 후 예약 복구"],
        ["AlarmSoundService.java", "풀이 동안 알람음 재생"],
        ["AlarmScheduler.java", "정확 알람 예약과 해제"],
        ["AppDatabase.java", "SQLite 저장, 문제 시드, 오답 조회·삭제"],
        ["activity_main.xml", "알람 목록"],
        ["activity_alarm_edit.xml", "알람 설정"],
        ["activity_quiz.xml", "풀이와 결과"],
        ["activity_wrong_note.xml", "오답노트 달력과 날짜 목록"],
    ])

    add_heading(document, "Running Examples")
    add_body(document, "아래 화면은 구현한 레이아웃과 같은 구성이다. 목록에서 알람을 만들고, 알람이 울리면 문제를 풀며, 목표에 못 미치면 오답만 반복한다. 끝난 기록은 달력에서 날짜를 눌러 확인하고 지울 수 있다.")
    add_picture(document, paths["list"], Inches(2.55))
    add_caption(document, "그림 1. 알람 목록. 오른쪽 위 오답노트로 달력에 들어간다.")
    add_picture(document, paths["edit"], Inches(2.55))
    add_caption(document, "그림 2. 알람 설정. 도메인은 토익, 한국사, 운전면허, 정보처리기사이다.")
    add_picture(document, paths["quiz"], Inches(2.55))
    add_caption(document, "그림 3. 알람이 울리는 동안의 4지선다 풀이.")
    add_picture(document, paths["result"], Inches(2.55))
    add_caption(document, "그림 4. 목표 80%에 못 미친 60%. 틀린 문제만 다시 푼다.")
    add_picture(document, paths["calendar"], Inches(2.55))
    add_caption(document, "그림 5. 오답노트 달력. 색이 있는 날에 기록이 있다.")
    add_picture(document, paths["day"], Inches(2.55))
    add_caption(document, "그림 6. 12월 1일 기록. 틀린 횟수를 보고 한 건 또는 그날 전체를 지운다.")

    document.save(OUT_DOCX)
    print("docx", OUT_DOCX)


if __name__ == "__main__":
    build()
