import Academic.AcademicPerformance;
import Attendance.AttendanceChecker;
import Notification.RiskAlertService;
import RiskDetectionAndAssessment.RiskAssessment;
import Storage.DataStorage;
import student.Student;

import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class main {
    private final ArrayList<Student> students = new ArrayList<>();
    private final DataStorage storage = new DataStorage(DataStorage.DEFAULT_FILE);
    private boolean dirty;

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            main app = new main();
            app.load(true);
            app.run(scanner);
        } catch (NoSuchElementException exception) {
            System.out.println("\nInput ended. Any unsaved changes will be lost.");
        }
    }

    private void run(Scanner scanner) {
        while (true) {
            displayMenu();
            int choice = readInteger(scanner, "Enter your choice: ", 1, 8);
            switch (choice) {
                case 1 -> addStudent(scanner);
                case 2 -> viewStudents();
                case 3 -> viewAssessment(scanner, false);
                case 4 -> viewAssessment(scanner, true);
                case 5 -> sendRiskAlert(scanner);
                case 6 -> {
                    if (dirty && !confirm(scanner, "Exit without saving?")) {
                        continue;
                    }
                    System.out.println("Exiting system...");
                    return;
                }
                case 7 -> save();
                case 8 -> {
                    if (!dirty || confirm(scanner, "Load and discard unsaved changes?")) {
                        load(false);
                    }
                }
                default -> throw new IllegalStateException("Menu option out of range.");
            }
        }
    }

    private static void displayMenu() {
        System.out.println("""

            =================================
             ACADEMIC RISK DETECTION SYSTEM
            =================================
            1. Add student
            2. View all students
            3. Check student risk
            4. View full report
            5. Simulate risk alert
            6. Exit
            7. Save records
            8. Load records
            """);
    }

    private void addStudent(Scanner scanner) {
        String name = read(scanner, "Student name: ");
        String number = read(scanner, "Student number: ");
        if (name.isBlank() || number.isBlank()) {
            System.out.println("Student name and number cannot be empty.");
            return;
        }
        for (Student student : students) {
            if (student.getStudentNumber().equalsIgnoreCase(number)) {
                System.out.println("A student with that student number already exists.");
                return;
            }
        }

        int count = readInteger(scanner, "How many marks do you want to enter? ", 1, 10_000);
        double[] marks = new double[count];
        for (int index = 0; index < count; index++) {
            marks[index] = readPercentage(scanner, "Mark " + (index + 1) + ": ");
            AcademicPerformance.checkPerformance(marks[index]);
        }
        double attendance = readPercentage(scanner, "Attendance percentage: ");
        try {
            Student student = new Student(name, number, marks, attendance);
            students.add(student);
            dirty = true;
            System.out.printf("Average Mark: %.2f%n", student.getAverageMark());
            new AttendanceChecker(attendance).checkAttendance();
            System.out.println("Student added. Save records to keep this change.");
        } catch (IllegalArgumentException exception) {
            System.out.println(exception.getMessage());
        }
    }

    private void viewStudents() {
        if (students.isEmpty()) {
            System.out.println("No students have been added.");
            return;
        }
        System.out.println("\nStudent records");
        for (Student student : students) {
            System.out.println(student.describe());
            System.out.printf("Average Mark: %.2f | Attendance: %.2f%%%n",
                student.getAverageMark(), student.getAttendance());
        }
    }

    private Student selectStudent(Scanner scanner) {
        if (students.isEmpty()) {
            System.out.println("No student records available.");
            return null;
        }
        for (int index = 0; index < students.size(); index++) {
            System.out.println((index + 1) + ". " + students.get(index).describe());
        }
        int selection = readInteger(scanner, "Select a student (0 to cancel): ", 0, students.size());
        return selection == 0 ? null : students.get(selection - 1);
    }

    private void viewAssessment(Scanner scanner, boolean fullReport) {
        Student student = selectStudent(scanner);
        if (student == null) {
            return;
        }
        System.out.println(student.describe());
        System.out.printf("Average Mark: %.2f | Attendance: %.2f%%%n",
            student.getAverageMark(), student.getAttendance());
        RiskAssessment assessment = new RiskAssessment(student.getAverageMark(), student.getAttendance());
        assessment.checkRisk();
        if (fullReport) {
            assessment.explainRisk();
            double[] marks = student.getAcademicRecord().getMarks();
            if (marks.length > 0) {
                System.out.println("Marks: " + java.util.Arrays.toString(marks));
            }
        }
    }

    private void sendRiskAlert(Scanner scanner) {
        Student student = selectStudent(scanner);
        if (student != null) {
            RiskAlertService.sendSimulatedAlert(student);
        }
    }

    private void save() {
        try {
            storage.save(students);
            dirty = false;
            System.out.println("Saved " + students.size() + " student record(s).");
        } catch (IOException exception) {
            System.out.println("Save failed. " + exception.getMessage());
        }
    }

    private void load(boolean initialLoad) {
        try {
            ArrayList<Student> loaded = storage.load();
            students.clear();
            students.addAll(loaded);
            dirty = false;
            System.out.println("Loaded " + students.size() + " student record(s).");
        } catch (NoSuchFileException exception) {
            if (!initialLoad) {
                System.out.println("No saved file found. Current records were kept.");
            }
        } catch (IOException exception) {
            System.out.println("Load failed. " + exception.getMessage());
        }
    }

    private static String read(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().strip();
    }

    private static int readInteger(Scanner scanner, String prompt, int minimum, int maximum) {
        while (true) {
            try {
                int value = Integer.parseInt(read(scanner, prompt));
                if (value >= minimum && value <= maximum) {
                    return value;
                }
            } catch (NumberFormatException exception) {
                // The same message applies to non-numeric and out-of-range input.
            }
            System.out.printf("Enter a whole number between %d and %d.%n", minimum, maximum);
        }
    }

    private static double readPercentage(Scanner scanner, String prompt) {
        while (true) {
            try {
                double value = Double.parseDouble(read(scanner, prompt));
                if (Double.isFinite(value) && value >= 0 && value <= 100) {
                    return value;
                }
            } catch (NumberFormatException exception) {
                // Retry after explaining the accepted range.
            }
            System.out.println("Enter a number between 0 and 100.");
        }
    }

    private static boolean confirm(Scanner scanner, String prompt) {
        return read(scanner, prompt + " (y/N): ").equalsIgnoreCase("y");
    }
}
