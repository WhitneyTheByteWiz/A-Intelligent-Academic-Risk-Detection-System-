package student;

// Overall objective of this code: Collect, Check, and Display student information.

public class StudentValidation {

    // The validateStudent method
    // Returns true when both name and number are non-empty, false otherwise.
    public static boolean validateStudent(String studentName, String studentNumber) {

        if (studentName == null || studentName.isEmpty() || studentNumber == null || studentNumber.isEmpty()) {
            System.out.println("Student information is incomplete.");
            return false;
        }

        displayStudent(studentName, studentNumber);
        return true;
    }

    // The display method
    public static void displayStudent(String studentName, String studentNumber) {

        System.out.println("Student information recorded successfully.");
        System.out.println("Name: " + studentName);
        System.out.println("Student Number: " + studentNumber);
    }

    // Main method
    public static void main(String[] args) {

        java.util.Scanner scanner = new java.util.Scanner(System.in);

        System.out.print("Enter student name: ");
        String studentName = scanner.nextLine();

        System.out.print("Enter student number: ");
        String studentNumber = scanner.nextLine();

        validateStudent(studentName, studentNumber);

        scanner.close();
    }
}
