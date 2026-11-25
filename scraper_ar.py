#!/usr/bin/env python3
"""Driving Theory Questions Scraper for clickclickdrive.de (Arabic Version)"""

import json
import csv
import os
import re
import threading
import time
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path
from typing import Dict, List, Optional, Any
from urllib.parse import urljoin, urlparse

import requests
from bs4 import BeautifulSoup
import pandas as pd


def in_class(item: Dict, license_class: str) -> bool:
    """True if the question belongs to the pool of the given licence class, e.g. 'B'"""
    return item['question_id'].startswith('1.') or license_class in item.get('licenses', [])


class DrivingTheoryScraperAR:
    def __init__(self, base_url: str = "https://www.clickclickdrive.de", delay: float = 0.05, workers: int = 12):
        self.base_url = base_url
        self.catalog_url = f"{base_url}/fragenkatalog/ar"
        self._local = threading.local()
        self.delay = delay
        self.workers = workers
        self.images_dir = Path("images")
        self.images_dir.mkdir(exist_ok=True)
        self.videos_dir = Path("videos")
        self.videos_dir.mkdir(exist_ok=True)
        self.data = []

    @property
    def session(self) -> requests.Session:
        """Per-thread session for concurrent scraping"""
        if not hasattr(self._local, 'session'):
            session = requests.Session()
            session.headers.update({
                'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36'
            })
            self._local.session = session
        return self._local.session

    def fetch_page(self, url: str) -> Optional[BeautifulSoup]:
        """Fetch a page and return BeautifulSoup object"""
        try:
            response = self.session.get(url, timeout=30)
            response.raise_for_status()
            response.encoding = 'utf-8'
            time.sleep(self.delay)
            return BeautifulSoup(response.text, 'lxml')
        except Exception as e:
            print(f"Error fetching {url}: {e}")
            return None

    def download_image(self, image_url: str, question_id: str) -> Optional[str]:
        """Download image and return local path"""
        try:
            ext = os.path.splitext(urlparse(image_url).path)[1] or '.png'
            filename = f"{question_id.replace('.', '_')}{ext}"
            filepath = self.images_dir / filename

            if filepath.exists():
                return str(filepath)

            response = self.session.get(image_url)
            response.raise_for_status()
            with open(filepath, 'wb') as f:
                f.write(response.content)
            return str(filepath)
        except Exception as e:
            print(f"Error downloading image {image_url}: {e}")
            return None

    def download_video(self, video_url: str, question_id: str) -> Optional[str]:
        """Download video and return local path"""
        try:
            ext = os.path.splitext(urlparse(video_url).path)[1] or '.mp4'
            filename = f"{question_id.replace('.', '_')}{ext}"
            filepath = self.videos_dir / filename

            if filepath.exists():
                return str(filepath)

            response = self.session.get(video_url, stream=True)
            response.raise_for_status()
            with open(filepath, 'wb') as f:
                for chunk in response.iter_content(chunk_size=8192):
                    if chunk:
                        f.write(chunk)
            return str(filepath)
        except Exception as e:
            print(f"Error downloading video {video_url}: {e}")
            return None

    def scrape_themes(self) -> List[Dict[str, str]]:
        """Scrape all themes from the Arabic index page"""
        soup = self.fetch_page(self.catalog_url)
        if not soup:
            return []

        themes = []
        for div in soup.find_all('div', class_='theoryWorld'):
            link = div.find('a')
            if not link or not link.get('href'):
                continue
            number_span = div.find('span', class_='number')
            name_span = div.find('span', class_='title') or div.find('span', class_='name')
            theme_url = link.get('href')
            theme_name = name_span.text.strip() if name_span else re.sub(
                r'^[\d\.]+-', '', theme_url.split('/')[-1]
            ).replace('-', ' ').title()
            theme_data = {
                'url': urljoin(self.base_url, theme_url),
                'number': number_span.text.strip() if number_span else '',
                'name': theme_name
            }
            themes.append(theme_data)
            print(f"Found theme: {theme_data['number']} - {theme_data['name']}")
        return themes

    def scrape_chapters(self, theme_url: str) -> List[Dict[str, str]]:
        """Scrape all chapters from a theme page"""
        soup = self.fetch_page(theme_url)
        if not soup:
            return []

        chapters = []
        links = soup.find_all('a', href=re.compile(r'/fragenkatalog/ar/[\d\.]+-[^/]+/[\d\.]+-[^/]+$'))
        for link in links:
            chapter_url = link.get('href')
            if not chapter_url:
                continue
            parent_div = link.find_parent('div', class_='theoryWorld') or link
            number_span = parent_div.find('span', class_='number')
            name_span = parent_div.find('span', class_='title') or parent_div.find('span', class_='name')

            if number_span:
                chapter_number = number_span.text.strip().replace('الفصل', '').strip()
            else:
                match = re.search(r'/([\d\.]+)-', chapter_url.split('/')[-1])
                chapter_number = match.group(1) if match else ''

            url_name = chapter_url.split('/')[-1]
            clean_name = re.sub(r'^[\d\.]+-', '', url_name).replace('-', ' ').title()
            chapter_name = name_span.text.strip() if name_span else clean_name
            chapter_data = {
                'url': urljoin(self.base_url, chapter_url),
                'number': chapter_number,
                'name': chapter_name
            }
            chapters.append(chapter_data)
            print(f"  Found chapter: {chapter_data['number']} - {chapter_data['name']}")
        return chapters

    def scrape_questions(self, chapter_url: str) -> List[Dict[str, str]]:
        """Scrape all question links from a chapter page"""
        soup = self.fetch_page(chapter_url)
        if not soup:
            return []

        questions = []
        links = soup.find_all('a', href=re.compile(
            r'/fragenkatalog/ar/[^/]+/[^/]+/[\d\.]+-\d+(?:-[A-Z])?$'
        ))
        for link in links:
            question_url = link.get('href')
            if question_url:
                question_id = question_url.split('/')[-1]
                questions.append({
                    'url': urljoin(self.base_url, question_url),
                    'id': question_id
                })
                print(f"    Found question: {question_id}")
        return questions

    def scrape_question_details(self, question_url: str, theme: Dict, chapter: Dict, question_id: str) -> Optional[Dict]:
        """Scrape details from a specific question page"""
        soup = self.fetch_page(question_url)
        if not soup:
            return None

        try:
            question_number = ''
            points = ''
            for info in soup.find_all('h1', class_='questionInfo'):
                text = info.text.strip()
                if text.startswith('سؤال:'):
                    question_number = text.replace('سؤال:', '').strip()
                elif 'نقاط' in text or 'نقطة' in text:
                    points = text

            if not question_number:
                question_number = question_id

            licenses_span = soup.find('span', class_='infoTagValue')
            licenses = [line.strip() for line in licenses_span.text.splitlines() if line.strip()] if licenses_span else []

            question_title = soup.find('h2', class_='title')
            question_text = question_title.text.strip() if question_title else ""

            options = []
            options_div = soup.find('div', class_='options')
            if options_div:
                for li in options_div.find_all('li'):
                    option_name = li.find('b', class_='optionName')
                    option_text = li.text.strip()
                    if option_name:
                        option_text = option_text.replace(option_name.text, '', 1).strip()
                    options.append({
                        'letter': option_name.text.strip() if option_name else "",
                        'text': option_text
                    })

            correct_answers = []
            correct_section = soup.find('h3', id='correct')
            if correct_section:
                correct_div = correct_section.find_next('div', class_='options')
                if correct_div:
                    for li in correct_div.find_all('li'):
                        option_name = li.find('b', class_='optionName')
                        option_text = li.text.strip()
                        if option_name:
                            option_text = option_text.replace(option_name.text, '', 1).strip()
                        correct_answers.append({
                            'letter': option_name.text.strip() if option_name else "",
                            'text': option_text
                        })

            comment = ""
            comment_div = soup.find('div', class_='comment')
            if comment_div:
                comment = comment_div.text.strip()

            image_urls = []
            local_image_paths = []
            video_urls = []
            local_video_paths = []

            media_containers = soup.find_all('div', class_=['media', 'image'])
            for container in media_containers:
                for img in container.find_all('img'):
                    img_src = img.get('src')
                    if img_src and 'storage.googleapis.com' in img_src and img_src not in image_urls:
                        image_urls.append(img_src)
                for video in container.find_all('video'):
                    video_src = video.get('src')
                    if video_src and video_src not in video_urls:
                        video_urls.append(video_src)
                    for source in video.find_all('source'):
                        source_src = source.get('src')
                        if source_src and source_src not in video_urls:
                            video_urls.append(source_src)
                    poster = video.get('poster')
                    if poster and 'storage.googleapis.com' in poster and poster not in image_urls:
                        image_urls.append(poster)

            for img in soup.find_all('img'):
                img_src = img.get('src')
                if img_src and 'storage.googleapis.com' in img_src and img_src not in image_urls:
                    parent_classes = []
                    for parent in img.parents:
                        if parent.get('class'):
                            parent_classes.extend(parent.get('class'))
                    if not any(cls in str(parent_classes) for cls in ['breadcrumb', 'menu', 'nav', 'header', 'footer']):
                        image_urls.append(img_src)

            for video in soup.find_all('video'):
                video_src = video.get('src')
                if video_src and video_src not in video_urls:
                    video_urls.append(video_src)
                for source in video.find_all('source'):
                    source_src = source.get('src')
                    if source_src and source_src not in video_urls:
                        video_urls.append(source_src)

            for elem in soup.find_all(attrs={'data-video-src': True}):
                video_src = elem.get('data-video-src')
                if video_src and video_src not in video_urls:
                    video_urls.append(video_src)

            for script in soup.find_all('script'):
                if script.string:
                    for match in re.findall(r'["\'](https?://[^"\']*\.mp4[^"\']*)["\']', script.string):
                        if match not in video_urls:
                            video_urls.append(match)

            for img_url in image_urls:
                local_path = self.download_image(img_url, question_id)
                if local_path:
                    local_image_paths.append(local_path)

            for video_url in video_urls:
                if not video_url.startswith('http'):
                    video_url = urljoin(self.base_url, video_url)
                local_path = self.download_video(video_url, question_id)
                if local_path:
                    local_video_paths.append(local_path)

            return {
                'theme_number': theme['number'],
                'theme_name': theme['name'],
                'chapter_number': chapter['number'],
                'chapter_name': chapter['name'],
                'question_id': question_id,
                'question_number': question_number.replace('سؤال: ', ''),
                'points': points,
                'licenses': licenses,
                'question_text': question_text,
                'options': options,
                'correct_answers': correct_answers,
                'comment': comment,
                'image_urls': image_urls,
                'local_image_paths': local_image_paths,
                'video_urls': video_urls,
                'local_video_paths': local_video_paths,
                'url': question_url
            }
        except Exception as e:
            print(f"Error parsing question {question_url}: {e}")
            return None

    def scrape_all(self):
        """Main scraping function"""
        print("Starting Arabic scraper...")
        themes = self.scrape_themes()

        tasks = []
        for theme in themes:
            print(f"\nProcessing theme: {theme['number']} - {theme['name']}")
            for chapter in self.scrape_chapters(theme['url']):
                print(f"\n  Processing chapter: {chapter['number']} - {chapter['name']}")
                questions = self.scrape_questions(chapter['url'])
                for question in questions:
                    tasks.append((question, theme, chapter))

        print(f"\nFetching {len(tasks)} questions with {self.workers} workers...")
        with ThreadPoolExecutor(max_workers=self.workers) as executor:
            futures = {
                executor.submit(self.scrape_question_details, q['url'], theme, chapter, q['id']): q['id']
                for q, theme, chapter in tasks
            }
            for future in as_completed(futures):
                question_data = future.result()
                if question_data:
                    self.data.append(question_data)
                if len(self.data) % 100 == 0:
                    print(f"  Scraped {len(self.data)} questions...", flush=True)

        self.data.sort(key=lambda item: item['question_id'])
        print(f"\nScraping complete! Total questions: {len(self.data)}")

    def export_json(self, filename: str = "driving_theory_questions_ar.json"):
        """Export data to JSON format"""
        with open(filename, 'w', encoding='utf-8') as f:
            json.dump(self.data, f, indent=2, ensure_ascii=False)
        print(f"Exported to {filename}")

    def export_csv(self, filename: str = "driving_theory_questions_ar.csv"):
        """Export data to CSV format"""
        if not self.data:
            return

        flattened_data = []
        for item in self.data:
            flattened_data.append({
                'theme_number': item['theme_number'],
                'theme_name': item['theme_name'],
                'chapter_number': item['chapter_number'],
                'chapter_name': item['chapter_name'],
                'question_id': item['question_id'],
                'question_number': item['question_number'],
                'points': item['points'],
                'licenses': '; '.join(item.get('licenses', [])),
                'question_text': item['question_text'],
                'options': '; '.join([f"{opt['letter']} {opt['text']}" for opt in item['options']]),
                'correct_answers': '; '.join([f"{ans['letter']} {ans['text']}" for ans in item['correct_answers']]),
                'comment': item['comment'],
                'image_paths': '; '.join(item['local_image_paths']),
                'video_paths': '; '.join(item.get('local_video_paths', [])),
                'url': item['url']
            })

        df = pd.DataFrame(flattened_data)
        df.to_csv(filename, index=False, encoding='utf-8')
        print(f"Exported to {filename}")

    def export_markdown(self, filename: str = "driving_theory_questions_ar.md"):
        """Export data to Markdown format"""
        with open(filename, 'w', encoding='utf-8') as f:
            f.write("# أسئلة نظرية القيادة (العربية)\n\n")

            current_theme = None
            current_chapter = None

            for item in self.data:
                if current_theme != item['theme_number']:
                    current_theme = item['theme_number']
                    f.write(f"\n## {item['theme_number']} {item['theme_name']}\n\n")

                if current_chapter != item['chapter_number']:
                    current_chapter = item['chapter_number']
                    f.write(f"\n### {item['chapter_number']} {item['chapter_name']}\n\n")

                f.write(f"\n#### السؤال {item['question_number']}\n\n")
                f.write(f"**النقاط:** {item['points']}\n\n")
                f.write(f"**الفئات:** {', '.join(item.get('licenses', []))}\n\n")
                f.write(f"**{item['question_text']}**\n\n")

                for img_path in item['local_image_paths']:
                    f.write(f"![صورة السؤال]({img_path})\n\n")

                for video_path in item.get('local_video_paths', []):
                    f.write(f"[فيديو: {video_path}]({video_path})\n\n")

                f.write("**الخيارات:**\n")
                for option in item['options']:
                    f.write(f"- {option['letter']} {option['text']}\n")
                f.write("\n")

                f.write("**الإجابة/الإجابات الصحيحة:**\n")
                for answer in item['correct_answers']:
                    f.write(f"- {answer['letter']} {answer['text']}\n")
                f.write("\n")

                if item['comment']:
                    f.write("**الشرح:**\n")
                    f.write(f"{item['comment']}\n\n")

                f.write("---\n")

        print(f"Exported to {filename}")


def class_b_ids() -> set:
    """Question ids in the class B pool, taken from the German data where licences are labelled 'B'"""
    with open('driving_theory_questions_de.json', 'r', encoding='utf-8') as f:
        german = json.load(f)
    return {item['question_id'] for item in german if in_class(item, 'B')}


def main():
    scraper = DrivingTheoryScraperAR()
    scraper.scrape_all()

    scraper.export_json()
    scraper.export_csv()
    scraper.export_markdown()

    b_ids = class_b_ids()
    scraper.data = [item for item in scraper.data if item['question_id'] in b_ids]
    scraper.export_json("driving_theory_questions_ar_b.json")
    scraper.export_csv("driving_theory_questions_ar_b.csv")
    scraper.export_markdown("driving_theory_questions_ar_b.md")

    print("\nAll done!")


if __name__ == "__main__":
    main()
