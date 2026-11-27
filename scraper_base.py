from __future__ import annotations

import json
import os
import re
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from dataclasses import dataclass
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple
from urllib.parse import urljoin, urlparse

import pandas as pd
import requests
from bs4 import BeautifulSoup

HEADERS = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36"}


def in_class(item: Dict[str, Any], license_class: str) -> bool:
    return item["question_id"].startswith("1.") or license_class in item.get("licenses", [])


@dataclass(frozen=True)
class MarkdownLabels:
    title: str
    question: str
    points: str
    licenses: str
    options: str
    correct: str
    explanation: str
    image: str
    video: str


@dataclass(frozen=True)
class ScraperConfig:
    language: str
    catalog_path: str
    output_suffix: str
    chapter_pattern: str
    question_pattern: str
    question_prefix: str
    point_markers: Tuple[str, ...]
    markdown: MarkdownLabels
    start_message: str
    delay: float = 0.5
    workers: int = 1
    name_classes: Tuple[str, ...] = ("name",)
    number_prefix: str = ""
    strip_chapter_number: bool = False
    chapter_parent_fallback: bool = False
    skip_english_links: bool = False
    force_utf8: bool = False
    fetch_timeout: Optional[int] = None
    reuse_media: bool = True
    parallel_details: bool = False
    sort_by_id: bool = False
    class_b_from_german: bool = False


CONFIGS: Dict[str, ScraperConfig] = {
    "en": ScraperConfig(
        language="en",
        catalog_path="/fragenkatalog/en",
        output_suffix="",
        chapter_pattern=r"/fragenkatalog/en/[\d\.]+-[^/]+/[\d\.]+-[^/]+$",
        question_pattern=r"/fragenkatalog/en/[^/]+/[^/]+/[\d\.]+-\d+(?:-[A-Z])?$",
        question_prefix="Question:",
        point_markers=("Points", "Point"),
        markdown=MarkdownLabels(
            title="Driving Theory Questions",
            question="Question",
            points="Points",
            licenses="Licenses",
            options="Options",
            correct="Correct Answer(s)",
            explanation="Explanation",
            image="Question Image",
            video="Video",
        ),
        start_message="Starting scraper...",
        delay=0.5,
        reuse_media=False,
    ),
    "de": ScraperConfig(
        language="de",
        catalog_path="/fragenkatalog",
        output_suffix="_de",
        chapter_pattern=r"/fragenkatalog/[\d\.]+-[^/]+/[\d\.]+-[^/]+$",
        question_pattern=r"/fragenkatalog/[^/]+/[^/]+/[\d\.]+-\d+(?:-[A-Z])?$",
        question_prefix="Frage:",
        point_markers=("Punkte", "Punkt"),
        markdown=MarkdownLabels(
            title="Fahrschule Theoriefragen (Deutsch)",
            question="Frage",
            points="Punkte",
            licenses="Klassen",
            options="Optionen",
            correct="Richtige Antwort(en)",
            explanation="Erklärung",
            image="Question Image",
            video="Video",
        ),
        start_message="Starting German scraper...",
        delay=0.5,
        number_prefix="Kapitel ",
        skip_english_links=True,
    ),
    "ar": ScraperConfig(
        language="ar",
        catalog_path="/fragenkatalog/ar",
        output_suffix="_ar",
        chapter_pattern=r"/fragenkatalog/ar/[\d\.]+-[^/]+/[\d\.]+-[^/]+$",
        question_pattern=r"/fragenkatalog/ar/[^/]+/[^/]+/[\d\.]+-\d+(?:-[A-Z])?$",
        question_prefix="سؤال:",
        point_markers=("نقاط", "نقطة"),
        markdown=MarkdownLabels(
            title="أسئلة نظرية القيادة (العربية)",
            question="السؤال",
            points="النقاط",
            licenses="الفئات",
            options="الخيارات",
            correct="الإجابة/الإجابات الصحيحة",
            explanation="الشرح",
            image="صورة السؤال",
            video="فيديو",
        ),
        start_message="Starting Arabic scraper...",
        delay=0.05,
        workers=12,
        name_classes=("title", "name"),
        number_prefix="الفصل",
        strip_chapter_number=True,
        chapter_parent_fallback=True,
        force_utf8=True,
        fetch_timeout=30,
        parallel_details=True,
        sort_by_id=True,
        class_b_from_german=True,
    ),
}


class DrivingTheoryScraper:
    def __init__(self, config: ScraperConfig, base_url: str = "https://www.clickclickdrive.de"):
        self.config = config
        self.base_url = base_url
        self.catalog_url = f"{base_url}{config.catalog_path}"
        self._session = requests.Session()
        self._session.headers.update(HEADERS)
        self._local = threading.local()
        self.delay = config.delay
        self.workers = config.workers
        self.images_dir = Path("images")
        self.images_dir.mkdir(exist_ok=True)
        self.videos_dir = Path("videos")
        self.videos_dir.mkdir(exist_ok=True)
        self.data: List[Dict[str, Any]] = []

    @property
    def session(self) -> requests.Session:
        if self.config.parallel_details:
            if not hasattr(self._local, "session"):
                session = requests.Session()
                session.headers.update(HEADERS)
                self._local.session = session
            return self._local.session
        return self._session

    def fetch_page(self, url: str) -> Optional[BeautifulSoup]:
        try:
            if self.config.fetch_timeout:
                response = self.session.get(url, timeout=self.config.fetch_timeout)
            else:
                response = self.session.get(url)
            response.raise_for_status()
            if self.config.force_utf8:
                response.encoding = "utf-8"
            time.sleep(self.delay)
            if self.config.force_utf8:
                return BeautifulSoup(response.text, "lxml")
            return BeautifulSoup(response.content, "lxml")
        except Exception as e:
            print(f"Error fetching {url}: {e}")
            return None

    def download_image(self, image_url: str, question_id: str) -> Optional[str]:
        try:
            ext = os.path.splitext(urlparse(image_url).path)[1] or ".png"
            filename = f"{question_id.replace('.', '_')}{ext}"
            filepath = self.images_dir / filename
            if self.config.reuse_media and filepath.exists():
                return str(filepath)
            response = self.session.get(image_url)
            response.raise_for_status()
            with open(filepath, "wb") as f:
                f.write(response.content)
            return str(filepath)
        except Exception as e:
            print(f"Error downloading image {image_url}: {e}")
            return None

    def download_video(self, video_url: str, question_id: str) -> Optional[str]:
        try:
            ext = os.path.splitext(urlparse(video_url).path)[1] or ".mp4"
            filename = f"{question_id.replace('.', '_')}{ext}"
            filepath = self.videos_dir / filename
            if self.config.reuse_media and filepath.exists():
                return str(filepath)
            response = self.session.get(video_url, stream=True)
            response.raise_for_status()
            with open(filepath, "wb") as f:
                for chunk in response.iter_content(chunk_size=8192):
                    if chunk:
                        f.write(chunk)
            return str(filepath)
        except Exception as e:
            print(f"Error downloading video {video_url}: {e}")
            return None

    def find_name(self, element: Any) -> Any:
        for class_name in self.config.name_classes:
            name = element.find("span", class_=class_name)
            if name:
                return name
        return None

    def scrape_themes(self) -> List[Dict[str, str]]:
        soup = self.fetch_page(self.catalog_url)
        if not soup:
            return []

        themes = []
        for div in soup.find_all("div", class_="theoryWorld"):
            link = div.find("a")
            if not link or not link.get("href"):
                continue
            theme_url = link.get("href")
            number_span = div.find("span", class_="number")
            name_span = self.find_name(div)
            if name_span:
                theme_name = name_span.text.strip()
            else:
                url_name = theme_url.split("/")[-1]
                theme_name = re.sub(r"^[\d\.]+-", "", url_name).replace("-", " ").title()
            theme_data = {
                "url": urljoin(self.base_url, theme_url),
                "number": number_span.text.strip() if number_span else "",
                "name": theme_name,
            }
            themes.append(theme_data)
            print(f"Found theme: {theme_data['number']} - {theme_data['name']}")
        return themes

    def scrape_chapters(self, theme_url: str) -> List[Dict[str, str]]:
        soup = self.fetch_page(theme_url)
        if not soup:
            return []

        chapters = []
        links = soup.find_all("a", href=re.compile(self.config.chapter_pattern))
        for link in links:
            chapter_url = link.get("href")
            if not chapter_url:
                continue
            if self.config.skip_english_links and "/en/" in chapter_url:
                continue
            parent_div = link.find_parent("div", class_="theoryWorld")
            if parent_div:
                number_span = parent_div.find("span", class_="number")
                name_span = self.find_name(parent_div)
            elif self.config.chapter_parent_fallback:
                parent_div = link
                number_span = parent_div.find("span", class_="number")
                name_span = self.find_name(parent_div)
            else:
                number_span = link.find("span", class_="number")
                name_span = self.find_name(link)

            if number_span:
                chapter_number = number_span.text.strip()
                if self.config.number_prefix:
                    chapter_number = chapter_number.replace(self.config.number_prefix, "")
                    if self.config.strip_chapter_number:
                        chapter_number = chapter_number.strip()
            else:
                match = re.search(r"/([\d\.]+)-", chapter_url.split("/")[-1])
                chapter_number = match.group(1) if match else ""

            url_name = chapter_url.split("/")[-1]
            clean_name = re.sub(r"^[\d\.]+-", "", url_name).replace("-", " ").title()
            chapter_name = name_span.text.strip() if name_span else clean_name
            chapter_data = {
                "url": urljoin(self.base_url, chapter_url),
                "number": chapter_number,
                "name": chapter_name,
            }
            chapters.append(chapter_data)
            print(f"  Found chapter: {chapter_data['number']} - {chapter_data['name']}")
        return chapters

    def scrape_questions(self, chapter_url: str) -> List[Dict[str, str]]:
        soup = self.fetch_page(chapter_url)
        if not soup:
            return []

        questions = []
        links = soup.find_all("a", href=re.compile(self.config.question_pattern))
        for link in links:
            question_url = link.get("href")
            if not question_url:
                continue
            if self.config.skip_english_links and "/en/" in question_url:
                continue
            question_id = question_url.split("/")[-1]
            questions.append({"url": urljoin(self.base_url, question_url), "id": question_id})
            print(f"    Found question: {question_id}")
        return questions

    def scrape_question_details(self, question_url: str, theme: Dict, chapter: Dict, question_id: str) -> Optional[Dict]:
        soup = self.fetch_page(question_url)
        if not soup:
            return None

        try:
            question_number = ""
            points = ""
            for info in soup.find_all("h1", class_="questionInfo"):
                text = info.text.strip()
                if text.startswith(self.config.question_prefix):
                    question_number = text.replace(self.config.question_prefix, "").strip()
                elif any(marker in text for marker in self.config.point_markers):
                    points = text

            if not question_number:
                question_number = question_id

            licenses_span = soup.find("span", class_="infoTagValue")
            licenses = [line.strip() for line in licenses_span.text.splitlines() if line.strip()] if licenses_span else []

            question_title = soup.find("h2", class_="title")
            question_text = question_title.text.strip() if question_title else ""

            options = []
            options_ul = soup.find("div", class_="options")
            if options_ul:
                for li in options_ul.find_all("li"):
                    option_name = li.find("b", class_="optionName")
                    option_text = li.text.strip()
                    if option_name:
                        option_text = option_text.replace(option_name.text, "", 1).strip()
                    options.append({
                        "letter": option_name.text.strip() if option_name else "",
                        "text": option_text,
                    })

            correct_answers = []
            correct_section = soup.find("h3", id="correct")
            if correct_section:
                correct_div = correct_section.find_next("div", class_="options")
                if correct_div:
                    for li in correct_div.find_all("li"):
                        option_name = li.find("b", class_="optionName")
                        option_text = li.text.strip()
                        if option_name:
                            option_text = option_text.replace(option_name.text, "", 1).strip()
                        correct_answers.append({
                            "letter": option_name.text.strip() if option_name else "",
                            "text": option_text,
                        })

            comment_div = soup.find("div", class_="comment")
            comment = comment_div.text.strip() if comment_div else ""

            image_urls: List[str] = []
            local_image_paths: List[str] = []
            video_urls: List[str] = []
            local_video_paths: List[str] = []

            for container in soup.find_all("div", class_=["media", "image"]):
                for img in container.find_all("img"):
                    img_src = img.get("src")
                    if img_src and "storage.googleapis.com" in img_src and img_src not in image_urls:
                        image_urls.append(img_src)
                for video in container.find_all("video"):
                    video_src = video.get("src")
                    if video_src and video_src not in video_urls:
                        video_urls.append(video_src)
                    for source in video.find_all("source"):
                        source_src = source.get("src")
                        if source_src and source_src not in video_urls:
                            video_urls.append(source_src)
                    poster = video.get("poster")
                    if poster and "storage.googleapis.com" in poster and poster not in image_urls:
                        image_urls.append(poster)

            for img in soup.find_all("img"):
                img_src = img.get("src")
                if img_src and "storage.googleapis.com" in img_src and img_src not in image_urls:
                    parent_classes: List[str] = []
                    for parent in img.parents:
                        if parent.get("class"):
                            parent_classes.extend(parent.get("class"))
                    if not any(cls in str(parent_classes) for cls in ["breadcrumb", "menu", "nav", "header", "footer"]):
                        image_urls.append(img_src)

            for video in soup.find_all("video"):
                video_src = video.get("src")
                if video_src and video_src not in video_urls:
                    video_urls.append(video_src)
                for source in video.find_all("source"):
                    source_src = source.get("src")
                    if source_src and source_src not in video_urls:
                        video_urls.append(source_src)

            for elem in soup.find_all(attrs={"data-video-src": True}):
                video_src = elem.get("data-video-src")
                if video_src and video_src not in video_urls:
                    video_urls.append(video_src)

            for script in soup.find_all("script"):
                if script.string:
                    for match in re.findall(r"[\"'](https?://[^\"']*\.mp4[^\"']*)[\"']", script.string):
                        if match not in video_urls:
                            video_urls.append(match)

            for img_url in image_urls:
                local_path = self.download_image(img_url, question_id)
                if local_path:
                    local_image_paths.append(local_path)

            for video_url in video_urls:
                if not video_url.startswith("http"):
                    video_url = urljoin(self.base_url, video_url)
                local_path = self.download_video(video_url, question_id)
                if local_path:
                    local_video_paths.append(local_path)

            return {
                "theme_number": theme["number"],
                "theme_name": theme["name"],
                "chapter_number": chapter["number"],
                "chapter_name": chapter["name"],
                "question_id": question_id,
                "question_number": question_number.replace(f"{self.config.question_prefix} ", ""),
                "points": points,
                "licenses": licenses,
                "question_text": question_text,
                "options": options,
                "correct_answers": correct_answers,
                "comment": comment,
                "image_urls": image_urls,
                "local_image_paths": local_image_paths,
                "video_urls": video_urls,
                "local_video_paths": local_video_paths,
                "url": question_url,
            }
        except Exception as e:
            print(f"Error parsing question {question_url}: {e}")
            return None

    def scrape_all(self) -> None:
        print(self.config.start_message)
        themes = self.scrape_themes()

        if self.config.parallel_details:
            tasks = []
            for theme in themes:
                print(f"\nProcessing theme: {theme['number']} - {theme['name']}")
                for chapter in self.scrape_chapters(theme["url"]):
                    print(f"\n  Processing chapter: {chapter['number']} - {chapter['name']}")
                    for question in self.scrape_questions(chapter["url"]):
                        tasks.append((question, theme, chapter))
            print(f"\nFetching {len(tasks)} questions with {self.workers} workers...")
            with ThreadPoolExecutor(max_workers=self.workers) as executor:
                futures = {
                    executor.submit(self.scrape_question_details, q["url"], theme, chapter, q["id"]): q["id"]
                    for q, theme, chapter in tasks
                }
                for future in as_completed(futures):
                    question_data = future.result()
                    if question_data:
                        self.data.append(question_data)
                    if len(self.data) % 100 == 0:
                        print(f"  Scraped {len(self.data)} questions...", flush=True)
        else:
            for theme in themes:
                print(f"\nProcessing theme: {theme['number']} - {theme['name']}")
                for chapter in self.scrape_chapters(theme["url"]):
                    print(f"\n  Processing chapter: {chapter['number']} - {chapter['name']}")
                    for question in self.scrape_questions(chapter["url"]):
                        print(f"    Processing question: {question['id']}")
                        question_data = self.scrape_question_details(
                            question["url"], theme, chapter, question["id"]
                        )
                        if question_data:
                            self.data.append(question_data)

        if self.config.sort_by_id:
            self.data.sort(key=lambda item: item["question_id"])
        print(f"\nScraping complete! Total questions: {len(self.data)}")

    def export_json(self, filename: str) -> None:
        with open(filename, "w", encoding="utf-8") as f:
            json.dump(self.data, f, indent=2, ensure_ascii=False)
        print(f"Exported to {filename}")

    def export_csv(self, filename: str) -> None:
        if not self.data:
            return
        flattened_data = []
        for item in self.data:
            flattened_data.append({
                "theme_number": item["theme_number"],
                "theme_name": item["theme_name"],
                "chapter_number": item["chapter_number"],
                "chapter_name": item["chapter_name"],
                "question_id": item["question_id"],
                "question_number": item["question_number"],
                "points": item["points"],
                "licenses": "; ".join(item.get("licenses", [])),
                "question_text": item["question_text"],
                "options": "; ".join([f"{opt['letter']} {opt['text']}" for opt in item["options"]]),
                "correct_answers": "; ".join([f"{ans['letter']} {ans['text']}" for ans in item["correct_answers"]]),
                "comment": item["comment"],
                "image_paths": "; ".join(item["local_image_paths"]),
                "video_paths": "; ".join(item.get("local_video_paths", [])),
                "url": item["url"],
            })
        pd.DataFrame(flattened_data).to_csv(filename, index=False, encoding="utf-8")
        print(f"Exported to {filename}")

    def export_markdown(self, filename: str) -> None:
        labels = self.config.markdown
        with open(filename, "w", encoding="utf-8") as f:
            f.write(f"# {labels.title}\n\n")
            current_theme = None
            current_chapter = None
            for item in self.data:
                if current_theme != item["theme_number"]:
                    current_theme = item["theme_number"]
                    f.write(f"\n## {item['theme_number']} {item['theme_name']}\n\n")
                if current_chapter != item["chapter_number"]:
                    current_chapter = item["chapter_number"]
                    f.write(f"\n### {item['chapter_number']} {item['chapter_name']}\n\n")
                f.write(f"\n#### {labels.question} {item['question_number']}\n\n")
                f.write(f"**{labels.points}:** {item['points']}\n\n")
                f.write(f"**{labels.licenses}:** {', '.join(item.get('licenses', []))}\n\n")
                f.write(f"**{item['question_text']}**\n\n")
                for img_path in item["local_image_paths"]:
                    f.write(f"![{labels.image}]({img_path})\n\n")
                for video_path in item.get("local_video_paths", []):
                    f.write(f"[{labels.video}: {video_path}]({video_path})\n\n")
                f.write(f"**{labels.options}:**\n")
                for option in item["options"]:
                    f.write(f"- {option['letter']} {option['text']}\n")
                f.write("\n")
                f.write(f"**{labels.correct}:**\n")
                for answer in item["correct_answers"]:
                    f.write(f"- {answer['letter']} {answer['text']}\n")
                f.write("\n")
                if item["comment"]:
                    f.write(f"**{labels.explanation}:**\n")
                    f.write(f"{item['comment']}\n\n")
                f.write("---\n")
        print(f"Exported to {filename}")

    def export_all(self, class_b: bool = False) -> None:
        suffix = self.config.output_suffix + ("_b" if class_b else "")
        self.export_json(f"driving_theory_questions{suffix}.json")
        self.export_csv(f"driving_theory_questions{suffix}.csv")
        self.export_markdown(f"driving_theory_questions{suffix}.md")


def class_b_ids() -> set:
    with open("driving_theory_questions_de.json", "r", encoding="utf-8") as f:
        german = json.load(f)
    return {item["question_id"] for item in german if in_class(item, "B")}


def run_scraper(config: ScraperConfig, scraper_class: type = DrivingTheoryScraper) -> None:
    scraper = scraper_class(config)
    scraper.scrape_all()
    scraper.export_all()
    if config.class_b_from_german:
        b_ids = class_b_ids()
        scraper.data = [item for item in scraper.data if item["question_id"] in b_ids]
    else:
        scraper.data = [item for item in scraper.data if in_class(item, "B")]
    scraper.export_all(class_b=True)
    print("\nAll done!")
