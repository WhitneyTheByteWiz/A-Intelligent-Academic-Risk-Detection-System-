package Academic;

public class AcademicRecord {

    private final double averageMark;
    private final double[] marks;

    public AcademicRecord(double averageMark) {
        if (!Double.isFinite(averageMark) || averageMark < 0 || averageMark > 100) {
            throw new IllegalArgumentException(
                "Average mark must be between 0 and 100."
            );
        }
        this.averageMark = averageMark;
        this.marks = new double[0];
    }

    public AcademicRecord(double[] marks) {
        if (marks == null || marks.length == 0) {
            throw new IllegalArgumentException("Enter at least one mark.");
        }
        this.marks = marks.clone();
        for (double mark : this.marks) {
            if (!Double.isFinite(mark) || mark < 0 || mark > 100) {
                throw new IllegalArgumentException("Each mark must be between 0 and 100.");
            }
        }
        this.averageMark = AcademicPerformance.calculateAverage(this.marks);
    }

    public double[] getMarks() {
        return marks.clone();
    }

    public void displayAcademicRecord() {
        System.out.println("Average Mark: " + averageMark);
    }

    public double getAverageMark() {
        return averageMark;
    }
}
