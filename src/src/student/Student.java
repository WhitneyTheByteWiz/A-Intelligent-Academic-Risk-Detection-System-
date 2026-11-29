package student;

import Academic.AcademicRecord;
import Attendance.AttendanceRecord;

/**
 * Week 8: a Student IS-A Person (inherits the validated name).
 * A Student HAS-A AcademicRecord and HAS-A AttendanceRecord (composition).
 */
public class Student extends Person {

    private final String studentNumber;
    private final AcademicRecord academicRecord;
    private final AttendanceRecord attendanceRecord;

    public Student(
        String studentName,
        String studentNumber,
        double averageMark,
        double attendancePercentage
    ) {
        this(studentName, studentNumber, new AcademicRecord(averageMark), attendancePercentage);
    }

    public Student(String studentName, String studentNumber, double[] marks,
                   double attendancePercentage) {
        this(studentName, studentNumber, new AcademicRecord(marks), attendancePercentage);
    }

    private Student(String studentName, String studentNumber, AcademicRecord academicRecord,
                    double attendancePercentage) {
        super(studentName);

        if (studentNumber == null || studentNumber.isBlank()) {
            throw new IllegalArgumentException("Student number is required.");
        }

        requireFileSafe(studentName.trim(), "Name");
        requireFileSafe(studentNumber, "Student number");
        this.studentNumber = studentNumber.trim();
        this.academicRecord = academicRecord;
        this.attendanceRecord = new AttendanceRecord(
            this.studentNumber,
            attendancePercentage
        );
    }

    private static void requireFileSafe(String text, String label) {
        if (text.indexOf('|') >= 0 || text.indexOf('\r') >= 0 || text.indexOf('\n') >= 0) {
            throw new IllegalArgumentException(label + " cannot contain | or a line break.");
        }
    }

    // Kept so existing code that calls getStudentName() still works.
    public String getStudentName() {
        return getName();
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public AcademicRecord getAcademicRecord() {
        return academicRecord;
    }

    public AttendanceRecord getAttendanceRecord() {
        return attendanceRecord;
    }

    public double getAverageMark() {
        return academicRecord.getAverageMark();
    }

    public double getAttendance() {
        return attendanceRecord.getAttendancePercentage();
    }

    @Override
    public String describe() {
        return "Student: " + getName() + " (" + studentNumber + ")";
    }
}
