# Cohort Hub Desktop

A Java app for managing the PSe-6 class timetable and deadlines, for **Mac, Windows and Android**. It is the admin side of **[Cohort Hub](https://cohorthub.rachitmudaliar.dev)**, the website my group uses to see today's classes, rooms and upcoming assignments.

The website is for reading. This app is where the data is kept up to date: add or change a class, add a deadline, mark work as submitted, then export everything for the website.

Individual project for **Programming Java**, Kauno kolegija, Software Systems, group PSe-6 (2026).

**[Download for Mac and Windows](https://cohorthub.rachitmudaliar.dev/download/)**

![Today screen](https://github.com/rachitratnammudaliar/cohort-hub-app/releases/latest/download/screenshot-today.png)

## What it does

- **Today**: the classes for any weekday with times, rooms and lecturers, plus every deadline in the next 14 days with the time left
- **Timetable**: all weekly classes in a table with search, add, edit and delete
- **Assignments**: deadlines with filters (still to do, due in 7 days, overdue, submitted), search and "mark submitted"
- **Insights**: class hours per weekday and open assignments per course, drawn with Java 2D
- **Files**: data is stored in two plain CSV files. Bad records are skipped with a clear reason, so one typo does not stop the app
- **Export**: one JSON file for the Cohort Hub website

| Timetable | Assignments |
|---|---|
| ![](https://github.com/rachitratnammudaliar/cohort-hub-app/releases/latest/download/screenshot-timetable.png) | ![](https://github.com/rachitratnammudaliar/cohort-hub-app/releases/latest/download/screenshot-assignments.png) |
| **Insights** | **Edit form** |
| ![](https://github.com/rachitratnammudaliar/cohort-hub-app/releases/latest/download/screenshot-insights.png) | ![](https://github.com/rachitratnammudaliar/cohort-hub-app/releases/latest/download/screenshot-form.png) |

## Install

Download the installer for your computer from **[cohorthub.rachitmudaliar.dev/download](https://cohorthub.rachitmudaliar.dev/download/)** or the [Releases](https://github.com/rachitratnammudaliar/cohort-hub-app/releases) page. Java is included.

The app is not signed with a paid certificate yet, so the first start needs one extra click:
- **Mac:** right-click the app → Open → Open
- **Windows:** "Windows protected your PC" → More info → Run anyway

## Android

The Android app (in `android/`) is written in Java too and reuses the same `model` and `data` classes as the desktop app, copied in at build time; only the screens are Android-specific (Material Design, bottom navigation, Canvas-drawn charts). It works offline and saves every change at once. Android 8.0 or newer.

```sh
cd android && ./gradlew assembleRelease          # needs the Android SDK
cd android && ./gradlew testReleaseUnitTest      # opens every page in Robolectric and saves screenshots
```

## Run from source

You need Java 17 or newer (`java -version`).

```sh
./build.sh run      # build and start
./build.sh test     # run the 30 self-test checks
./build.sh mac      # build a macOS .dmg with Java included (run on a Mac)
```

Or start the built file directly: `java -jar dist/CohortHubDesktop.jar`

On first start outside the project folder, the app creates `~/CohortHubDesktop/data` with the PSe-6 timetable. You can open any other folder with **File → Open data folder**.

## How it is built

Plain Java and Swing, with no external libraries. The look (sidebar, rounded cards, chips, charts, icons) is drawn by hand with Java 2D, and the Fira Sans font is packed inside the app so it looks the same on every system.

```
src/cohorthub/
  Main.java              start-up, finds the data folder
  SelfTest.java          automatic checks for the logic
  model/                 the records
    Exportable           interface: toCsv() and toJson()
    CohortItem           abstract base class: id + course
    Lecture, Assignment  the two record types, with validation in the setters
    Status               enum: not started, in progress, submitted
  data/
    ItemArray            hand-written growing array: add, remove, search, insertion sort
    DataStore            questions about the data: today's classes, deadlines, chart numbers
    FileService          CSV reading and writing, JSON export, report of skipped records
    DataException        file-level errors
  ui/
    MainWindow           menu, sidebar, pages (CardLayout), open / save / export
    Sidebar              dark navigation with the save state
    TodayPanel           bento tiles: next class, numbers, classes, deadlines
    TimetablePanel, AssignmentsPanel, ChartsPanel
    FormDialog           base class for the add / edit forms (GridBagLayout)
    LectureDialog, AssignmentDialog
    BarChart             bar chart drawn with Graphics2D
    UiKit                rounded cards, buttons, chips, search field, table styling
    Icons                line icons and the app logo, drawn in code
    Theme                colours and fonts
resources/fonts/         Fira Sans (SIL Open Font License), downloaded by the build
packaging/MakeIcons      draws the app icon in code and writes the macOS and Windows icon files
tools/Screenshots        takes the screenshots shown above (run by GitHub Actions)
.github/workflows/       builds the .dmg and .exe on GitHub and publishes a release
```

## Releasing a new version

Change the number in `VERSION` (for example to `1.1.0`) and push to `main`. GitHub Actions builds the macOS `.dmg` and the Windows `.exe` with `jpackage`, takes fresh screenshots, and attaches everything to a release. The download page always links to the latest one.

Data files (`data/`):

```
lectures.csv     id;course;lecturer;day;start;end;room
assignments.csv  id;course;title;due;status
```

`data/test-bad-data/` holds files with deliberate mistakes, used by the self test to check that bad records are skipped with the right reason.

## Author

Rachit Ratnam Mudaliar, [rachitmudaliar.dev](https://rachitmudaliar.dev)

Licensed under the MIT License.
