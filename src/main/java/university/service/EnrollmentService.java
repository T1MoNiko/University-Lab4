package university.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import university.config.ApplicationConfig;
import university.model.Enrollment;
import university.monitoring.EnrollmentMetrics;
import university.repository.Repository;
import university.repository.UniversityRepository;

public class EnrollmentService {

    private static final Logger logger =
            LoggerFactory.getLogger(EnrollmentService.class);

    private final Repository repository;
    private final ApplicationConfig config;

    public EnrollmentService(Repository repository) {
        this(repository, new ApplicationConfig(3, 2, "default-dev"));
    }

    public EnrollmentService(Repository repository, ApplicationConfig config) {
        if (repository == null) {
            throw new IllegalArgumentException("Repository must not be null");
        }
        if (config == null) {
            throw new IllegalArgumentException("ApplicationConfig must not be null");
        }
        this.repository = repository;
        this.config = config;
    }

    public void enroll(Enrollment enrollment) {
        EnrollmentMetrics.recordAttempt();

        try {
            validateEnrollment(enrollment);
            rejectDuplicate(enrollment);
            rejectDisciplineLimit(enrollment);
            rejectCourseCapacity(enrollment);
            repository.save(enrollment);
        } catch (RuntimeException exception) {
            EnrollmentMetrics.recordError();
            throw exception;
        }

        EnrollmentMetrics.recordSuccess();

        logger.info(
                "Student {} successfully enrolled in course {}",
                enrollment.getStudent().getId(),
                enrollment.getCourse().getId()
        );
    }

    public ApplicationConfig getConfig() {
        return config;
    }

    private void validateEnrollment(Enrollment enrollment) {
        if (enrollment == null) {
            logger.error("Enrollment failed: enrollment is null");
            throw new IllegalArgumentException("Enrollment must not be null");
        }

        if (enrollment.getStudent() == null) {
            logger.error("Enrollment failed: student is null");
            throw new IllegalArgumentException("Student must not be null");
        }

        if (enrollment.getCourse() == null) {
            logger.error("Enrollment failed: course is null");
            throw new IllegalArgumentException("Course must not be null");
        }

        if (enrollment.getStudent().getId() <= 0 || enrollment.getCourse().getId() <= 0) {
            logger.error("Enrollment failed: identifiers must be positive");
            throw new IllegalArgumentException("Student and course identifiers must be positive");
        }

        if (isBlank(enrollment.getStudent().getName()) || isBlank(enrollment.getCourse().getName())) {
            logger.error("Enrollment failed: names must not be empty");
            throw new IllegalArgumentException("Student and course names must not be empty");
        }
    }

    private void rejectDuplicate(Enrollment enrollment) {
        for (Enrollment existingEnrollment : repository.findAll()) {
            boolean sameStudent =
                    existingEnrollment.getStudent().getId()
                            == enrollment.getStudent().getId();

            boolean sameCourse =
                    existingEnrollment.getCourse().getId()
                            == enrollment.getCourse().getId();

            if (sameStudent && sameCourse) {
                EnrollmentMetrics.recordDuplicate();

                logger.warn(
                        "Rejected duplicate enrollment: student {} is already enrolled in course {}",
                        enrollment.getStudent().getId(),
                        enrollment.getCourse().getId()
                );

                throw new IllegalStateException(
                        "Student is already enrolled in this course"
                );
            }
        }
    }

    private void rejectDisciplineLimit(Enrollment enrollment) {
        int currentDisciplines = 0;
        for (Enrollment existingEnrollment : repository.findAll()) {
            if (existingEnrollment.getStudent().getId() == enrollment.getStudent().getId()) {
                currentDisciplines++;
            }
        }

        if (currentDisciplines >= config.getMaxDisciplinesPerStudent()) {
            EnrollmentMetrics.recordDisciplineLimit();

            logger.warn(
                    "Rejected enrollment: student {} already has {} disciplines, limit is {}",
                    enrollment.getStudent().getId(),
                    currentDisciplines,
                    config.getMaxDisciplinesPerStudent()
            );

            throw new IllegalStateException(
                    "Student exceeded the maximum number of disciplines"
            );
        }
    }

    private void rejectCourseCapacity(Enrollment enrollment) {
        int enrolledStudents = countStudentsInCourse(enrollment.getCourse().getId());
        if (enrolledStudents >= config.getMaxStudentsPerGroup()) {
            EnrollmentMetrics.recordGroupOverflow();

            logger.warn(
                    "Rejected enrollment: course {} has no free seats, enrolled={}, limit={}",
                    enrollment.getCourse().getId(),
                    enrolledStudents,
                    config.getMaxStudentsPerGroup()
            );

            throw new IllegalStateException(
                    "No available seats in the group"
            );
        }
    }

    private int countStudentsInCourse(int courseId) {
        if (repository instanceof UniversityRepository universityRepository) {
            return universityRepository.countStudentsInCourse(courseId);
        }

        int count = 0;
        for (Enrollment existingEnrollment : repository.findAll()) {
            if (existingEnrollment.getCourse().getId() == courseId) {
                count++;
            }
        }
        return count;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
