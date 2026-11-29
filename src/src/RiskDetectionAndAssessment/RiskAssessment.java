package RiskDetectionAndAssessment;

import java.util.Scanner;
import java.util.StringJoiner;

public class RiskAssessment {

    // Fields
    private final double averageMark;
    private final double attendance;

    // Week 9: one array holds different rule objects (polymorphism).
    private final RiskRule[] rules = {
        new AcademicRiskRule(),
        new AttendanceRiskRule()
    };

    // Constructor
    public RiskAssessment(
        double averageMark,
        double attendance
    ) {
        this.averageMark = averageMark;
        this.attendance = attendance;
    }

    // The overall level is the most serious level given by any rule.
    public int getRiskLevel() {

        int overall = RiskRule.LOW;

        for (int i = 0; i < rules.length; i++) {
            int level = rules[i].evaluate(averageMark, attendance);

            if (level > overall) {
                overall = level;
            }
        }

        return overall;
    }

    public String getRiskLevelName() {
        return RiskRule.levelName(getRiskLevel());
    }

    // Check student risk level
    public void checkRisk() {

        System.out.println(
            "Risk Level: " + getRiskLevelName()
        );
    }

    public String describeRules() {
        StringJoiner details = new StringJoiner(System.lineSeparator());
        for (RiskRule rule : rules) {
            details.add(rule.describeResult(averageMark, attendance));
        }
        return details.toString();
    }

    public void explainRisk() {
        System.out.println(describeRules());
    }

    // Main method for testing
    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        System.out.print(
            "Enter average mark: "
        );

        double averageMark =
            scanner.nextDouble();

        System.out.print(
            "Enter attendance percentage: "
        );

        double attendance =
            scanner.nextDouble();

        // Create RiskAssessment object
        RiskAssessment assessment =
            new RiskAssessment(
                averageMark,
                attendance
            );

        // Check risk level
        assessment.checkRisk();

        scanner.close();
    }
}
