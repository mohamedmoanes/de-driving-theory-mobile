from __future__ import annotations

import argparse
import hashlib
import json
import re
from collections import defaultdict
from pathlib import Path
from typing import Any, Dict, List

ROOT = Path(__file__).resolve().parent
DEFAULT_OUTPUT = ROOT / "data" / "questions"

LANGUAGE_FILES = {
    "en": "driving_theory_questions.json",
    "de": "driving_theory_questions_de.json",
    "ar": "driving_theory_questions_ar.json",
}

CHAPTER_ID = re.compile(r"^(\d+\.\d+\.\d+)")
THEME_ID = re.compile(r"^(\d+\.\d+)")


def chapter_of(question: Dict[str, Any]) -> str:
    match = CHAPTER_ID.match(question.get("question_id", ""))
    if not match:
        raise ValueError(f"Missing chapter id in question {question.get('question_id')!r}")
    return match.group(1)


def answer_text(answer: Dict[str, Any]) -> str:
    return answer.get("text") or answer.get("letter") or ""


def texts(answers: List[Dict[str, Any]]) -> List[str]:
    return [text for text in (answer_text(answer) for answer in answers) if text]


def load_questions(path: Path) -> List[Dict[str, Any]]:
    with path.open(encoding="utf-8") as handle:
        data = json.load(handle)
    if not isinstance(data, list):
        raise ValueError(f"Expected a list of questions in {path}")
    return data


def write_json(path: Path, payload: Any) -> str:
    path.parent.mkdir(parents=True, exist_ok=True)
    content = json.dumps(payload, ensure_ascii=False, indent=2) + "\n"
    path.write_text(content, encoding="utf-8")
    return hashlib.sha256(content.encode("utf-8")).hexdigest()


def app_question(questions: Dict[str, Dict[str, Any]]) -> Dict[str, Any]:
    english = questions["en"]
    question_id = english["question_id"]
    image_urls = english.get("image_urls") or []
    points_match = re.search(r"\d+", english.get("points", ""))
    record = {
        "id": question_id,
        "categoryId": chapter_of(english),
        "part1": question_id.startswith("1."),
        "points": int(points_match.group()) if points_match else 0,
        "licenses": english.get("licenses", []),
        "image": image_urls[0] if image_urls else None,
        "imageUrls": image_urls,
        "videoUrls": english.get("video_urls") or [],
    }
    for language in LANGUAGE_FILES:
        question = questions[language]
        suffix = "" if language == "en" else f"_{language}"
        record[f"text{suffix}"] = question.get("question_text", "")
        record[f"options{suffix}"] = texts(question.get("options", []))
        record[f"correctAnswers{suffix}"] = texts(question.get("correct_answers", []))
        record[f"explanation{suffix}"] = question.get("comment", "")
    return record


def generate(source_dir: Path, output_dir: Path) -> Dict[str, Any]:
    grouped: Dict[str, Dict[str, List[Dict[str, Any]]]] = {}
    for language, filename in LANGUAGE_FILES.items():
        grouped[language] = defaultdict(list)
        for question in load_questions(source_dir / filename):
            grouped[language][chapter_of(question)].append(question)

    chapter_ids = set(grouped["en"])
    for language in LANGUAGE_FILES:
        if set(grouped[language]) != chapter_ids:
            raise ValueError(f"Chapter ids differ for language {language}")

    theme_names: Dict[str, Dict[str, str]] = {language: {} for language in LANGUAGE_FILES}
    for language in LANGUAGE_FILES:
        for chapter_id, questions in grouped[language].items():
            theme_match = THEME_ID.match(chapter_id)
            if not theme_match:
                continue
            theme_id = theme_match.group(1)
            name = questions[0].get("theme_name", "")
            if theme_id in theme_names[language] and theme_names[language][theme_id] != name:
                raise ValueError(f"Theme names differ for {theme_id} in {language}")
            theme_names[language][theme_id] = name

    expected_paths: set[Path] = set()
    chapters: List[Dict[str, Any]] = []

    for chapter_id in sorted(chapter_ids):
        by_language = {
            language: {question["question_id"]: question for question in grouped[language][chapter_id]}
            for language in LANGUAGE_FILES
        }
        english_ids = [question["question_id"] for question in grouped["en"][chapter_id]]
        if len(english_ids) != len(by_language["en"]):
            raise ValueError(f"Duplicate question ids in chapter {chapter_id}")
        for language in LANGUAGE_FILES:
            if set(by_language[language]) != set(english_ids):
                raise ValueError(f"Question ids differ for chapter {chapter_id} in {language}")

        records = [
            app_question({language: by_language[language][question_id] for language in LANGUAGE_FILES})
            for question_id in english_ids
        ]
        path = Path(f"{chapter_id}.json")
        checksum = write_json(output_dir / path, records)
        expected_paths.add(output_dir / path)

        theme_match = THEME_ID.match(chapter_id)
        theme_id = theme_match.group(1) if theme_match else ""
        names = {
            "" if language == "en" else f"_{language}": grouped[language][chapter_id][0].get("chapter_name", "")
            for language in LANGUAGE_FILES
        }
        chapter_entry = {
            "path": path.as_posix(),
            "chapterId": chapter_id,
            "themeId": theme_id,
            "questionCount": len(records),
            "imageCount": sum(len(record["imageUrls"]) for record in records),
            "videoCount": sum(len(record["videoUrls"]) for record in records),
            "sha256": checksum,
        }
        for suffix, name in names.items():
            chapter_entry[f"chapterName{suffix}"] = name
        chapters.append(chapter_entry)

    themes_by_id: Dict[str, Dict[str, Any]] = {}
    for entry in chapters:
        theme_id = entry.pop("themeId")
        theme = themes_by_id.setdefault(theme_id, {"id": theme_id, "chapters": []})
        theme["chapters"].append(entry)
    for theme_id, theme in themes_by_id.items():
        for language in LANGUAGE_FILES:
            suffix = "" if language == "en" else f"_{language}"
            theme[f"name{suffix}"] = theme_names[language].get(theme_id, "")

    manifest = {
        "schemaVersion": 3,
        "languages": list(LANGUAGE_FILES),
        "classFilter": "id starts with '1.' or licenses contains the class code",
        "themes": [themes_by_id[theme_id] for theme_id in sorted(themes_by_id)],
    }
    manifest_path = output_dir / "manifest.json"
    write_json(manifest_path, manifest)
    expected_paths.add(manifest_path)

    for path in output_dir.rglob("*.json"):
        if path.is_file() and path not in expected_paths:
            path.unlink()
    for directory in sorted((p for p in output_dir.rglob("*") if p.is_dir()), key=lambda p: len(p.parts), reverse=True):
        if not any(directory.iterdir()):
            directory.rmdir()

    return manifest


def main() -> None:
    parser = argparse.ArgumentParser(description="Export app-ready multilingual question bundles")
    parser.add_argument("--source-dir", type=Path, default=ROOT)
    parser.add_argument("--output", type=Path, default=DEFAULT_OUTPUT)
    args = parser.parse_args()

    manifest = generate(args.source_dir.resolve(), args.output.resolve())
    chapter_count = sum(len(theme["chapters"]) for theme in manifest["themes"])
    print(f"wrote {chapter_count} chapter files to {args.output}")


if __name__ == "__main__":
    main()
