package university.repository;

import university.model.Course;
import university.model.Enrollment;
import university.model.Student;
import university.model.StudyGroup;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class UniversityRepository implements Repository {

    private final Map<Integer, Student> students = new LinkedHashMap<>();
    private final Map<Integer, StudyGroup> groups = new LinkedHashMap<>();
    private final Map<Integer, Course> courses = new LinkedHashMap<>();
    private final List<Enrollment> enrollments = new ArrayList<>();

    public void saveStudent(Student student) {
        students.put(student.getId(), student);
    }

    public Optional<Student> findStudent(int studentId) {
        return Optional.ofNullable(students.get(studentId));
    }

    public List<Student> findAllStudents() {
        return new ArrayList<>(students.values());
    }

    public void saveGroup(StudyGroup group) {
        groups.put(group.getId(), group);
    }

    public Optional<StudyGroup> findGroup(int groupId) {
        return Optional.ofNullable(groups.get(groupId));
    }

    public List<StudyGroup> findAllGroups() {
        return new ArrayList<>(groups.values());
    }

    public void saveCourse(Course course) {
        courses.put(course.getId(), course);
    }

    public Optional<Course> findCourse(int courseId) {
        return Optional.ofNullable(courses.get(courseId));
    }

    public List<Course> findAllCourses() {
        return new ArrayList<>(courses.values());
    }

    @Override
    public void save(Enrollment enrollment) {
        enrollments.add(enrollment);
    }

    @Override
    public List<Enrollment> findAll() {
        return new ArrayList<>(enrollments);
    }

    public List<Enrollment> findByStudent(int studentId) {
        List<Enrollment> result = new ArrayList<>();
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getStudent().getId() == studentId) {
                result.add(enrollment);
            }
        }
        return result;
    }

    public int countStudentsInCourse(int courseId) {
        int count = 0;
        for (Enrollment enrollment : enrollments) {
            if (enrollment.getCourse().getId() == courseId) {
                count++;
            }
        }
        return count;
    }
}
