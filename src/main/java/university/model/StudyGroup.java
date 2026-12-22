package university.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StudyGroup {

    private final int id;
    private final String name;
    private final List<Integer> studentIds = new ArrayList<>();

    public StudyGroup(int id, String name) {
        this.id = id;
        this.name = name;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public List<Integer> getStudentIds() {
        return Collections.unmodifiableList(studentIds);
    }

    public int getStudentCount() {
        return studentIds.size();
    }

    public boolean containsStudent(int studentId) {
        return studentIds.contains(studentId);
    }

    public void addStudent(int studentId) {
        if (!studentIds.contains(studentId)) {
            studentIds.add(studentId);
        }
    }
}
