package Storage;

import student.Student;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/** Reads and writes a complete snapshot of student records as UTF-8 text. */
public final class DataStorage {
    public static final Path DEFAULT_FILE = Path.of("data", "students.txt");

    private final Path file;

    public DataStorage(Path file) {
        this.file = file.toAbsolutePath().normalize();
    }

    public Path getFile() {
        return file;
    }

    public ArrayList<Student> load() throws IOException {
        ArrayList<Student> loaded = new ArrayList<>();
        Set<String> numbers = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        try (BufferedReader reader = Files.newBufferedReader(file)) {
            String line;
            int row = 0;
            while ((line = reader.readLine()) != null) {
                row++;
                try {
                    Student student = parse(line);
                    if (!numbers.add(student.getStudentNumber())) {
                        throw new IllegalArgumentException("Duplicate student number.");
                    }
                    loaded.add(student);
                } catch (IllegalArgumentException exception) {
                    throw new IOException("Invalid record on line " + row + ". "
                        + exception.getMessage(), exception);
                }
            }
        }
        return loaded;
    }

    public void save(List<Student> students) throws IOException {
        Path directory = file.getParent();
        Files.createDirectories(directory);
        Path temporary = Files.createTempFile(directory, ".students-", ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temporary)) {
                for (Student student : students) {
                    writer.write(format(student));
                    writer.newLine();
                }
            }

            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static Student parse(String line) {
        String[] fields = line.split("\\|", -1);
        if (fields.length != 4) {
            throw new IllegalArgumentException("Expected four fields.");
        }

        double attendance = Double.parseDouble(fields[2]);
        String marksText = fields[3];
        if (marksText.startsWith("average=")) {
            double average = Double.parseDouble(marksText.substring("average=".length()));
            return new Student(fields[1], fields[0], average, attendance);
        }
        String[] values = marksText.split(",", -1);
        double[] marks = new double[values.length];
        for (int index = 0; index < values.length; index++) {
            marks[index] = Double.parseDouble(values[index]);
        }
        return new Student(fields[1], fields[0], marks, attendance);
    }

    private static String format(Student student) {
        StringBuilder row = new StringBuilder()
            .append(student.getStudentNumber()).append('|')
            .append(student.getName()).append('|')
            .append(student.getAttendance()).append('|');

        double[] marks = student.getAcademicRecord().getMarks();
        if (marks.length == 0) {
            return row.append("average=").append(student.getAverageMark()).toString();
        }
        row.append(marks[0]);
        for (int index = 1; index < marks.length; index++) {
            row.append(',').append(marks[index]);
        }
        return row.toString();
    }
}
