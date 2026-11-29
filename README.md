# Intelligent Academic Risk Detection System

CS 350 Object-Oriented Programming in Java · The Copperbelt University

This desktop application records student marks and attendance, calculates the average mark and applies two rules to identify the student's academic risk level.

## Run the packaged application

Extract the ZIP. Open a terminal in the extracted **Academic-Risk-Detection-System** folder. With Java 21 or newer installed, run:

```bash
java -jar Academic-Risk-Detection-System.jar
```

The Swing dashboard needs a desktop display. To run the console interface instead:

```bash
java -jar Academic-Risk-Detection-System.jar --console
```

## Use the dashboard

1. Enter a name, a student number, comma-separated marks and an attendance percentage. Select **Add student**. Marks and attendance must be finite numbers from 0 through 100. Student numbers are unique, regardless of letter case.
2. Search by student number or name, filter by risk level, or click a table column heading to sort. **Text view** opens a read-only list of the visible records.
3. Select a student to see the overall risk and the academic and attendance rule results. Edit the details and select **Update student**, or select **Remove** and confirm. Choose **Clear form** to start a new record. Clearing the form keeps all student records.
4. Select a student and click **Simulate alert** to preview notification text. The email and SMS implementations print simulated messages to the terminal.
5. Click **Save records** to keep your changes. **Load records** reloads the saved snapshot. The app also loads at startup. A missing or invalid file produces a message and leaves the current records in memory.

## File handling

Both interfaces use `data/students.txt` relative to the terminal's working directory. Run them from the same folder to use the same file. Open one interface at a time when editing records. Each save replaces the previous snapshot. A failed load preserves the current list. A successful load replaces it, so loading twice does not duplicate students.

The UTF-8 file has one record per line. Fields are separated by a pipe. Names and student numbers cannot contain a pipe or a line break.

```text
S101|Amina Banda|82.0|65.0,75.0
```

The fields are student number, name, attendance percentage and individual marks. To represent an average-only record, the fourth field may be written as `average=70.0`. A blank file represents an empty list.

## Risk rules

| Level | Development rule |
| --- | --- |
| High | Average mark below 50 or attendance below 60% |
| Moderate | Average mark at least 50 and attendance from 60% up to, but below, 75% |
| Low | Average mark at least 50 and attendance at least 75% |

`RiskAssessment` uses the most severe outcome from the two rules. These thresholds are project criteria. Notification channels simulate delivery.

## Build from source

From the project folder with a Java 21 JDK installed:

```bash
javac -d out $(find src/src -name '*.java')
java -cp out Dashboard.RiskDashboard
java -cp out main
```

To rebuild the executable JAR:

```bash
jar --create --file Academic-Risk-Detection-System.jar --main-class Launch -C out .
```

## Project structure

| Location | Responsibility |
| --- | --- |
| `src/src/Dashboard/RiskDashboard.java` | Swing forms, table, filters, risk assessment display, and record actions |
| `src/src/student/`, `Academic/`, `Attendance/` | Student and record classes, validation, and marks calculation |
| `src/src/RiskDetectionAndAssessment/` | Abstract risk rule and concrete academic and attendance rules |
| `src/src/Notification/` | Notification interface and simulated email and SMS |
| `src/src/Storage/DataStorage.java` | Text file load and save |
| `src/src/main.java` | Console interface |
| `docs/mins/` | Project meeting minutes |

## Team

| Name | Student number |
| --- | ---: |
| Whitney Jr Syulikwa | 23146553 |
| Josephat Malichi | 22102578 |
| Chris Mukubu | 23998614 |
| Nokuthula Hakamata | 23144129 |
| Kangwa Chewe | 23131264 |
