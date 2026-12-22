package university.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import university.config.ApplicationConfig;
import university.model.Course;
import university.model.Enrollment;
import university.model.Student;
import university.model.StudyGroup;
import university.monitoring.EnrollmentMetrics;
import university.repository.UniversityRepository;
import university.security.EnrollmentAccess;

import java.util.ArrayList;
import java.util.List;

public class UniversityService {

    private static final Logger logger = LoggerFactory.getLogger(UniversityService.class);

    private final UniversityRepository repository;
    private final ApplicationConfig config;
    private final EnrollmentService enrollmentService;

    public UniversityService(UniversityRepository repository, ApplicationConfig config) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository must not be null");
        }
        if (config == null) {
            throw new IllegalArgumentException("ApplicationConfig must not be null");
        }
        this.repository = repository;
        this.config = config;
        this.enrollmentService = new EnrollmentService(repository, config);
    }

    public Student createStudent(int id, String name) {
        EnrollmentMetrics.recordOperation();
        try {
            validateIdAndName(id, name, "Student");
            if (repository.findStudent(id).isPresent()) {
                throw new IllegalStateException("Student already exists: " + id);
            }
            Student student = new Student(id, name.trim());
            repository.saveStudent(student);
            EnrollmentMetrics.recordOperationSuccess();
            logger.info("Created student {} ({})", id, name);
            return student;
        } catch (RuntimeException exception) {
            failOperation("create student", exception);
            throw exception;
        }
    }

    public StudyGroup createGroup(int id, String name) {
        EnrollmentMetrics.recordOperation();
        try {
            validateIdAndName(id, name, "Group");
            if (repository.findGroup(id).isPresent()) {
                throw new IllegalStateException("Group already exists: " + id);
            }
            StudyGroup group = new StudyGroup(id, name.trim());
            repository.saveGroup(group);
            EnrollmentMetrics.recordOperationSuccess();
            logger.info("Created study group {} ({})", id, name);
            return group;
        } catch (RuntimeException exception) {
            failOperation("create group", exception);
            throw exception;
        }
    }

    public Course createCourse(int id, String name) {
        EnrollmentMetrics.recordOperation();
        try {
            validateIdAndName(id, name, "Course");
            if (repository.findCourse(id).isPresent()) {
                throw new IllegalStateException("Course already exists: " + id);
            }
            Course course = new Course(id, name.trim());
            repository.saveCourse(course);
            EnrollmentMetrics.recordOperationSuccess();
            logger.info("Created course {} ({})", id, name);
            return course;
        } catch (RuntimeException exception) {
            failOperation("create course", exception);
            throw exception;
        }
    }

    public void addStudentToGroup(int studentId, int groupId) {
        EnrollmentMetrics.recordOperation();
        try {
            Student student = requireStudent(studentId);
            StudyGroup group = requireGroup(groupId);

            if (student.getGroupId() != null) {
                throw new IllegalStateException("Student is already assigned to a group");
            }

            if (group.getStudentCount() >= config.getMaxStudentsPerGroup()) {
                EnrollmentMetrics.recordGroupOverflow();
                logger.warn(
                        "Rejected adding student {} to group {}: group is full, students={}, limit={}",
                        studentId,
                        groupId,
                        group.getStudentCount(),
                        config.getMaxStudentsPerGroup()
                );
                throw new IllegalStateException("Study group has reached the maximum number of students");
            }

            group.addStudent(studentId);
            student.setGroupId(groupId);
            EnrollmentMetrics.recordOperationSuccess();
            logger.info("Added student {} to group {}", studentId, groupId);
        } catch (RuntimeException exception) {
            failOperation("add student to group", exception);
            throw exception;
        }
    }

    public void enrollStudent(int studentId, int courseId, String accessKey) {
        boolean enrollmentStarted = false;
        try {
            EnrollmentAccess.validate(accessKey);
            Student student = requireStudent(studentId);
            Course course = requireCourse(courseId);

            if (student.getGroupId() == null) {
                logger.error("Enrollment failed: student {} is not assigned to a group", studentId);
                throw new IllegalArgumentException("Student must belong to a study group");
            }

            enrollmentStarted = true;
            enrollmentService.enroll(new Enrollment(student, course));
        } catch (RuntimeException exception) {
            if (!enrollmentStarted) {
                EnrollmentMetrics.recordOperation();
                EnrollmentMetrics.recordOperationFailure();
                EnrollmentMetrics.recordFailure();
            }
            logger.error(
                    "Enrollment operation failed for student {} and course {}: {}",
                    studentId,
                    courseId,
                    exception.getMessage()
            );
            throw exception;
        }
    }

    public List<Enrollment> listEnrollments() {
        EnrollmentMetrics.recordOperation();
        List<Enrollment> enrollments = repository.findAll();
        EnrollmentMetrics.recordOperationSuccess();
        logger.info("Listed {} enrollments", enrollments.size());
        return enrollments;
    }

    public List<Enrollment> listStudentEnrollments(int studentId) {
        EnrollmentMetrics.recordOperation();
        try {
            requireStudent(studentId);
            List<Enrollment> enrollments = repository.findByStudent(studentId);
            EnrollmentMetrics.recordOperationSuccess();
            return enrollments;
        } catch (RuntimeException exception) {
            failOperation("list student enrollments", exception);
            throw exception;
        }
    }

    public int getGroupStudentCount(int groupId) {
        EnrollmentMetrics.recordOperation();
        try {
            int count = requireGroup(groupId).getStudentCount();
            EnrollmentMetrics.recordOperationSuccess();
            return count;
        } catch (RuntimeException exception) {
            failOperation("get group student count", exception);
            throw exception;
        }
    }

    public int getFreeSeatsInGroup(int groupId) {
        EnrollmentMetrics.recordOperation();
        try {
            int freeSeats = config.getMaxStudentsPerGroup() - requireGroup(groupId).getStudentCount();
            EnrollmentMetrics.recordOperationSuccess();
            logger.info("Group {} has {} free seats", groupId, freeSeats);
            return freeSeats;
        } catch (RuntimeException exception) {
            failOperation("get free seats", exception);
            throw exception;
        }
    }

    public int getFreeSeatsInCourse(int courseId) {
        EnrollmentMetrics.recordOperation();
        try {
            requireCourse(courseId);
            int freeSeats = config.getMaxStudentsPerGroup() - repository.countStudentsInCourse(courseId);
            EnrollmentMetrics.recordOperationSuccess();
            return freeSeats;
        } catch (RuntimeException exception) {
            failOperation("get free seats in course", exception);
            throw exception;
        }
    }

    public ApplicationConfig getConfig() {
        return config;
    }

    public UniversityRepository getRepository() {
        return repository;
    }

    public List<String> describeEnrollments() {
        List<String> lines = new ArrayList<>();
        for (Enrollment enrollment : repository.findAll()) {
            lines.add(
                    enrollment.getStudent().getName()
                            + " -> "
                            + enrollment.getCourse().getName()
            );
        }
        return lines;
    }

    private Student requireStudent(int studentId) {
        return repository.findStudent(studentId)
                .orElseThrow(() -> new IllegalArgumentException("Student not found: " + studentId));
    }

    private StudyGroup requireGroup(int groupId) {
        return repository.findGroup(groupId)
                .orElseThrow(() -> new IllegalArgumentException("Group not found: " + groupId));
    }

    private Course requireCourse(int courseId) {
        return repository.findCourse(courseId)
                .orElseThrow(() -> new IllegalArgumentException("Course not found: " + courseId));
    }

    private void validateIdAndName(int id, String name, String entity) {
        if (id <= 0) {
            throw new IllegalArgumentException(entity + " id must be positive");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(entity + " name must not be empty");
        }
    }

    private void failOperation(String operation, RuntimeException exception) {
        EnrollmentMetrics.recordOperationFailure();
        EnrollmentMetrics.recordFailure();
        logger.error("Operation failed: {}: {}", operation, exception.getMessage());
    }
}
