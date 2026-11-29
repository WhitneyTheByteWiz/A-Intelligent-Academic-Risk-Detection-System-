package Dashboard;

import Notification.RiskAlertService;
import RiskDetectionAndAssessment.RiskAssessment;
import RiskDetectionAndAssessment.RiskRule;
import Storage.DataStorage;
import student.Student;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Collectors;

@SuppressWarnings("serial") // Student records use DataStorage, not Swing serialization.
public final class RiskDashboard extends JPanel {
    private static final long serialVersionUID = 1L;

    private static final Color BACKGROUND = new Color(0x111720);
    private static final Color SURFACE = new Color(0x1A232F);
    private static final Color FIELD = new Color(0x222E3D);
    private static final Color LINE = new Color(0x304052);
    private static final Color TEXT = new Color(0xF2F5F8);
    private static final Color MUTED = new Color(0xADBDCE);
    private static final Color ACCENT = new Color(0x8AD8BD);
    private static final Color HIGH = new Color(0xFFA9A6);
    private static final Color MODERATE = new Color(0xF2CE8A);
    private static final Color LOW = new Color(0x8AD8BD);
    private static final String ALL_LEVELS = "All levels";

    private final DataStorage storage;
    private final ArrayList<Student> students = new ArrayList<>();
    private final StudentTableModel model = new StudentTableModel();
    private final JTable table = new JTable(model);
    private final TableRowSorter<StudentTableModel> sorter = new TableRowSorter<>(model);
    private final JTextField searchField = textField(17);
    private final JComboBox<String> riskFilter = new JComboBox<>(new String[] {
        ALL_LEVELS, "HIGH RISK", "MODERATE RISK", "LOW RISK"
    });
    private final JLabel[] totals = new JLabel[4];
    private final JLabel recordCount = label("", 12, MUTED, false);
    private final JLabel emptyState = label("Add a student to begin.", 14, MUTED, false);
    private final CardLayout recordsLayout = new CardLayout();
    private final JPanel recordsBody = new JPanel(recordsLayout);

    private final JLabel formTitle = label("Add student", 20, TEXT, true);
    private final JTextField nameField = textField(18);
    private final JTextField numberField = textField(18);
    private final JTextField marksField = textField(18);
    private final JTextField attendanceField = textField(18);
    private final JButton applyButton = button("Add student", true);
    private final JButton removeButton = button("Remove", false);
    private final JButton alertButton = button("Simulate alert", false);
    private final JTextArea report = textArea(6, 22);
    private final JLabel feedback = label(" ", 13, MUTED, false);
    private final JLabel fileStatus = label(" ", 12, MUTED, false);

    private Student editing;
    private boolean dirty;
    private boolean refreshing;

    public RiskDashboard() {
        this(new DataStorage(DataStorage.DEFAULT_FILE));
    }

    RiskDashboard(DataStorage storage) {
        this.storage = storage;
        setLayout(new BorderLayout(0, 16));
        setBorder(new EmptyBorder(24, 26, 15, 26));
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(1220, 820));

        JPanel header = transparent(new BorderLayout(0, 16));
        header.add(headerBar(), BorderLayout.NORTH);
        header.add(summaryCards(), BorderLayout.CENTER);
        add(header, BorderLayout.NORTH);

        JPanel workspace = transparent(new BorderLayout(16, 0));
        workspace.add(recordsPanel(), BorderLayout.CENTER);
        workspace.add(editorPanel(), BorderLayout.EAST);
        add(workspace, BorderLayout.CENTER);

        JPanel footer = transparent(new BorderLayout(12, 0));
        footer.add(feedback, BorderLayout.CENTER);
        footer.add(fileStatus, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        refreshRecords();
        clearEditor();
        loadRecords(true);
    }

    private JPanel headerBar() {
        JPanel bar = transparent(new BorderLayout(18, 0));
        JPanel heading = transparent(new BorderLayout(0, 4));
        heading.add(label("Academic Risk Detection", 31, TEXT, true), BorderLayout.NORTH);
        heading.add(label("Student records, academic performance and attendance", 14, MUTED, false),
            BorderLayout.SOUTH);
        bar.add(heading, BorderLayout.WEST);

        JButton load = button("Load records", false);
        JButton save = button("Save records", true);
        load.addActionListener(event -> loadRecords(false));
        save.addActionListener(event -> saveRecords());
        bar.add(actions(FlowLayout.TRAILING, load, save), BorderLayout.EAST);
        return bar;
    }

    private JPanel summaryCards() {
        JPanel cards = transparent(new GridLayout(1, 4, 12, 0));
        String[] names = {"Total students", "High risk", "Moderate risk", "Low risk"};
        Color[] colors = {TEXT, HIGH, MODERATE, LOW};
        for (int index = 0; index < names.length; index++) {
            JPanel card = surface(new BorderLayout(0, 4), 13, 17);
            card.add(label(names[index], 13, MUTED, true), BorderLayout.NORTH);
            totals[index] = label("0", 27, colors[index], true);
            card.add(totals[index], BorderLayout.CENTER);
            cards.add(card);
        }
        return cards;
    }

    private JPanel recordsPanel() {
        configureTable();
        JPanel panel = surface(new BorderLayout(0, 13), 17, 16);

        JPanel titleRow = transparent(new BorderLayout());
        titleRow.add(label("Student records", 20, TEXT, true), BorderLayout.WEST);
        JButton textView = button("Text view", false);
        textView.setToolTipText("Open a read-only view of the filtered student records");
        textView.addActionListener(event -> viewRecords());
        JButton clear = button("Clear filters", false);
        clear.addActionListener(event -> {
            searchField.setText("");
            riskFilter.setSelectedIndex(0);
        });
        titleRow.add(actions(FlowLayout.TRAILING, textView, clear), BorderLayout.EAST);

        JPanel filters = transparent(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        constraints.insets = new Insets(0, 0, 0, 12);
        filters.add(labeled("Search by name or student number", searchField), constraints);
        constraints.weightx = 0;
        constraints.insets = new Insets(0, 0, 0, 0);
        riskFilter.setBackground(FIELD);
        riskFilter.setForeground(TEXT);
        riskFilter.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        riskFilter.setPreferredSize(new Dimension(151, searchField.getPreferredSize().height));
        filters.add(labeled("Risk level", riskFilter), constraints);

        JPanel top = transparent(new BorderLayout(0, 13));
        top.add(titleRow, BorderLayout.NORTH);
        top.add(filters, BorderLayout.CENTER);
        panel.add(top, BorderLayout.NORTH);

        emptyState.setHorizontalAlignment(SwingConstants.CENTER);
        JScrollPane scroll = scrollPane(table);
        scroll.setColumnHeaderView(table.getTableHeader());
        recordsBody.setBackground(FIELD);
        recordsBody.add(scroll, "records");
        recordsBody.add(emptyState, "empty");
        panel.add(recordsBody, BorderLayout.CENTER);
        panel.add(recordCount, BorderLayout.SOUTH);

        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void removeUpdate(DocumentEvent event) { applyFilters(); }
            @Override public void changedUpdate(DocumentEvent event) { applyFilters(); }
        });
        riskFilter.addActionListener(event -> applyFilters());
        return panel;
    }

    private void configureTable() {
        table.setRowSorter(sorter);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(39);
        table.setFillsViewportHeight(true);
        table.setShowGrid(false);
        table.setBackground(FIELD);
        table.setForeground(TEXT);
        table.setSelectionBackground(new Color(0x35566A));
        table.setSelectionForeground(TEXT);
        table.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        table.setDefaultRenderer(Object.class, new RecordRenderer());
        table.setDefaultRenderer(Double.class, new RecordRenderer());

        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setBackground(SURFACE);
        header.setForeground(MUTED);
        header.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        header.setPreferredSize(new Dimension(1, 34));
        TableCellRenderer headerRenderer = header.getDefaultRenderer();
        header.setDefaultRenderer((table, value, selected, focused, row, column) -> {
            Component component = headerRenderer.getTableCellRendererComponent(
                table, value, selected, focused, row, column);
            if (component instanceof JComponent cell) {
                cell.setBorder(new EmptyBorder(0, 9, 0, 9));
            }
            return component;
        });
        int[] widths = {110, 180, 83, 95, 115};
        for (int column = 0; column < widths.length; column++) {
            table.getColumnModel().getColumn(column).setPreferredWidth(widths[column]);
        }

        table.getSelectionModel().addListSelectionListener(event -> {
            int row = table.getSelectedRow();
            if (!refreshing && !event.getValueIsAdjusting() && row >= 0) {
                showStudent(students.get(table.convertRowIndexToModel(row)));
            }
        });
    }

    private JPanel editorPanel() {
        JPanel panel = surface(new BorderLayout(0, 14), 17, 16);
        panel.setPreferredSize(new Dimension(362, 1));

        JPanel title = transparent(new BorderLayout());
        title.add(formTitle, BorderLayout.WEST);
        JButton clear = button("Clear form", false);
        clear.setToolTipText("Clear the editor and start a new student record");
        clear.addActionListener(event -> {
            clearEditor();
            status("Form cleared.", false);
        });
        title.add(clear, BorderLayout.EAST);

        JPanel identifiers = transparent(new GridLayout(1, 2, 10, 0));
        identifiers.add(labeled("Student number", numberField));
        identifiers.add(labeled("Attendance (%)", attendanceField));

        JPanel form = transparent(new GridLayout(3, 1, 0, 8));
        form.add(labeled("Student name", nameField));
        form.add(identifiers);
        form.add(labeled("Marks (comma separated)", marksField));

        JPanel input = transparent(new BorderLayout(0, 12));
        input.add(title, BorderLayout.NORTH);
        input.add(form, BorderLayout.CENTER);
        input.add(actions(FlowLayout.LEADING, applyButton, removeButton), BorderLayout.SOUTH);
        panel.add(input, BorderLayout.NORTH);

        JPanel details = transparent(new BorderLayout(0, 7));
        JPanel reportHeading = transparent(new BorderLayout());
        reportHeading.add(label("Risk assessment", 16, TEXT, true), BorderLayout.WEST);
        reportHeading.add(alertButton, BorderLayout.EAST);
        details.add(reportHeading, BorderLayout.NORTH);
        details.add(scrollPane(report), BorderLayout.CENTER);
        panel.add(details, BorderLayout.CENTER);

        applyButton.addActionListener(event -> applyStudent());
        removeButton.addActionListener(event -> removeStudent());
        alertButton.addActionListener(event -> simulateAlert());
        return panel;
    }

    private void applyStudent() {
        String number = numberField.getText().trim();
        for (Student student : students) {
            if (student != editing && student.getStudentNumber().equalsIgnoreCase(number)) {
                status("A student with that number already exists.", true);
                numberField.requestFocusInWindow();
                return;
            }
        }

        try {
            Student student = studentFromForm(number);
            boolean added = editing == null;
            if (added) {
                students.add(student);
            } else {
                students.set(students.indexOf(editing), student);
            }
            dirty = true;
            refreshRecords();
            showStudent(student);
            int viewRow = table.convertRowIndexToView(students.indexOf(student));
            if (viewRow >= 0) {
                table.setRowSelectionInterval(viewRow, viewRow);
                table.scrollRectToVisible(table.getCellRect(viewRow, 0, true));
            }
            status(added ? "Student added. Save records to keep this change."
                : "Student updated. Save records to keep this change.", false);
        } catch (IllegalArgumentException exception) {
            status(exception.getMessage(), true);
        }
    }

    private Student studentFromForm(String number) {
        String name = nameField.getText().trim();
        if (name.isBlank() || number.isBlank()) {
            throw new IllegalArgumentException("Enter the student name and student number.");
        }
        double attendance = parseAttendance(attendanceField.getText());
        if (Double.isNaN(attendance)) {
            throw new IllegalArgumentException("Attendance must be a number between 0 and 100.");
        }
        String marksText = marksField.getText();
        if (marksText.isBlank() && editing != null
                && editing.getAcademicRecord().getMarks().length == 0) {
            return new Student(name, number, editing.getAverageMark(), attendance);
        }
        double[] marks = parseMarks(marksText);
        if (marks == null) {
            throw new IllegalArgumentException("Enter one or more marks between 0 and 100.");
        }
        return new Student(name, number, marks, attendance);
    }

    private void showStudent(Student student) {
        editing = student;
        formTitle.setText("Edit student");
        nameField.setText(student.getName());
        numberField.setText(student.getStudentNumber());
        marksField.setText(Arrays.stream(student.getAcademicRecord().getMarks())
            .mapToObj(RiskDashboard::formatMark).collect(Collectors.joining(", ")));
        attendanceField.setText(formatMark(student.getAttendance()));
        applyButton.setText("Update student");
        removeButton.setEnabled(true);
        alertButton.setEnabled(true);

        RiskAssessment assessment = assessment(student);
        report.setText(assessment.getRiskLevelName() + "\n"
            + String.format(Locale.ROOT, "Average %.2f   |   Attendance %.2f%%%n",
                student.getAverageMark(), student.getAttendance())
            + assessment.describeRules()
            + (marksField.getText().isBlank() ? "\n\nOnly the average was recorded." : ""));
        report.setForeground(riskColor(assessment.getRiskLevel()));
        report.setCaretPosition(0);
    }

    private void clearEditor() {
        table.clearSelection();
        editing = null;
        formTitle.setText("Add student");
        nameField.setText("");
        numberField.setText("");
        marksField.setText("");
        attendanceField.setText("");
        applyButton.setText("Add student");
        removeButton.setEnabled(false);
        alertButton.setEnabled(false);
        report.setForeground(MUTED);
        report.setText("Select a student to see their risk level and assessment details.");
        nameField.requestFocusInWindow();
    }

    private void removeStudent() {
        int choice = JOptionPane.showConfirmDialog(this,
            "Remove " + editing.getName() + " (" + editing.getStudentNumber() + ")?",
            "Remove student", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            removeSelectedStudent();
        }
    }

    private void removeSelectedStudent() {
        students.remove(editing);
        dirty = true;
        clearEditor();
        refreshRecords();
        status("Student removed. Save records to keep this change.", false);
    }

    private void simulateAlert() {
        RiskAlertService.sendSimulatedAlert(editing);
        JOptionPane.showMessageDialog(this,
            RiskAlertService.buildMessage(editing) + "\n\nEmail and SMS were simulated.",
            "Simulated risk alert", JOptionPane.INFORMATION_MESSAGE);
        status("Risk alert simulated for " + editing.getStudentNumber() + ".", false);
    }

    private void viewRecords() {
        JTextArea display = new JTextArea(14, 58);
        display.setEditable(false);
        for (int index = 0; index < table.getRowCount(); index++) {
            Student student = students.get(table.convertRowIndexToModel(index));
            display.append(String.format(Locale.ROOT, "%s  |  %s  |  %.2f  |  %.2f%%  |  %s%n",
                student.getStudentNumber(), student.getName(), student.getAverageMark(),
                student.getAttendance(), assessment(student).getRiskLevelName()));
        }
        if (table.getRowCount() == 0) {
            display.setText("No student records to display.");
        }
        display.setCaretPosition(0);
        JOptionPane.showMessageDialog(this, new JScrollPane(display), "Student records",
            JOptionPane.PLAIN_MESSAGE);
    }

    private void loadRecords(boolean initialLoad) {
        if (!initialLoad && dirty && JOptionPane.showConfirmDialog(this,
            "Loading will discard unsaved record changes. Continue?", "Load records",
            JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            ArrayList<Student> loaded = storage.load();
            students.clear();
            students.addAll(loaded);
            dirty = false;
            clearEditor();
            refreshRecords();
            status("Loaded " + loaded.size() + " student record(s).", false);
        } catch (NoSuchFileException exception) {
            if (initialLoad) {
                status("Save records to create the data file.", false);
            } else {
                status("No saved file found. Your current records are still open.", true);
            }
        } catch (IOException exception) {
            status("Load failed. " + exception.getMessage(), true);
        }
    }

    private boolean saveRecords() {
        try {
            storage.save(students);
            dirty = false;
            status("Saved " + students.size() + " student record(s).", false);
            return true;
        } catch (IOException exception) {
            status("Save failed. " + exception.getMessage(), true);
            return false;
        }
    }

    private boolean canClose() {
        if (!dirty) {
            return true;
        }
        int choice = JOptionPane.showOptionDialog(this, "Save your changes before closing?",
            "Unsaved records", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
            null, new String[] {"Save", "Discard", "Cancel"}, "Save");
        return choice == 1 || (choice == 0 && saveRecords());
    }

    private void refreshRecords() {
        refreshing = true;
        try {
            model.fireTableDataChanged();
            int[] counts = new int[3];
            for (Student student : students) {
                counts[assessment(student).getRiskLevel()]++;
            }
            totals[0].setText(Integer.toString(students.size()));
            totals[1].setText(Integer.toString(counts[RiskRule.HIGH]));
            totals[2].setText(Integer.toString(counts[RiskRule.MODERATE]));
            totals[3].setText(Integer.toString(counts[RiskRule.LOW]));
            updateRecordCount();
        } finally {
            refreshing = false;
        }
    }

    private void applyFilters() {
        String query = searchField.getText().strip().toLowerCase(Locale.ROOT);
        String level = (String) riskFilter.getSelectedItem();
        refreshing = true;
        try {
            sorter.setRowFilter(new RowFilter<>() {
                @Override
                public boolean include(Entry<? extends StudentTableModel, ? extends Integer> entry) {
                    Student student = students.get(entry.getIdentifier());
                    boolean matchesSearch = student.getStudentNumber().toLowerCase(Locale.ROOT).contains(query)
                        || student.getName().toLowerCase(Locale.ROOT).contains(query);
                    return matchesSearch && (ALL_LEVELS.equals(level)
                        || assessment(student).getRiskLevelName().equals(level));
                }
            });
            updateRecordCount();
        } finally {
            refreshing = false;
        }
    }

    private void updateRecordCount() {
        int visible = table.getRowCount();
        recordCount.setText(visible + " of " + students.size() + " students shown");
        emptyState.setText(students.isEmpty() ? "Add a student to begin." : "No students match these filters.");
        recordsLayout.show(recordsBody, visible == 0 ? "empty" : "records");
    }

    private void status(String message, boolean error) {
        feedback.setText(message);
        feedback.setToolTipText(message);
        feedback.setForeground(error ? HIGH : MUTED);
        fileStatus.setText(dirty ? "Unsaved changes" : "File  ·  " + storage.getFile().getFileName());
        fileStatus.setForeground(dirty ? MODERATE : MUTED);
        fileStatus.setToolTipText(storage.getFile().toString());
    }

    private final class StudentTableModel extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private final String[] headings = {"Student no.", "Name", "Average", "Attendance", "Risk level"};

        @Override public int getRowCount() { return students.size(); }
        @Override public int getColumnCount() { return headings.length; }
        @Override public String getColumnName(int column) { return headings[column]; }
        @Override public Class<?> getColumnClass(int column) {
            return column == 2 || column == 3 ? Double.class : String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            Student student = students.get(row);
            return switch (column) {
                case 0 -> student.getStudentNumber();
                case 1 -> student.getName();
                case 2 -> student.getAverageMark();
                case 3 -> student.getAttendance();
                case 4 -> assessment(student).getRiskLevelName();
                default -> throw new IndexOutOfBoundsException("Unknown table column " + column);
            };
        }
    }

    private final class RecordRenderer extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getTableCellRendererComponent(JTable source, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(source, value, selected, focus, row, column);
            setBorder(new EmptyBorder(0, 9, 0, 9));
            setHorizontalAlignment(column == 2 || column == 3 ? RIGHT : LEFT);
            setFont(source.getFont().deriveFont(column == 4 ? Font.BOLD : Font.PLAIN));
            if (value instanceof Double number) {
                setText(String.format(Locale.ROOT, column == 3 ? "%.2f%%" : "%.2f", number));
            }
            Color rowColor = row % 2 == 0 ? FIELD : SURFACE;
            setBackground(selected ? source.getSelectionBackground() : rowColor);
            setForeground(TEXT);
            if (column == 4) {
                Student student = students.get(source.convertRowIndexToModel(row));
                setForeground(riskColor(assessment(student).getRiskLevel()));
            }
            return this;
        }
    }

    private static RiskAssessment assessment(Student student) {
        return new RiskAssessment(student.getAverageMark(), student.getAttendance());
    }

    private static Color riskColor(int level) {
        return switch (level) {
            case RiskRule.HIGH -> HIGH;
            case RiskRule.MODERATE -> MODERATE;
            default -> LOW;
        };
    }

    private static String formatMark(double value) {
        String text = Double.toString(value);
        return text.endsWith(".0") ? text.substring(0, text.length() - 2) : text;
    }

    public static double[] parseMarks(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String[] items = text.split(",", -1);
        double[] marks = new double[items.length];
        for (int index = 0; index < items.length; index++) {
            marks[index] = parseAttendance(items[index]);
            if (Double.isNaN(marks[index])) {
                return null;
            }
        }
        return marks;
    }

    public static double parseAttendance(String text) {
        try {
            double value = Double.parseDouble(text.strip());
            return Double.isFinite(value) && value >= 0 && value <= 100 ? value : Double.NaN;
        } catch (NumberFormatException | NullPointerException exception) {
            return Double.NaN;
        }
    }

    private static JPanel surface(LayoutManager layout, int vertical, int horizontal) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(SURFACE);
        panel.setBorder(new EmptyBorder(vertical, horizontal, vertical, horizontal));
        return panel;
    }

    private static JPanel transparent(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        return panel;
    }

    private static JPanel actions(int alignment, JButton... buttons) {
        JPanel panel = transparent(new FlowLayout(alignment, 6, 0));
        for (JButton button : buttons) {
            panel.add(button);
        }
        return panel;
    }

    private static JLabel label(String text, int size, Color color, boolean bold) {
        JLabel label = new JLabel(text);
        label.setForeground(color);
        label.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        return label;
    }

    private static JPanel labeled(String text, JComponent field) {
        JPanel panel = transparent(new BorderLayout(0, 4));
        JLabel label = label(text, 12, MUTED, true);
        label.setLabelFor(field);
        panel.add(label, BorderLayout.NORTH);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private static JTextField textField(int columns) {
        JTextField field = new JTextField(columns);
        field.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        field.setBackground(FIELD);
        field.setForeground(TEXT);
        field.setCaretColor(TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(LINE),
            new EmptyBorder(8, 9, 8, 9)));
        return field;
    }

    private static JTextArea textArea(int rows, int columns) {
        JTextArea area = new JTextArea(rows, columns);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        area.setBackground(FIELD);
        area.setForeground(MUTED);
        area.setMargin(new Insets(9, 10, 9, 10));
        return area;
    }

    private static JScrollPane scrollPane(Component component) {
        JScrollPane scroll = new JScrollPane(component);
        scroll.setBorder(BorderFactory.createLineBorder(LINE));
        scroll.getViewport().setBackground(FIELD);
        return scroll;
    }

    private static JButton button(String text, boolean primary) {
        JButton button = new JButton(text) {
            private static final long serialVersionUID = 1L;

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D paint = (Graphics2D) graphics.create();
                paint.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color background = !isEnabled() ? SURFACE : primary ? ACCENT : FIELD;
                paint.setColor(getModel().isRollover() && isEnabled() ? background.brighter() : background);
                paint.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                if (!primary || isFocusOwner()) {
                    paint.setColor(isFocusOwner() ? TEXT : LINE);
                    paint.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                }
                paint.dispose();
                super.paintComponent(graphics);
            }
        };
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        button.setForeground(primary ? BACKGROUND : TEXT);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(9, 13, 9, 13));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        return button;
    }

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("No desktop display available. Run the console version with --console.");
            return;
        }
        SwingUtilities.invokeLater(() -> {
            JFrame window = new JFrame("Academic Risk Detection");
            RiskDashboard dashboard = new RiskDashboard();
            window.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
            window.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosing(WindowEvent event) {
                    if (dashboard.canClose()) {
                        window.dispose();
                    }
                }
            });
            window.setContentPane(dashboard);
            window.pack();
            window.setMinimumSize(new Dimension(960, 775));
            window.setLocationRelativeTo(null);
            window.setVisible(true);
        });
    }
}
