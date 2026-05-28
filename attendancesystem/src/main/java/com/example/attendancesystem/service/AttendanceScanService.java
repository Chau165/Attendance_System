package com.example.attendancesystem.service;

import com.example.attendancesystem.config.FaceRecognitionProperties;
import com.example.attendancesystem.dto.response.AttendanceScanResponse;
import com.example.attendancesystem.dto.response.FaceEmbeddingResponse;
import com.example.attendancesystem.entity.AttendanceDaily;
import com.example.attendancesystem.entity.AttendanceLogs;
import com.example.attendancesystem.entity.EmployeeFaceProfiles;
import com.example.attendancesystem.entity.EmployeeShifts;
import com.example.attendancesystem.entity.Employees;
import com.example.attendancesystem.entity.SalaryMonthly;
import com.example.attendancesystem.entity.WorkShifts;
import com.example.attendancesystem.exception.BadRequestException;
import com.example.attendancesystem.exception.FaceRecognitionException;
import com.example.attendancesystem.exception.ResourceNotFoundException;
import com.example.attendancesystem.repository.AttendanceDailyRepository;
import com.example.attendancesystem.repository.AttendanceLogsRepository;
import com.example.attendancesystem.repository.EmployeeFaceProfilesRepository;
import com.example.attendancesystem.repository.EmployeeShiftsRepository;
import com.example.attendancesystem.repository.EmployeesRepository;
import jakarta.transaction.Transactional;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AttendanceScanService {

    private static final String ACTION_AUTO = "AUTO";
    private static final String ACTION_CHECK_IN = "CHECK_IN";
    private static final String ACTION_CHECK_OUT = "CHECK_OUT";
    private static final String STATUS_PRESENT = "PRESENT";
    private static final String STATUS_LATE = "LATE";
    private static final String STATUS_EARLY_LEAVE = "EARLY_LEAVE";
    private static final String STATUS_LATE_AND_EARLY_LEAVE = "LATE_AND_EARLY_LEAVE";

    private final FaceRecognitionClient faceRecognitionClient;
    private final QdrantFaceVectorService qdrantFaceVectorService;
    private final EmployeesRepository employeesRepository;
    private final EmployeeFaceProfilesRepository faceProfilesRepository;
    private final EmployeeShiftsRepository employeeShiftsRepository;
    private final AttendanceDailyRepository attendanceDailyRepository;
    private final AttendanceLogsRepository attendanceLogsRepository;
    private final MonthlySalaryService monthlySalaryService;
    private final FaceRecognitionProperties properties;
    private final ZoneId zoneId = ZoneId.systemDefault();

    public AttendanceScanService(FaceRecognitionClient faceRecognitionClient,
            QdrantFaceVectorService qdrantFaceVectorService,
            EmployeesRepository employeesRepository,
            EmployeeFaceProfilesRepository faceProfilesRepository,
            EmployeeShiftsRepository employeeShiftsRepository,
            AttendanceDailyRepository attendanceDailyRepository,
            AttendanceLogsRepository attendanceLogsRepository,
            MonthlySalaryService monthlySalaryService,
            FaceRecognitionProperties properties) {
        this.faceRecognitionClient = faceRecognitionClient;
        this.qdrantFaceVectorService = qdrantFaceVectorService;
        this.employeesRepository = employeesRepository;
        this.faceProfilesRepository = faceProfilesRepository;
        this.employeeShiftsRepository = employeeShiftsRepository;
        this.attendanceDailyRepository = attendanceDailyRepository;
        this.attendanceLogsRepository = attendanceLogsRepository;
        this.monthlySalaryService = monthlySalaryService;
        this.properties = properties;
    }

    @Transactional
    public AttendanceScanResponse scan(MultipartFile file, String deviceId, String requestedAction) {
        FaceEmbeddingResponse embedding = faceRecognitionClient.createEmbedding(file);
        QdrantFaceVectorService.SearchResult match = qdrantFaceVectorService.searchBestMatch(embedding.getEmbedding());
        if (match == null) {
            throw new BadRequestException("Khong tim thay khuon mat nhan vien trong he thong");
        }

        EmployeeFaceProfiles faceProfile = faceProfilesRepository.findById(match.getFaceProfileId())
                .filter(profile -> Boolean.TRUE.equals(profile.getIsActive()))
                .orElseThrow(() -> new ResourceNotFoundException("Face profile trong Qdrant khong con active"));
        Employees employee = employeesRepository.findById(match.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Nhan vien trong Qdrant khong ton tai"));
        if (!employee.getEmployeeId().equals(faceProfile.getEmployees().getEmployeeId())) {
            throw new FaceRecognitionException("Du lieu Qdrant va database khong khop employeeId");
        }
        if (employee.getStatus() != null && !"ACTIVE".equalsIgnoreCase(employee.getStatus())) {
            throw new BadRequestException("Nhan vien khong o trang thai ACTIVE");
        }

        LocalDateTime now = LocalDateTime.now(zoneId);
        LocalDate workDate = now.toLocalDate();
        Date nowDate = toDate(now);
        String imagePath = saveScanImage(employee.getEmployeeId(), file);

        EmployeeShifts employeeShift = resolveEmployeeShift(employee.getEmployeeId(), workDate);
        if (employeeShift == null) {
            AttendanceLogs noShiftLog = createLog(employee, "NO_SHIFT", nowDate, match.getScore(), deviceId, imagePath);
            return new AttendanceScanResponse(
                    "Nhan vien chua duoc gan ca lam cho ngay " + workDate,
                    "NO_SHIFT",
                    employee.getEmployeeId(),
                    employee.getEmployeeCode(),
                    employee.getFullName(),
                    faceProfile.getFaceProfileId(),
                    match.getScore(),
                    noShiftLog.getLogId(),
                    null,
                    workDate,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    "NO_SHIFT",
                    null,
                    null,
                    null,
                    null
            );
        }

        AttendanceDaily attendanceDaily = attendanceDailyRepository
                .findByEmployeesEmployeeIdAndWorkDate(employee.getEmployeeId(), java.sql.Date.valueOf(workDate))
                .orElseGet(() -> createDaily(employee, employeeShift.getWorkShifts(), workDate, nowDate));

        String action = resolveAction(requestedAction, attendanceDaily, employeeShift.getWorkShifts(), now);
        if ("ALREADY_CHECKED_IN".equals(action) || "ALREADY_COMPLETED".equals(action)) {
            return buildResponse(actionMessage(action), action, employee, faceProfile, match.getScore(), null,
                    attendanceDaily, workDate, null);
        }

        AttendanceLogs log = createLog(employee, action, nowDate, match.getScore(), deviceId, imagePath);
        applyAttendanceAction(attendanceDaily, employeeShift.getWorkShifts(), action, now, nowDate);
        AttendanceDaily savedDaily = attendanceDailyRepository.save(attendanceDaily);
        SalaryMonthly salaryMonthly = monthlySalaryService.recalculateForMonth(employee, workDate, nowDate);

        return buildResponse("Ghi nhan " + action.toLowerCase(Locale.ROOT).replace("_", "-") + " thanh cong",
                action, employee, faceProfile, match.getScore(), log, savedDaily, workDate, salaryMonthly);
    }

    private AttendanceDaily createDaily(Employees employee, WorkShifts workShift, LocalDate workDate, Date now) {
        AttendanceDaily attendanceDaily = new AttendanceDaily();
        attendanceDaily.setEmployees(employee);
        attendanceDaily.setWorkShifts(workShift);
        attendanceDaily.setWorkDate(java.sql.Date.valueOf(workDate));
        attendanceDaily.setStatus(STATUS_PRESENT);
        attendanceDaily.setLateMinutes(0);
        attendanceDaily.setEarlyLeaveMinutes(0);
        attendanceDaily.setWorkingMinutes(0);
        attendanceDaily.setIsLate(Boolean.FALSE);
        attendanceDaily.setIsEarlyLeave(Boolean.FALSE);
        attendanceDaily.setIsAbsent(Boolean.FALSE);
        attendanceDaily.setIsMissingCheckIn(Boolean.TRUE);
        attendanceDaily.setIsMissingCheckOut(Boolean.TRUE);
        attendanceDaily.setNeedManagerApproval(Boolean.FALSE);
        attendanceDaily.setIsManagerApproved(Boolean.FALSE);
        attendanceDaily.setCreatedAt(now);
        attendanceDaily.setUpdatedAt(now);
        return attendanceDaily;
    }

    private EmployeeShifts resolveEmployeeShift(Integer employeeId, LocalDate workDate) {
        return employeeShiftsRepository
                .findTopByEmployeesEmployeeIdAndWorkDateLessThanEqualOrderByWorkDateDesc(
                        employeeId,
                        java.sql.Date.valueOf(workDate)
                )
                .orElse(null);
    }

    private String resolveAction(String requestedAction, AttendanceDaily attendanceDaily, WorkShifts shift,
            LocalDateTime now) {
        String action = normalizeAction(requestedAction);
        if (ACTION_CHECK_IN.equals(action)) {
            return attendanceDaily.getCheckInTime() == null ? ACTION_CHECK_IN : "ALREADY_CHECKED_IN";
        }
        if (ACTION_CHECK_OUT.equals(action)) {
            validateCanCheckOut(attendanceDaily);
            return ACTION_CHECK_OUT;
        }

        if (attendanceDaily.getCheckInTime() == null) {
            return ACTION_CHECK_IN;
        }
        if (attendanceDaily.getCheckOutTime() != null) {
            return "ALREADY_COMPLETED";
        }

        LocalDateTime checkInAt = toLocalDateTime(attendanceDaily.getCheckInTime());
        LocalDateTime shiftEnd = shiftBoundary(attendanceDaily.getWorkDate(), shift.getStartTime(), shift.getEndTime()).end();
        LocalDateTime earliestAutoCheckout = checkInAt.plusMinutes(Math.max(0, properties.getMinCheckoutDelayMinutes()));
        if (now.isBefore(earliestAutoCheckout) && now.isBefore(shiftEnd)) {
            return "ALREADY_CHECKED_IN";
        }
        return ACTION_CHECK_OUT;
    }

    private void validateCanCheckOut(AttendanceDaily attendanceDaily) {
        if (attendanceDaily.getCheckInTime() == null) {
            throw new BadRequestException("Nhan vien chua check-in nen khong the check-out");
        }
        if (attendanceDaily.getCheckOutTime() != null) {
            throw new BadRequestException("Nhan vien da check-out trong ngay hom nay");
        }
    }

    private String normalizeAction(String requestedAction) {
        if (requestedAction == null || requestedAction.isBlank()) {
            return ACTION_AUTO;
        }
        String action = requestedAction.trim().toUpperCase(Locale.ROOT);
        if (ACTION_AUTO.equals(action) || ACTION_CHECK_IN.equals(action) || ACTION_CHECK_OUT.equals(action)) {
            return action;
        }
        throw new BadRequestException("Action chi ho tro AUTO, CHECK_IN, CHECK_OUT");
    }

    private void applyAttendanceAction(AttendanceDaily daily, WorkShifts shift, String action, LocalDateTime now,
            Date nowDate) {
        ShiftBoundary boundary = shiftBoundary(daily.getWorkDate(), shift.getStartTime(), shift.getEndTime());

        if (ACTION_CHECK_IN.equals(action)) {
            int lateMinutes = lateMinutes(shift, boundary.start(), now);
            daily.setCheckInTime(nowDate);
            daily.setLateMinutes(lateMinutes);
            daily.setIsLate(lateMinutes > 0);
            daily.setIsMissingCheckIn(Boolean.FALSE);
            daily.setIsMissingCheckOut(Boolean.TRUE);
            daily.setStatus(resolveStatus(daily));
        } else if (ACTION_CHECK_OUT.equals(action)) {
            int earlyLeaveMinutes = earlyLeaveMinutes(boundary.end(), now);
            daily.setCheckOutTime(nowDate);
            daily.setEarlyLeaveMinutes(earlyLeaveMinutes);
            daily.setIsEarlyLeave(earlyLeaveMinutes > 0);
            daily.setIsMissingCheckOut(Boolean.FALSE);
            daily.setWorkingMinutes(workingMinutes(daily.getCheckInTime(), nowDate));
            daily.setStatus(resolveStatus(daily));
        }

        daily.setIsAbsent(Boolean.FALSE);
        daily.setNeedManagerApproval(Boolean.FALSE);
        daily.setUpdatedAt(nowDate);
    }

    private int lateMinutes(WorkShifts shift, LocalDateTime shiftStart, LocalDateTime checkInAt) {
        int allowedLateMinutes = shift.getAllowedLateMinutes() == null ? 0 : shift.getAllowedLateMinutes();
        LocalDateTime penaltyStart = shiftStart.plusMinutes(allowedLateMinutes);
        if (!checkInAt.isAfter(penaltyStart)) {
            return 0;
        }
        return (int) Duration.between(penaltyStart, checkInAt).toMinutes();
    }

    private int earlyLeaveMinutes(LocalDateTime shiftEnd, LocalDateTime checkOutAt) {
        if (!checkOutAt.isBefore(shiftEnd)) {
            return 0;
        }
        return (int) Duration.between(checkOutAt, shiftEnd).toMinutes();
    }

    private int workingMinutes(Date checkInTime, Date checkOutTime) {
        if (checkInTime == null || checkOutTime == null || !checkOutTime.after(checkInTime)) {
            return 0;
        }
        return (int) Duration.between(checkInTime.toInstant(), checkOutTime.toInstant()).toMinutes();
    }

    private String resolveStatus(AttendanceDaily daily) {
        boolean late = Boolean.TRUE.equals(daily.getIsLate());
        boolean earlyLeave = Boolean.TRUE.equals(daily.getIsEarlyLeave());
        if (late && earlyLeave) {
            return STATUS_LATE_AND_EARLY_LEAVE;
        }
        if (late) {
            return STATUS_LATE;
        }
        if (earlyLeave) {
            return STATUS_EARLY_LEAVE;
        }
        return STATUS_PRESENT;
    }

    private AttendanceLogs createLog(Employees employee, String action, Date logTime, double similarityScore,
            String deviceId, String imagePath) {
        AttendanceLogs log = new AttendanceLogs();
        log.setEmployees(employee);
        log.setLogType(action);
        log.setLogTime(logTime);
        log.setSimilarityScore(similarityScore);
        log.setDeviceId(trimToNull(deviceId));
        log.setImagePath(imagePath);
        log.setIsVerified(Boolean.TRUE);
        log.setCreatedAt(logTime);
        return attendanceLogsRepository.save(log);
    }

    private AttendanceScanResponse buildResponse(String message, String action, Employees employee,
            EmployeeFaceProfiles faceProfile, double similarityScore, AttendanceLogs log,
            AttendanceDaily daily, LocalDate workDate, SalaryMonthly salaryMonthly) {
        WorkShifts shift = daily.getWorkShifts();
        return new AttendanceScanResponse(
                message,
                action,
                employee.getEmployeeId(),
                employee.getEmployeeCode(),
                employee.getFullName(),
                faceProfile.getFaceProfileId(),
                similarityScore,
                log == null ? null : log.getLogId(),
                daily.getAttendanceId(),
                workDate,
                shift.getShiftId(),
                shift.getShiftName(),
                daily.getCheckInTime(),
                daily.getCheckOutTime(),
                daily.getLateMinutes(),
                daily.getEarlyLeaveMinutes(),
                daily.getWorkingMinutes(),
                daily.getStatus(),
                salaryMonthly == null ? null : salaryMonthly.getSalaryMonth(),
                salaryMonthly == null ? null : salaryMonthly.getSalaryYear(),
                salaryMonthly == null ? null : salaryMonthly.getTotalPenalty(),
                salaryMonthly == null ? null : salaryMonthly.getNetSalary()
        );
    }

    private String actionMessage(String action) {
        if ("ALREADY_CHECKED_IN".equals(action)) {
            return "Nhan vien da check-in trong ngay hom nay";
        }
        return "Nhan vien da hoan tat check-in/check-out trong ngay hom nay";
    }

    private ShiftBoundary shiftBoundary(Date workDate, Date startTime, Date endTime) {
        LocalDate date = toLocalDate(workDate);
        LocalDateTime start = LocalDateTime.of(date, toLocalTime(startTime));
        LocalDateTime end = LocalDateTime.of(date, toLocalTime(endTime));
        if (!end.isAfter(start)) {
            end = end.plusDays(1);
        }
        return new ShiftBoundary(start, end);
    }

    private LocalDate toLocalDate(Date date) {
        if (date instanceof java.sql.Date) {
            java.sql.Date sqlDate = (java.sql.Date) date;
            return sqlDate.toLocalDate();
        }
        return date.toInstant().atZone(zoneId).toLocalDate();
    }

    private LocalDateTime toLocalDateTime(Date date) {
        return date.toInstant().atZone(zoneId).toLocalDateTime();
    }

    private LocalTime toLocalTime(Date time) {
        if (time instanceof java.sql.Time) {
            java.sql.Time sqlTime = (java.sql.Time) time;
            return sqlTime.toLocalTime();
        }
        return time.toInstant().atZone(zoneId).toLocalTime();
    }

    private Date toDate(LocalDateTime dateTime) {
        return Date.from(dateTime.atZone(zoneId).toInstant());
    }

    private String saveScanImage(Integer employeeId, MultipartFile file) {
        try {
            Path storageRoot = Paths.get(properties.getAttendanceScanStoragePath()).toAbsolutePath().normalize();
            Files.createDirectories(storageRoot);

            String fileName = employeeId + "_" + UUID.randomUUID() + extensionOf(file);
            Path targetPath = storageRoot.resolve(fileName).normalize();
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

            return properties.getAttendanceScanStoragePath().replace("\\", "/") + "/" + fileName;
        } catch (IOException exception) {
            throw new FaceRecognitionException("Khong luu duoc anh scan cham cong", exception);
        }
    }

    private String extensionOf(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || originalFilename.isBlank()) {
            return ".jpg";
        }

        String fileName = Paths.get(originalFilename).getFileName().toString();
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return ".jpg";
        }

        String extension = fileName.substring(dotIndex).toLowerCase(Locale.ROOT);
        if (!extension.matches("\\.(jpg|jpeg|png|webp|bmp)")) {
            return ".jpg";
        }
        return extension;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private record ShiftBoundary(LocalDateTime start, LocalDateTime end) {
    }
}
