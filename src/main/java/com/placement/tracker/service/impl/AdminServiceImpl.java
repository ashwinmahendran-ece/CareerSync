package com.placement.tracker.service.impl;

import com.placement.tracker.request.MarkPlacedRequest;
import com.placement.tracker.request.UpdateEligibilityRequest;
import com.placement.tracker.dto.response.AdminDashboardResponse;
import com.placement.tracker.dto.response.PagedResponse;
import com.placement.tracker.dto.response.StudentProfileResponse;
import com.placement.tracker.entity.Student;
import com.placement.tracker.enums.ApplicationStatus;
import com.placement.tracker.exception.BadRequestException;
import com.placement.tracker.exception.ResourceNotFoundException;
import com.placement.tracker.repository.*;
import com.placement.tracker.service.AdminService;
import com.placement.tracker.service.NotificationService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AdminServiceImpl implements AdminService {

    private final StudentRepository studentRepository;
    private final PlacementDriveRepository driveRepository;
    private final CompanyRepository companyRepository;
    private final PlacementApplicationRepository applicationRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    @Cacheable("adminDashboard")
    public AdminDashboardResponse getDashboardStats() {
        long totalStudents = studentRepository.count();
        long placedStudents = studentRepository.countPlacedStudents();
        long unplacedEligible = studentRepository.countUnplacedEligibleStudents();
        long totalDrives = driveRepository.count();
        long activeDrives = driveRepository.findByStatus(
                com.placement.tracker.enums.DriveStatus.REGISTRATION_OPEN, PageRequest.of(0, 1)).getTotalElements();
        long totalCompanies = companyRepository.count();
        long totalApplications = applicationRepository.count();

        double placementPct = totalStudents == 0 ? 0.0
                : Math.round((placedStudents * 10000.0) / totalStudents) / 100.0;

        Double rawAvg = studentRepository.findAveragePlacedCtc();
        Double avgCtc = rawAvg == null ? null : Math.round(rawAvg * 100.0) / 100.0;
        Double highestCtc = studentRepository.findMaxPlacedCtc();

        Map<String, Long> placedByDept = new LinkedHashMap<>();
        for (Object[] row : studentRepository.countPlacedByDepartment()) {
            placedByDept.put((String) row[0], (Long) row[1]);
        }

        Map<String, Long> applicationsByStatus = new LinkedHashMap<>();
        for (Object[] row : applicationRepository.countAllByStatus()) {
            applicationsByStatus.put(((ApplicationStatus) row[0]).name(), (Long) row[1]);
        }

        return AdminDashboardResponse.builder()
                .totalStudents(totalStudents)
                .placedStudents(placedStudents)
                .unplacedEligibleStudents(unplacedEligible)
                .totalDrives(totalDrives)
                .activeDrives(activeDrives)
                .totalCompanies(totalCompanies)
                .totalApplications(totalApplications)
                .placementPercentage(placementPct)
                .averageCTC(avgCtc)
                .highestCTC(highestCtc)
                .placedByDepartment(placedByDept)
                .applicationsByStatus(applicationsByStatus)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<StudentProfileResponse> getAllStudents(String department, String batch,
                                                                 Boolean isPlaced, String search,
                                                                 String sortBy, String sortDir,
                                                                 int page, int size) {
        String safeSort = switch (sortBy == null ? "" : sortBy) {
            case "cgpa", "rollNumber", "department", "batch", "createdAt" -> sortBy;
            default -> "createdAt";
        };
        Sort sort = "asc".equalsIgnoreCase(sortDir) ? Sort.by(safeSort).ascending() : Sort.by(safeSort).descending();
        Page<Student> result = studentRepository.findWithFilters(
                blankToNull(department), blankToNull(batch), isPlaced, blankToNull(search),
                PageRequest.of(page, size, sort));
        return PagedResponse.from(result.map(this::toResponse));
    }

    @Override
    @Transactional(readOnly = true)
    public StudentProfileResponse getStudentById(Long studentId) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        return toResponse(student);
    }

    @Override
    @CacheEvict(value = {"adminDashboard", "userDetails"}, allEntries = true)
    public StudentProfileResponse updateEligibility(Long studentId, UpdateEligibilityRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));

        student.setIsPlacementEligible(request.getIsPlacementEligible());
        student = studentRepository.save(student);

        String title = Boolean.TRUE.equals(request.getIsPlacementEligible())
                ? "Placement Eligibility Restored" : "Placement Eligibility Revoked";
        String message = request.getReason() != null ? request.getReason()
                : "Your placement eligibility status has been updated by the placement office.";
        notificationService.sendNotification(student.getUser().getId(), title, message, "ELIGIBILITY_UPDATE", null);

        return toResponse(student);
    }

    @Override
    @CacheEvict(value = {"adminDashboard", "userDetails"}, allEntries = true)
    public StudentProfileResponse markStudentPlaced(Long studentId, MarkPlacedRequest request) {
        Student student = studentRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));

        if (Boolean.TRUE.equals(student.getIsPlaced())) {
            throw new BadRequestException("This student is already marked as placed.");
        }

        student.setIsPlaced(true);
        student.setPlacedCompany(request.getPlacedCompany());
        student.setPlacedCtc(request.getPlacedCtc());
        student.setPlacedDate(request.getPlacedDate() != null ? request.getPlacedDate() : LocalDate.now());
        student = studentRepository.save(student);

        notificationService.sendNotification(
                student.getUser().getId(),
                "Congratulations on Your Placement!",
                "You've been marked as placed at " + request.getPlacedCompany() + ".",
                "PLACEMENT_CONFIRMED", null);

        return toResponse(student);
    }

    @Override
    @Transactional(readOnly = true)
    public void exportStudentsToExcel(HttpServletResponse response) {
        List<Student> students = studentRepository.findAll();

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Students");

            CellStyle headerStyle = workbook.createCellStyle();
            org.apache.poi.ss.usermodel.Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            String[] headers = {"Roll No", "Name", "Email", "Department", "Batch", "CGPA",
                    "Backlogs", "Eligible", "Placed", "Company", "CTC (LPA)"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Student s : students) {
                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(s.getRollNumber());
                row.createCell(1).setCellValue(s.getUser().getName());
                row.createCell(2).setCellValue(s.getUser().getEmail());
                row.createCell(3).setCellValue(s.getDepartment());
                row.createCell(4).setCellValue(s.getBatch());
                row.createCell(5).setCellValue(s.getCgpa() == null ? 0 : s.getCgpa());
                row.createCell(6).setCellValue(s.getBacklogs() == null ? 0 : s.getBacklogs());
                row.createCell(7).setCellValue(Boolean.TRUE.equals(s.getIsPlacementEligible()) ? "Yes" : "No");
                row.createCell(8).setCellValue(Boolean.TRUE.equals(s.getIsPlaced()) ? "Yes" : "No");
                row.createCell(9).setCellValue(s.getPlacedCompany() == null ? "-" : s.getPlacedCompany());
                row.createCell(10).setCellValue(s.getPlacedCtc() == null ? 0 : s.getPlacedCtc());
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader("Content-Disposition", "attachment; filename=students_report.xlsx");

            try (OutputStream os = response.getOutputStream()) {
                workbook.write(os);
            }
        } catch (IOException ex) {
            log.error("Failed to generate students Excel export", ex);
            throw new RuntimeException("Failed to generate Excel report.", ex);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public void exportPlacementReportToPdf(HttpServletResponse response) {
        AdminDashboardResponse stats = getDashboardStats();
        List<Student> placedStudents = studentRepository.findAll().stream()
                .filter(s -> Boolean.TRUE.equals(s.getIsPlaced()))
                .toList();

        Document document = new Document(PageSize.A4, 36, 36, 54, 36);

        try {
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "attachment; filename=placement_report.pdf");

            PdfWriter.getInstance(document, response.getOutputStream());
            document.open();

            Font titleFont = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
            Font sectionFont = new Font(Font.FontFamily.HELVETICA, 13, Font.BOLD);
            Font normalFont = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);

            Paragraph title = new Paragraph("Placement Report", titleFont);
            title.setSpacingAfter(4);
            document.add(title);
            document.add(new Paragraph("Generated on: " + LocalDate.now(), normalFont));
            document.add(Chunk.NEWLINE);

            document.add(new Paragraph("Summary", sectionFont));
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(100);
            addSummaryRow(summaryTable, "Total Students", String.valueOf(stats.getTotalStudents()));
            addSummaryRow(summaryTable, "Placed Students", String.valueOf(stats.getPlacedStudents()));
            addSummaryRow(summaryTable, "Placement %", stats.getPlacementPercentage() + "%");
            addSummaryRow(summaryTable, "Total Drives", String.valueOf(stats.getTotalDrives()));
            addSummaryRow(summaryTable, "Total Companies", String.valueOf(stats.getTotalCompanies()));
            addSummaryRow(summaryTable, "Average CTC",
                    stats.getAverageCTC() == null ? "N/A" : stats.getAverageCTC() + " LPA");
            addSummaryRow(summaryTable, "Highest CTC",
                    stats.getHighestCTC() == null ? "N/A" : stats.getHighestCTC() + " LPA");
            document.add(summaryTable);
            document.add(Chunk.NEWLINE);

            document.add(new Paragraph("Placed Students", sectionFont));
            PdfPTable studentTable = new PdfPTable(5);
            studentTable.setWidthPercentage(100);
            studentTable.setWidths(new float[]{2, 3, 2, 3, 2});
            addHeaderCell(studentTable, "Roll No");
            addHeaderCell(studentTable, "Name");
            addHeaderCell(studentTable, "Dept");
            addHeaderCell(studentTable, "Company");
            addHeaderCell(studentTable, "CTC (LPA)");

            for (Student s : placedStudents) {
                studentTable.addCell(new PdfPCell(new Phrase(s.getRollNumber(), normalFont)));
                studentTable.addCell(new PdfPCell(new Phrase(s.getUser().getName(), normalFont)));
                studentTable.addCell(new PdfPCell(new Phrase(s.getDepartment(), normalFont)));
                studentTable.addCell(new PdfPCell(new Phrase(
                        s.getPlacedCompany() == null ? "-" : s.getPlacedCompany(), normalFont)));
                studentTable.addCell(new PdfPCell(new Phrase(
                        s.getPlacedCtc() == null ? "-" : s.getPlacedCtc().toString(), normalFont)));
            }
            document.add(studentTable);

            document.close();
        } catch (DocumentException | IOException ex) {
            log.error("Failed to generate placement PDF report", ex);
            throw new RuntimeException("Failed to generate PDF report.", ex);
        }
    }

    private void addSummaryRow(PdfPTable table, String label, String value) {
        Font labelFont = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD);
        Font valueFont = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);
        table.addCell(new PdfPCell(new Phrase(label, labelFont)));
        table.addCell(new PdfPCell(new Phrase(value, valueFont)));
    }

    private void addHeaderCell(PdfPTable table, String text) {
        Font font = new Font(Font.FontFamily.HELVETICA, 10, Font.BOLD, BaseColor.WHITE);
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(new BaseColor(79, 70, 229));
        table.addCell(cell);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }

    private StudentProfileResponse toResponse(Student s) {
        return StudentProfileResponse.builder()
                .id(s.getId())
                .userId(s.getUser().getId())
                .name(s.getUser().getName())
                .email(s.getUser().getEmail())
                .rollNumber(s.getRollNumber())
                .department(s.getDepartment())
                .course(s.getCourse())
                .graduationYear(s.getGraduationYear())
                .batch(s.getBatch())
                .semester(s.getSemester())
                .cgpa(s.getCgpa())
                .tenthPercentage(s.getTenthPercentage())
                .twelfthPercentage(s.getTwelfthPercentage())
                .backlogs(s.getBacklogs())
                .phoneNumber(s.getPhoneNumber())
                .dateOfBirth(s.getDateOfBirth())
                .gender(s.getGender())
                .address(s.getAddress())
                .linkedinUrl(s.getLinkedinUrl())
                .githubUrl(s.getGithubUrl())
                .portfolioUrl(s.getPortfolioUrl())
                .resumeUrl(s.getResumeUrl())
                .skills(s.getSkills())
                .isPlacementEligible(s.getIsPlacementEligible())
                .isPlaced(s.getIsPlaced())
                .placedCompany(s.getPlacedCompany())
                .placedCtc(s.getPlacedCtc())
                .placedDate(s.getPlacedDate())
                .profilePicture(s.getUser().getProfilePicture())
                .createdAt(s.getCreatedAt())
                .build();
    }
}
