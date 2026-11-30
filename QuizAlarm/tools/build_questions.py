# -*- coding: utf-8 -*-
"""연습 문제 JSON을 만든다. 기출 원문이 아니라 직접 작성한 문항이다."""
import json
import os
import sys

from bank_history import ROWS as HISTORY
from bank_toeic import ROWS as TOEIC
from bank_license import ROWS as LICENSE
from bank_engineer import ROWS as ENGINEER

OUT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "questions.json")


def pack(domain, rows):
    items = []
    seen = set()
    for index, row in enumerate(rows):
        if len(row) != 5:
            raise SystemExit(f"{domain} #{index + 1} 항목 수가 {len(row)}개입니다.")
        prompt, correct, wrong1, wrong2, wrong3 = row
        texts = [prompt, correct, wrong1, wrong2, wrong3]
        if any(not str(text).strip() for text in texts):
            raise SystemExit(f"{domain} #{index + 1} 빈 문장이 있습니다.")
        if prompt in seen:
            raise SystemExit(f"{domain} 중복 문제: {prompt}")
        seen.add(prompt)
        choices = [wrong1, wrong2, wrong3]
        if correct in choices or len(set(choices)) != 3:
            raise SystemExit(f"{domain} 보기가 겹칩니다: {prompt}")
        slot = index % 4
        choices.insert(slot, correct)
        items.append({
            "domain": domain,
            "prompt": prompt,
            "choices": choices,
            "answer": slot,
        })
    return items


def main():
    groups = [
        ("history", HISTORY),
        ("toeic", TOEIC),
        ("license", LICENSE),
        ("engineer", ENGINEER),
    ]
    all_items = []
    for domain, rows in groups:
        if len(rows) != 100:
            raise SystemExit(f"{domain} 문제 수가 {len(rows)}개입니다. 100개여야 합니다.")
        all_items.extend(pack(domain, rows))
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, "w", encoding="utf-8", newline="\n") as handle:
        json.dump(all_items, handle, ensure_ascii=False, indent=2)
        handle.write("\n")
    print(f"wrote {len(all_items)} -> {os.path.abspath(OUT)}")


if __name__ == "__main__":
    sys.exit(main())
