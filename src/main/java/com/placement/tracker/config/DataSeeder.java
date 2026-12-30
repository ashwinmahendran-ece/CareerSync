package com.placement.tracker.config;

import com.placement.tracker.entity.*;
import com.placement.tracker.enums.DriveStatus;
import com.placement.tracker.enums.Role;
import com.placement.tracker.enums.VerificationStatus;
import com.placement.tracker.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final AdminRepository adminRepository;
    private final StudentRepository studentRepository;
    private final CompanyRepository companyRepository;
    private final PlacementDriveRepository driveRepository;
    private final SystemSettingRepository settingRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.seed.enabled:true}")
    private boolean seedEnabled;

    @Override
    @Transactional
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        seedSystemSettings();
        User adminUser = seedDefaultAdmin();
        seedDefaultStudent();
        seedCompaniesAndDrives(adminUser);
    }

    private void seedSystemSettings() {
        List<SystemSetting> defaults = List.of(
                SystemSetting.builder()
                        .settingKey("MAX_OFFERS_PER_STUDENT")
                        .settingValue("1")
                        .description("Maximum number of offers a student can accept")
                        .build(),
                SystemSetting.builder()
                        .settingKey("ALLOW_DREAM_OFFER_AFTER_PLACEMENT")
                        .settingValue("true")
                        .description("Whether placed students can apply to higher-CTC dream drives")
                        .build(),
                SystemSetting.builder()
                        .settingKey("DREAM_OFFER_MIN_MULTIPLIER")
                        .settingValue("1.5")
                        .description("Minimum CTC multiplier over current placed CTC for dream drives")
                        .build(),
                SystemSetting.builder()
                        .settingKey("REQUIRE_VERIFIED_EMAIL_TO_APPLY")
                        .settingValue("false")
                        .description("Require email verification before students can apply to drives")
                        .build()
        );
        for (SystemSetting s : defaults) {
            if (settingRepository.findBySettingKey(s.getSettingKey()).isEmpty()) {
                settingRepository.save(s);
            }
        }
    }

    private User seedDefaultAdmin() {
        return userRepository.findByEmail("admin@placementtracker.com").orElseGet(() -> {
            User user = userRepository.save(User.builder()
                    .name("Placement Officer")
                    .email("admin@placementtracker.com")
                    .password(passwordEncoder.encode("Admin@1234"))
                    .role(Role.ROLE_ADMIN)
                    .isEmailVerified(true)
                    .isActive(true)
                    .build());
            adminRepository.save(Admin.builder()
                    .user(user)
                    .employeeId("EMP-TPO-001")
                    .designation("Training & Placement Officer")
                    .department("Placement Cell")
                    .phoneNumber("+91-9800000001")
                    .build());
            log.info("Seeded default admin account: admin@placementtracker.com");
            return user;
        });
    }

    private void seedDefaultStudent() {
        if (userRepository.findByEmail("student@placementtracker.com").isPresent()) {
            return;
        }
        User user = userRepository.save(User.builder()
                .name("Aarav Sharma")
                .email("student@placementtracker.com")
                .password(passwordEncoder.encode("Student@1234"))
                .role(Role.ROLE_STUDENT)
                .isEmailVerified(true)
                .isActive(true)
                .build());
        studentRepository.save(Student.builder()
                .user(user)
                .rollNumber("CS2026001")
                .department("CSE")
                .course("B.Tech")
                .graduationYear(2026)
                .batch("2022-2026")
                .semester(7)
                .cgpa(8.6)
                .tenthPercentage(92.0)
                .twelfthPercentage(90.5)
                .backlogs(0)
                .phoneNumber("+91-9800000002")
                .skills("Java, Spring Boot, React, TypeScript, MySQL")
                .isPlacementEligible(true)
                .build());
        log.info("Seeded default student account: student@placementtracker.com");
    }

    private void seedCompaniesAndDrives(User adminUser) {
        if (companyRepository.count() > 0) {
            return;
        }
        Company acme = companyRepository.save(Company.builder()
                .name("Acme Cloud Systems")
                .industry("Cloud & SaaS")
                .headquarters("Bengaluru")
                .websiteUrl("https://acmecloud.example.com")
                .description("Enterprise cloud infrastructure and developer tooling.")
                .contactPerson("Priya Nair")
                .contactEmail("priya.nair@acmecloud.example.com")
                .contactPhone("+91-9800001111")
                .recruiterDesignation("Campus Lead")
                .companySize("1000-5000")
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedBy(adminUser)
                .verifiedAt(LocalDateTime.now())
                .build());

        Company nova = companyRepository.save(Company.builder()
                .name("Nova FinTech")
                .industry("FinTech")
                .headquarters("Hyderabad")
                .websiteUrl("https://novafintech.example.com")
                .description("High-throughput payment and lending platform.")
                .contactPerson("Rohan Mehta")
                .contactEmail("rohan@novafintech.example.com")
                .contactPhone("+91-9800002222")
                .recruiterDesignation("Talent Acquisition Manager")
                .companySize("500-1000")
                .verificationStatus(VerificationStatus.VERIFIED)
                .verifiedBy(adminUser)
                .verifiedAt(LocalDateTime.now())
                .build());

        driveRepository.save(PlacementDrive.builder()
                .company(acme)
                .jobRole("Software Engineer - Backend")
                .jobDescription("Design and build distributed microservices in Java & Spring Boot.")
                .jobType("FULL_TIME")
                .location("Bengaluru")
                .ctcOffered(14.5)
                .minCgpa(7.5)
                .maxBacklogs(0)
                .eligibleDepartments("CSE,IT,ECE")
                .eligibleBatches("2022-2026")
                .eligibleCourses("B.Tech,M.Tech")
                .applicationStartDate(LocalDate.now().minusDays(2))
                .registrationDeadline(LocalDate.now().plusDays(30))
                .driveDate(LocalDate.now().plusDays(35))
                .skillsRequired("Java, Spring Boot, SQL, REST APIs")
                .roundsInfo("Online Assessment -> Technical Round 1 -> Technical Round 2 -> HR")
                .requiredDocuments("RESUME,TRANSCRIPT")
                .status(DriveStatus.REGISTRATION_OPEN)
                .createdBy(adminUser)
                .build());

        driveRepository.save(PlacementDrive.builder()
                .company(nova)
                .jobRole("Full Stack Developer Intern")
                .jobDescription("6-month internship with PPO opportunity working on React & Java.")
                .jobType("INTERNSHIP")
                .location("Hyderabad")
                .ctcOffered(12.0)
                .stipend(50000.0)
                .minCgpa(7.0)
                .maxBacklogs(1)
                .eligibleDepartments("ALL")
                .eligibleBatches("2022-2026")
                .applicationStartDate(LocalDate.now().minusDays(1))
                .registrationDeadline(LocalDate.now().plusDays(25))
                .driveDate(LocalDate.now().plusDays(28))
                .skillsRequired("TypeScript, React, Java, Git")
                .roundsInfo("Coding Test -> Technical Interview -> HR")
                .requiredDocuments("RESUME")
                .status(DriveStatus.REGISTRATION_OPEN)
                .createdBy(adminUser)
                .build());
    }
}
