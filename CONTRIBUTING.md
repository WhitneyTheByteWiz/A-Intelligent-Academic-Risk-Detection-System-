# Contributing to Intelligent Academic Risk Detection System

Java console application for CS350 Object-Oriented Programming. Records student details, academic marks and attendance, calculates averages, and applies rule-based academic risk assessment.

## Compile and run

### Linux / macOS

```bash
javac -d out $(find src/src -name "*.java")
java -cp out main                      # console application
java -cp out Dashboard.RiskDashboard   # Swing GUI
```

### Windows (PowerShell)

```powershell
javac -d out @(Get-ChildItem -Recurse -Filter *.java -Path src/src | ForEach-Object { $_.FullName })
java -cp out main                      # console application
java -cp out Dashboard.RiskDashboard   # Swing GUI
```

## Project structure

```
src/src/
├── main.java                          # console entry point
├── Academic/                          # academic performance & records
├── Attendance/                        # attendance tracking
├── Dashboard/                         # Swing GUI (Week 10)
├── RiskDetectionAndAssessment/        # risk rules and assessment
├── Notification/                      # alert interfaces (Week 9)
├── Storage/                           # data storage (placeholder)
└── student/                           # Person, Student, validation
```

## Commit style

Use conventional commits:

```
fix(student): validateStudent returns boolean
docs(readme): add Windows compile instructions
feat(dashboard): add export to CSV
```

## License

MIT
