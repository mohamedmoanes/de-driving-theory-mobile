from __future__ import annotations

import argparse
import json
import re
from pathlib import Path
from typing import Any, Dict, Iterable, List

ROOT = Path(__file__).resolve().parent
LANGUAGES = ("en", "de", "ar")
SUFFIXES = {"en": "", "de": "_de", "ar": "_ar"}
ANDROID_DIRS = {"en": "values", "de": "values-de", "ar": "values-ar"}


def normalize(value: str) -> str:
    return re.sub(r"[.\-]", "_", value)


def kotlin_string(value: str) -> str:
    escaped = (
        value.replace("\\", "\\\\")
        .replace('"', '\\"')
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t")
        .replace("$", "\\$")
    )
    return f'"{escaped}"'


def kotlin_list(values: Iterable[str]) -> str:
    items = ", ".join(kotlin_string(value) for value in values)
    return f"listOf({items})" if items else "emptyList()"


def android_string(value: str) -> str:
    escaped = (
        value.replace("\\", "\\\\")
        .replace('"', '\\"')
        .replace("'", "\\'")
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\n", "\\n")
        .replace("\r", "")
        .replace("\t", "\\t")
        .replace("%", "%%")
    )
    if escaped.startswith("@"):
        escaped = "\\" + escaped
    return escaped


def write_text(path: Path, content: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(content, encoding="utf-8")


def add_string(strings: Dict[str, Dict[str, str]], key: str, values: Dict[str, str]) -> None:
    for language in LANGUAGES:
        value = values.get(language, "")
        if key in strings[language] and strings[language][key] != value:
            raise ValueError(f"Conflicting value for key {key} in {language}")
        strings[language][key] = value


def theme_id_of(chapter_id: str) -> str:
    return ".".join(chapter_id.split(".")[:2])


def question_lines(question: Dict[str, Any], theme_id: str) -> List[str]:
    question_id = question["id"]
    base = f"question_{normalize(question_id)}"
    chapter_id = question.get("categoryId") or question.get("chapterId") or ""
    options = question.get("options", [])
    option_keys = [f"{base}_option_{index}" for index in range(1, len(options) + 1)]
    answer_keys: List[str] = []
    for index, value in enumerate(question.get("correctAnswers", []), 1):
        if value in options:
            answer_keys.append(option_keys[options.index(value)])
        else:
            answer_keys.append(f"{base}_answer_{index}")
    answer_type = "Input" if any(value not in options for value in question.get("correctAnswers", [])) else "Options"
    image = question.get("image")
    return [
        "    Question(",
        f"        id = {kotlin_string(question_id)},",
        f"        themeId = {kotlin_string(theme_id)},",
        f"        chapterId = {kotlin_string(chapter_id)},",
        f"        part1 = {'true' if question.get('part1') else 'false'},",
        f"        licenses = {kotlin_list(question.get('licenses', []))},",
        f"        points = {int(question.get('points', 0) or 0)},",
        f"        textKey = {kotlin_string(f'{base}_text')},",
        f"        optionKeys = {kotlin_list(option_keys)},",
        f"        answerKeys = {kotlin_list(answer_keys)},",
        f"        answerType = AnswerType.{answer_type},",
        f"        explanationKey = {kotlin_string(f'{base}_explanation')},",
        f"        image = {kotlin_string(image) if image else 'null'},",
        f"        imageUrls = {kotlin_list(question.get('imageUrls', []))},",
        f"        videoUrls = {kotlin_list(question.get('videoUrls', []))},",
        "    ),",
    ]


def write_chapter(output_dir: Path, chapter_id: str, records: List[Dict[str, Any]]) -> str:
    variable = f"chapter_{normalize(chapter_id)}Questions"
    lines = [
        "package com.drivingtheory.generated",
        "",
        "import com.drivingtheory.model.AnswerType",
        "import com.drivingtheory.model.Question",
        "",
        f"val {variable}: List<Question> = listOf(",
    ]
    theme_id = theme_id_of(chapter_id)
    for question in records:
        lines.extend(question_lines(question, theme_id))
    lines.append(")")
    write_text(output_dir / f"{variable.lower()}.kt", "\n".join(lines) + "\n")
    return variable


def write_catalog(output_dir: Path, manifest: Dict[str, Any], variables: List[str], license_classes: set[str]) -> None:
    lines = [
        "package com.drivingtheory.generated",
        "",
        "import com.drivingtheory.model.Chapter",
        "import com.drivingtheory.model.Question",
        "import com.drivingtheory.model.Theme",
        "",
        "val generatedThemes: List<Theme> = listOf(",
    ]
    for theme in manifest["themes"]:
        theme_key = f"theme_{normalize(theme['id'])}_text"
        lines.extend([
            "    Theme(",
            f"        id = {kotlin_string(theme['id'])},",
            f"        nameKey = {kotlin_string(theme_key)},",
            "        chapters = listOf(",
        ])
        for chapter in theme["chapters"]:
            chapter_key = f"chapter_{normalize(chapter['chapterId'])}_text"
            lines.extend([
                "            Chapter(",
                f"                id = {kotlin_string(chapter['chapterId'])},",
                f"                nameKey = {kotlin_string(chapter_key)},",
                f"                path = {kotlin_string(chapter['path'])},",
                f"                questionCount = {chapter['questionCount']},",
                f"                imageCount = {chapter['imageCount']},",
                f"                videoCount = {chapter['videoCount']},",
                f"                checksum = {kotlin_string(chapter['sha256'])},",
                "            ),",
            ])
        lines.extend(["        ),", "    ),"])
    lines.extend([")", "", "val generatedQuestions: List<Question> = listOf("])
    lines.extend(f"    {variable}," for variable in variables)
    lines.append(").flatten()")
    lines.extend(["", f"val generatedLicenseClasses: List<String> = {kotlin_list(sorted(license_classes))}"])
    write_text(output_dir / "GeneratedCatalog.kt", "\n".join(lines) + "\n")


def write_android_resources(android_res: Path, strings: Dict[str, Dict[str, str]]) -> None:
    for language in LANGUAGES:
        lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
        for key in sorted(strings[language]):
            lines.append(f'    <string name="{key}">"{android_string(strings[language][key])}"</string>')
        lines.append("</resources>")
        write_text(android_res / ANDROID_DIRS[language] / "strings.xml", "\n".join(lines) + "\n")


def generate(manifest_path: Path, output_dir: Path, android_res: Path) -> Dict[str, Any]:
    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    data_dir = manifest_path.parent
    strings: Dict[str, Dict[str, str]] = {language: {} for language in LANGUAGES}
    variables: List[str] = []
    license_classes: set[str] = set()
    question_count = 0

    for theme in manifest["themes"]:
        theme_key = f"theme_{normalize(theme['id'])}_text"
        add_string(strings, theme_key, {
            "en": theme.get("name", ""),
            "de": theme.get("name_de", ""),
            "ar": theme.get("name_ar", ""),
        })
        for chapter in theme["chapters"]:
            chapter_id = chapter["chapterId"]
            chapter_key = f"chapter_{normalize(chapter_id)}_text"
            add_string(strings, chapter_key, {
                "en": chapter.get("chapterName", ""),
                "de": chapter.get("chapterName_de", ""),
                "ar": chapter.get("chapterName_ar", ""),
            })
            records = json.loads((data_dir / chapter["path"]).read_text(encoding="utf-8"))
            variables.append(write_chapter(output_dir, chapter_id, records))
            question_count += len(records)

            for question in records:
                license_classes.update(question.get("licenses", []))
                base = f"question_{normalize(question['id'])}"
                localized = {
                    language: {
                        f"{base}_text": question.get(f"text{SUFFIXES[language]}", ""),
                        **{
                            f"{base}_option_{index}": value
                            for index, value in enumerate(question.get(f"options{SUFFIXES[language]}", []), 1)
                        },
                        **{
                            f"{base}_answer_{index}": value
                            for index, value in enumerate(question.get(f"correctAnswers{SUFFIXES[language]}", []), 1)
                        },
                        f"{base}_explanation": question.get(f"explanation{SUFFIXES[language]}", ""),
                    }
                    for language in LANGUAGES
                }
                for key in localized["en"]:
                    add_string(strings, key, {language: localized[language].get(key, "") for language in LANGUAGES})

    write_catalog(output_dir, manifest, variables, license_classes)
    write_android_resources(android_res, strings)
    return {
        "themes": len(manifest["themes"]),
        "chapters": len(variables),
        "questions": question_count,
        "licenseClasses": len(license_classes),
        "strings": {language: len(strings[language]) for language in LANGUAGES},
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate Kotlin data and Android strings from the question bundle")
    parser.add_argument("--manifest", type=Path, default=ROOT / "data" / "questions" / "manifest.json")
    parser.add_argument("--output", type=Path, required=True)
    parser.add_argument("--android-res", type=Path, required=True)
    args = parser.parse_args()

    summary = generate(args.manifest.resolve(), args.output.resolve(), args.android_res.resolve())
    print(f"generated {summary['questions']} questions, {summary['chapters']} chapters, {summary['themes']} themes")
    print(f"android strings: {summary['strings']}")


if __name__ == "__main__":
    main()
