# Ghanaian Teachers Lesson Aid

An Android app that helps teachers in Ghana plan lessons, manage their classes and find teaching resources, all in one place and working offline. Built with Kotlin and Jetpack Compose.

[![Get it on Google Play](https://img.shields.io/badge/Google%20Play-Download-3DDC84?logo=google-play&logoColor=white)](https://play.google.com/store/apps/details?id=com.prince.ghanaianteacherslessonaid)

## Features
**Teacher tools**
- **Lesson notes:** write notes (or create one from a source document) and export them
- **Classes and students:** class lists, attendance and student marks, with grading and class-score and exam-score weighting
- **Report cards:** calculate results and generate report-card PDFs
- **Planner:** timetable, diary entries and events with reminders (all-day events remind at 07:00), which survive a phone restart
- **Classroom helpers:** random picker, group maker, and sending groups or text to WhatsApp
- **Study tools:** flashcards, practice questions, and a starter Twi word list
- **Calculators and converters** for everyday school tasks

**Library and reader**
- Browse, search and filter a catalog of teaching resources, with favourites and recents
- Built-in PDF reader with page jump, bookmarks and notes per page, resume where you stopped, print and share

**Your data**
- Back up to a file and restore it, or send the backup by WhatsApp, email or Drive
- Works offline, with AdMob ads (banner, app-open, rewarded and native) shown through Google's consent flow

## How it is built
- **Language and UI:** Kotlin, Jetpack Compose, Material 3, Navigation Compose
- **Storage:** Room database with migrations
- **PDF:** Android `PdfRenderer` with a small wrapper for caching and page rendering
- **Logic layer:** plain-Kotlin grading, report and search logic covered by unit tests
- **Reminders:** alarms that are rescheduled after a reboot
- **Ads:** Google Mobile Ads and the User Messaging Platform

```
app/src/main/java/com/prince/ghanaianteacherslessonaid
├── data/        Room database, repositories, backup manager
├── domain/      models and logic (grading, reports, search, calculators, units)
├── reminders/   scheduling and boot receiver
├── ads/         ad configuration
└── ui/          home, library, reader, browse, study, classroom, teacher tools, settings, theme
```

## Note about resources
The catalog of teaching resources and its files are not part of this repository.

## Build it yourself
1. Open the folder in Android Studio (JDK 17).
2. Let Gradle sync, then run on a device or emulator with Android 7.0 (API 24) or newer.

## Author
**Prince Oppong**, software and web developer and tech educator.
[Portfolio](https://princeoppong.safeoddsfootballtips.com/) · [LinkedIn](https://www.linkedin.com/in/ohenebaoppong/)
