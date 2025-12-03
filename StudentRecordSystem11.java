import java.io.*;
import java.util.*;

/*
 Single-file Java implementation of the Student Record Management System
 Requirements implemented:
  - Abstract Person class
  - Student extends Person
  - RecordActions interface
  - StudentManager implements RecordActions
  - Custom StudentNotFoundException
  - File I/O using BufferedReader/BufferedWriter to "students.txt"
  - Multithreading: Loader implements Runnable to simulate loading
  - Sorting by marks (descending) using Comparator
  - Iterator used for display
  - Menu-driven console application

 To run:
  javac StudentRecordSystem11.java
  java StudentRecordSystem11
*/

// Abstract Person class
abstract class Person {
    protected String name;
    protected String email;

    public Person(String name, String email) {
        this.name = name;
        this.email = email;
    }

    public abstract void displayInfo();

    public String getName() { return name; }
    public String getEmail() { return email; }
}

// Student class
class Student extends Person {
    private int rollNo;
    private String course;
    private double marks;
    private String grade;

    public Student(int rollNo, String name, String email, String course, double marks) {
        super(name, email);
        this.rollNo = rollNo;
        this.course = course;
        setMarks(marks);
        calculateGrade();
    }

    public int getRollNo() { return rollNo; }
    public String getCourse() { return course; }
    public double getMarks() { return marks; }
    public String getGrade() { return grade; }

    public void setCourse(String course) { this.course = course; }
    public void setMarks(double marks) {
        if (marks < 0 || marks > 100) throw new IllegalArgumentException("Marks must be between 0 and 100");
        this.marks = marks;
        calculateGrade();
    }

    public void setName(String name) { this.name = name; }
    public void setEmail(String email) { this.email = email; }

    public void calculateGrade() {
        if (marks >= 85) grade = "A";
        else if (marks >= 70) grade = "B";
        else if (marks >= 50) grade = "C";
        else grade = "F";
    }

    @Override
    public void displayInfo() {
        System.out.println("Roll No: " + rollNo);
        System.out.println("Name: " + name);
        System.out.println("Email: " + email);
        System.out.println("Course: " + course);
        System.out.println("Marks: " + marks);
        System.out.println("Grade: " + grade);
        System.out.println("----------------------------");
    }

    public String toFileString() {
        return rollNo + "|" + escape(name) + "|" + escape(email) + "|" +
                escape(course) + "|" + marks + "|" + grade;
    }

    public static Student fromFileString(String line) {
        String[] parts = line.split("\\|", -1);
        if (parts.length < 6) return null;
        try {
            int r = Integer.parseInt(parts[0]);
            String name = unescape(parts[1]);
            String email = unescape(parts[2]);
            String course = unescape(parts[3]);
            double marks = Double.parseDouble(parts[4]);
            return new Student(r, name, email, course, marks);
        } catch (Exception e) {
            return null;
        }
    }

    private static String escape(String s) { return s.replace("|", "\\|"); }
    private static String unescape(String s) { return s.replace("\\|", "|"); }
}

// Custom Exception
class StudentNotFoundException extends Exception {
    public StudentNotFoundException(String message) { super(message); }
}

// RecordActions interface
interface RecordActions {
    void addStudent(Student s) throws Exception;
    void deleteStudentByName(String name) throws StudentNotFoundException;
    void updateStudent(int rollNo) throws StudentNotFoundException;
    Student searchStudentByName(String name) throws StudentNotFoundException;
    List<Student> viewAllStudents();
    void saveToFile() throws IOException;
}

// Loader Thread
class Loader implements Runnable {
    private String message;
    private int millis;
    private volatile boolean running = true;

    public Loader(String message, int millis) {
        this.message = message;
        this.millis = millis;
    }

    public void stop() { running = false; }

    @Override
    public void run() {
        System.out.print(message);
        int dots = 0;
        try {
            while (running) {
                System.out.print(".");
                System.out.flush();
                Thread.sleep(millis);
                if (++dots % 10 == 0) {
                    System.out.print("\r");
                    for (int i = 0; i < message.length() + 10; i++) System.out.print(" ");
                    System.out.print("\r" + message);
                }
            }
        } catch (InterruptedException ignored) {}
        System.out.println();
    }
}

// StudentManager
class StudentManager implements RecordActions {
    private List<Student> students = new ArrayList<>();
    private Map<Integer, Student> studentMap = new HashMap<>();
    private final File storageFile;

    public StudentManager(String filename) {
        this.storageFile = new File(filename);
        loadFromFile();
    }

    private void loadFromFile() {
        if (!storageFile.exists()) return;
        try (BufferedReader br = new BufferedReader(new FileReader(storageFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                Student s = Student.fromFileString(line);
                if (s != null) {
                    students.add(s);
                    studentMap.put(s.getRollNo(), s);
                }
            }
        } catch (IOException ignored) {}
    }

    @Override
    public synchronized void addStudent(Student s) throws Exception {
        if (studentMap.containsKey(s.getRollNo()))
            throw new Exception("Duplicate roll number: " + s.getRollNo());
        students.add(s);
        studentMap.put(s.getRollNo(), s);
    }

    @Override
    public synchronized void deleteStudentByName(String name) throws StudentNotFoundException {
        Iterator<Student> it = students.iterator();
        while (it.hasNext()) {
            Student s = it.next();
            if (s.getName().equalsIgnoreCase(name)) {
                it.remove();
                studentMap.remove(s.getRollNo());
                return;
            }
        }
        throw new StudentNotFoundException("Student '" + name + "' not found.");
    }

    @Override
    public synchronized void updateStudent(int rollNo) throws StudentNotFoundException {
        Student s = studentMap.get(rollNo);
        if (s == null) throw new StudentNotFoundException("Roll No " + rollNo + " not found.");

        Scanner sc = new Scanner(System.in);

        System.out.print("New Name (blank=skip): ");
        String name = sc.nextLine().trim();
        if (!name.isEmpty()) s.setName(name);

        System.out.print("New Email (blank=skip): ");
        String email = sc.nextLine().trim();
        if (!email.isEmpty()) s.setEmail(email);

        System.out.print("New Course (blank=skip): ");
        String course = sc.nextLine().trim();
        if (!course.isEmpty()) s.setCourse(course);

        System.out.print("New Marks (blank=skip): ");
        String m = sc.nextLine().trim();
        if (!m.isEmpty()) {
            try { s.setMarks(Double.parseDouble(m)); }
            catch (Exception ignored) {}
        }

        System.out.println("Updated successfully.");
    }

    @Override
    public synchronized Student searchStudentByName(String name)
            throws StudentNotFoundException {

        for (Student s : students)
            if (s.getName().equalsIgnoreCase(name))
                return s;

        throw new StudentNotFoundException("Student '" + name + "' not found.");
    }

    @Override
    public synchronized List<Student> viewAllStudents() {
        return new ArrayList<>(students);
    }

    @Override
    public synchronized void saveToFile() throws IOException {
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(storageFile))) {
            for (Student s : students) {
                bw.write(s.toFileString());
                bw.newLine();
            }
        }
    }

    public synchronized void sortByMarksDesc() {
        students.sort(Comparator.comparingDouble(Student::getMarks).reversed());
    }
}

// ---- MAIN CLASS (renamed here) ----
public class StudentRecordSystem11 {

    private static final String STORAGE = "students.txt";
    private final StudentManager manager = new StudentManager(STORAGE);
    private final Scanner sc = new Scanner(System.in);

    private void showMenu() {
        System.out.println("===== Capstone Student Menu =====");
        System.out.println("1. Add Student");
        System.out.println("2. View All Students");
        System.out.println("3. Search by Name");
        System.out.println("4. Delete by Name");
        System.out.println("5. Sort by Marks");
        System.out.println("6. Update Student");
        System.out.println("7. Save & Exit");
        System.out.print("Enter choice: ");
    }

    private void addStudentFlow() {
        try {
            System.out.print("Enter Roll No: ");
            int roll = Integer.parseInt(sc.nextLine());
            System.out.print("Enter Name: ");
            String name = sc.nextLine();
            System.out.print("Enter Email: ");
            String email = sc.nextLine();
            System.out.print("Enter Course: ");
            String course = sc.nextLine();
            System.out.print("Enter Marks: ");
            double marks = Double.parseDouble(sc.nextLine());

            Loader l = new Loader("Adding student", 200);
            Thread t = new Thread(l);
            t.start();
            Thread.sleep(700);
            manager.addStudent(new Student(roll, name, email, course, marks));
            l.stop();
            t.interrupt();

            System.out.println("Student added.");
        } catch (Exception e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void viewAllFlow() {
        List<Student> list = manager.viewAllStudents();
        if (list.isEmpty()) {
            System.out.println("No students.");
            return;
        }
        for (Student s : list) s.displayInfo();
    }

    private void searchFlow() {
        System.out.print("Enter name: ");
        String name = sc.nextLine();
        try {
            Student s = manager.searchStudentByName(name);
            s.displayInfo();
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private void deleteFlow() {
        System.out.print("Enter name: ");
        String name = sc.nextLine();
        try {
            Loader l = new Loader("Deleting", 200);
            Thread t = new Thread(l);
            t.start();
            Thread.sleep(500);
            manager.deleteStudentByName(name);
            l.stop();
            t.interrupt();
            System.out.println("Deleted.");
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private void sortFlow() {
        manager.sortByMarksDesc();
        System.out.println("Sorted by marks:");
        viewAllFlow();
    }

    private void updateFlow() {
        System.out.print("Enter rollNo: ");
        try {
            int roll = Integer.parseInt(sc.nextLine());
            manager.updateStudent(roll);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
    }

    private void saveFlow() {
        try {
            Loader l = new Loader("Saving", 150);
            Thread t = new Thread(l);
            t.start();
            Thread.sleep(800);
            manager.saveToFile();
            l.stop();
            t.interrupt();
            System.out.println("Saved. Goodbye!");
        } catch (Exception e) {
            System.out.println("Save failed.");
        }
    }

    public void run() {
        boolean exit = false;

        while (!exit) {
            showMenu();
            String ch = sc.nextLine();
            switch (ch) {
                case "1": addStudentFlow(); break;
                case "2": viewAllFlow(); break;
                case "3": searchFlow(); break;
                case "4": deleteFlow(); break;
                case "5": sortFlow(); break;
                case "6": updateFlow(); break;
                case "7": saveFlow(); exit = true; break;
                default: System.out.println("Invalid choice.");
            }
        }
    }

    public static void main(String[] args) {
        new StudentRecordSystem11().run();
    }
}
