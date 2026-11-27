package com.smartcampus.campusIntellect.service.impl;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import com.smartcampus.campusIntellect.dto.CreateFeeRequestDto;
import com.smartcampus.campusIntellect.dto.CreateFeeResponseDto;
import com.smartcampus.campusIntellect.dto.NotificationRequestDto;
import com.smartcampus.campusIntellect.dto.PaymentOrderResponseDto;
import com.smartcampus.campusIntellect.dto.PaymentVerifyRequestDto;
import com.smartcampus.campusIntellect.dto.RecordPaymentRequestDto;
import com.smartcampus.campusIntellect.dto.StudentFeeItemDto;
import com.smartcampus.campusIntellect.enums.PaymentStatus;
import com.smartcampus.campusIntellect.exception.generic.BusinessException;
import com.smartcampus.campusIntellect.model.Institution;
import com.smartcampus.campusIntellect.model.Notification;
import com.smartcampus.campusIntellect.model.Student;
import com.smartcampus.campusIntellect.model.StudentFees;
import com.smartcampus.campusIntellect.model.User;
import com.smartcampus.campusIntellect.repository.InstitutionRepository;
import com.smartcampus.campusIntellect.repository.StudentFeesRepository;
import com.smartcampus.campusIntellect.repository.StudentRepository;
import com.smartcampus.campusIntellect.repository.UserRepository;
import com.smartcampus.campusIntellect.service.NotificationService;
import com.smartcampus.campusIntellect.utils.SecurityContextUtils;
import com.smartcampus.campusIntellect.service.StudentFeesService;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class StudentFeesServiceImpl implements StudentFeesService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(StudentFeesServiceImpl.class);

    @Autowired
    private StudentFeesRepository studentFeesRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private SecurityContextUtils securityContextUtils;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    /** Default Razorpay credentials (fallback when institution has no own keys) */
    @Value("${razorpay.key.id:}")
    private String defaultRazorpayKeyId;

    @Value("${razorpay.key.secret:}")
    private String defaultRazorpayKeySecret;

    @Override
    @Transactional(readOnly = true)
    public List<StudentFeeItemDto> getMyFees() {
        Long userId = securityContextUtils.getCurrentUserId();
        if (userId == null) {
            throw new BusinessException("User not authenticated");
        }
        Student student = studentRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException("No student profile found for the logged-in user"));
        List<StudentFees> fees = studentFeesRepository.findAllByStudentId(student.getId());
        return fees.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentFeeItemDto> getPayableFees(Long institutionId) {
        List<StudentFees> fees = studentFeesRepository.findPayableByInstitutionId(institutionId);
        return fees.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public StudentFeeItemDto recordPayment(Long feeId, RecordPaymentRequestDto request) {
        StudentFees fee = studentFeesRepository.findByLongId(feeId)
                .orElseThrow(() -> new BusinessException("Fee record not found with id: " + feeId));

        if (securityContextUtils.isCurrentUserStudent()) {
            Long userId = securityContextUtils.getCurrentUserId();
            if (userId != null) {
                Long studentId = studentRepository.findStudentIdByUserId(userId)
                        .orElseThrow(() -> new BusinessException("Student profile not found"));
                if (!fee.getStudent().getId().equals(studentId)) {
                    throw new BusinessException("You can only record payment for your own fees.");
                }
            }
        }

        if (fee.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessException("This fee is already fully paid.");
        }

        BigDecimal dueAmount = fee.getDueAmount() != null ? fee.getDueAmount() : fee.getFinalAmount();
        if (dueAmount == null) dueAmount = fee.getFinalAmount();

        BigDecimal paidAmount = request.getPaidAmount();
        if (paidAmount.compareTo(dueAmount) > 0) {
            throw new BusinessException("Paid amount cannot exceed due amount of " + dueAmount);
        }

        BigDecimal newPaidTotal = (fee.getPaidAmount() != null ? fee.getPaidAmount() : BigDecimal.ZERO).add(paidAmount);
        BigDecimal newDueAmount = fee.getFinalAmount().subtract(newPaidTotal).setScale(2, RoundingMode.HALF_UP);

        BigDecimal finalDueAmount = newPaidTotal.compareTo(fee.getFinalAmount()) >= 0 ? BigDecimal.ZERO
                : newDueAmount.compareTo(BigDecimal.ZERO) <= 0 ? BigDecimal.ZERO : newDueAmount;
        PaymentStatus newStatus = newPaidTotal.compareTo(fee.getFinalAmount()) >= 0 ? PaymentStatus.PAID : PaymentStatus.PARTIAL;
        boolean willBePartial = newStatus == PaymentStatus.PARTIAL;
        java.time.LocalDate newDueDate = fee.getDueDate();
        if (request.getNextDueDate() != null && willBePartial) {
            newDueDate = request.getNextDueDate();
        }

        Long lastModifierId = securityContextUtils.getCurrentUserId();

        int updated = studentFeesRepository.updatePayment(
                feeId,
                newPaidTotal,
                finalDueAmount,
                request.getPaymentDate(),
                request.getPaymentMode(),
                request.getTransactionId(),
                request.getReceiptNumber(),
                request.getRemarks(),
                newDueDate,
                newStatus.name(),
                lastModifierId
        );

        if (updated == 0) {
            throw new BusinessException("Fee record not found or could not be updated");
        }

        log.info("Payment recorded for fee {}: amount {}", feeId, paidAmount);
        return studentFeesRepository.findFeeDtoById(feeId)
                .orElseThrow(() -> new BusinessException("Could not retrieve updated fee"));
    }

    @Override
    @Transactional
    public CreateFeeResponseDto createFeeForDeptAndClass(CreateFeeRequestDto request) {
        if (!securityContextUtils.isInstitutionAdmin()) {
            throw new BusinessException("Only institute admin can create fees for department/class");
        }

        List<Student> students;
        if (request.getClassId() != null) {
            students = studentRepository.findAllByClassId(request.getClassId());
        } else {
            students = studentRepository.findAllByInstitutionIdAndDepartmentId(
                    request.getInstitutionId(), request.getDepartmentId());
        }

        if (students.isEmpty()) {
            throw new BusinessException("No students found for the selected department/class");
        }

        Institution institution = institutionRepository.findByLongId(request.getInstitutionId())
                .orElseThrow(() -> new BusinessException("Institution not found"));

        BigDecimal amount = request.getAmount();
        BigDecimal finalAmount = amount;
        BigDecimal dueAmount = amount;
        Integer academicYear = request.getAcademicYear() != null ? request.getAcademicYear() : java.time.Year.now().getValue();

        String deptName = "";
        String className = "";
        if (students.get(0).getDepartment() != null) {
            deptName = students.get(0).getDepartment().getName();
        }
        if (students.get(0).getClassInfo() != null) {
            className = students.get(0).getClassInfo().getClassName() + " - " + students.get(0).getClassInfo().getSection();
        }

        int feesCreated = 0;
        int studentsNotified = 0;

        for (Student student : students) {
            StudentFees fee = new StudentFees();
            fee.setStudent(student);
            fee.setFeeType(request.getFeeType());
            fee.setFeeName(request.getFeeName());
            fee.setAmount(amount);
            fee.setDiscountAmount(BigDecimal.ZERO);
            fee.setFinalAmount(finalAmount);
            fee.setPaymentStatus(PaymentStatus.PENDING);
            fee.setPaidAmount(BigDecimal.ZERO);
            fee.setDueAmount(dueAmount);
            fee.setDueDate(request.getDueDate());
            fee.setAcademicYear(academicYear);
            fee.setSemester(request.getSemester());
            studentFeesRepository.save(fee);
            feesCreated++;

            if (Boolean.TRUE.equals(request.getSendReminder())) {
                User user = userRepository.findByEmail(student.getEmail()).orElse(null);
                if (user == null && student.getUser() != null) {
                    user = student.getUser();
                }
                if (user != null) {
                    String amountStr = String.format("₹%,.0f", amount.doubleValue());
                    String dueDateStr = request.getDueDate() != null
                            ? request.getDueDate().format(DateTimeFormatter.ofPattern("dd MMM yyyy")) : "";
                    NotificationRequestDto nr = new NotificationRequestDto();
                    nr.setTitle("New Fee Added: " + request.getFeeName());
                    nr.setMessage(String.format("A new fee of %s has been added to your account.%s",
                            amountStr, dueDateStr.isEmpty() ? "" : " Due by " + dueDateStr));
                    nr.setType(Notification.NotificationType.STUDENT);
                    nr.setInstitutionId(institution.getId());
                    nr.setUserId(user.getId());
                    nr.setActionUrl("/accounting/fees");
                    try {
                        notificationService.create(nr);
                        studentsNotified++;
                    } catch (Exception e) {
                        log.warn("Failed to notify student {}: {}", student.getStudentId(), e.getMessage());
                    }
                }
            }
        }

        log.info("Created {} fee records for dept/class, notified {} students", feesCreated, studentsNotified);

        return CreateFeeResponseDto.builder()
                .feesCreated(feesCreated)
                .studentsNotified(studentsNotified)
                .departmentName(deptName)
                .className(className)
                .feeName(request.getFeeName())
                .build();
    }

    // ── UPI / Razorpay Payment ────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PaymentOrderResponseDto createPaymentOrder(Long feeId) {
        StudentFees fee = studentFeesRepository.findByLongId(feeId)
                .orElseThrow(() -> new BusinessException("Fee record not found: " + feeId));

        if (fee.getPaymentStatus() == PaymentStatus.PAID) {
            throw new BusinessException("This fee is already fully paid.");
        }

        // Resolve keys: prefer institution-level, fall back to app config
        Institution institution = fee.getStudent().getInstitution();
        String keyId = (institution != null && institution.getRazorpayKeyId() != null
                && !institution.getRazorpayKeyId().isBlank())
                ? institution.getRazorpayKeyId() : defaultRazorpayKeyId;
        String keySecret = (institution != null && institution.getRazorpayKeySecret() != null
                && !institution.getRazorpayKeySecret().isBlank())
                ? institution.getRazorpayKeySecret() : defaultRazorpayKeySecret;

        if (keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank()) {
            throw new BusinessException("Payment gateway is not configured for this institution. "
                    + "Please contact the administrator.");
        }

        BigDecimal dueAmount = fee.getDueAmount() != null ? fee.getDueAmount() : fee.getFinalAmount();
        long amountInPaise = dueAmount.multiply(BigDecimal.valueOf(100)).longValue();

        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject options = new JSONObject();
            options.put("amount", amountInPaise);
            options.put("currency", "INR");
            options.put("receipt", "fee_" + feeId);
            options.put("notes", new JSONObject()
                    .put("feeId", feeId)
                    .put("studentId", fee.getStudent().getId())
                    .put("feeName", fee.getFeeName()));

            Order order = client.orders.create(options);
            log.info("Razorpay order created: {} for fee: {}", order.get("id"), feeId);

            String studentName = buildStudentName(fee.getStudent());
            String institutionName = institution != null ? institution.getName() : "";
            String upiId = institution != null ? institution.getDefaultUpiId() : null;

            return PaymentOrderResponseDto.builder()
                    .razorpayOrderId(order.get("id"))
                    .amountInPaise(amountInPaise)
                    .currency("INR")
                    .keyId(keyId)
                    .feeId(feeId)
                    .feeName(fee.getFeeName())
                    .studentName(studentName)
                    .institutionName(institutionName)
                    .institutionUpiId(upiId)
                    .build();

        } catch (RazorpayException e) {
            log.error("Failed to create Razorpay order for fee {}: {}", feeId, e.getMessage());
            throw new BusinessException("Failed to initiate payment. Please try again.");
        }
    }

    @Override
    @Transactional
    public StudentFeeItemDto verifyAndRecordPayment(Long feeId, PaymentVerifyRequestDto request) {
        StudentFees fee = studentFeesRepository.findByLongId(feeId)
                .orElseThrow(() -> new BusinessException("Fee record not found: " + feeId));

        // Resolve secret for signature verification
        Institution institution = fee.getStudent().getInstitution();
        String keySecret = (institution != null && institution.getRazorpayKeySecret() != null
                && !institution.getRazorpayKeySecret().isBlank())
                ? institution.getRazorpayKeySecret() : defaultRazorpayKeySecret;

        if (keySecret == null || keySecret.isBlank()) {
            throw new BusinessException("Payment gateway secret is not configured.");
        }

        // Verify Razorpay signature to prevent tampering
        String payload = request.getRazorpayOrderId() + "|" + request.getRazorpayPaymentId();
        try {
            boolean valid = Utils.verifySignature(payload, request.getRazorpaySignature(), keySecret);
            if (!valid) {
                log.warn("Invalid Razorpay signature for fee {} orderId {}", feeId, request.getRazorpayOrderId());
                throw new BusinessException("Payment verification failed: invalid signature.");
            }
        } catch (RazorpayException e) {
            log.error("Signature verification error for fee {}: {}", feeId, e.getMessage());
            throw new BusinessException("Payment verification error. Please contact support.");
        }

        // Signature valid — auto-record the payment
        BigDecimal dueAmount = fee.getDueAmount() != null ? fee.getDueAmount() : fee.getFinalAmount();
        RecordPaymentRequestDto paymentRequest = new RecordPaymentRequestDto();
        paymentRequest.setPaidAmount(dueAmount);
        paymentRequest.setPaymentDate(LocalDate.now());
        paymentRequest.setPaymentMode("UPI");
        paymentRequest.setTransactionId(request.getRazorpayPaymentId());
        paymentRequest.setReceiptNumber(request.getRazorpayOrderId());
        paymentRequest.setRemarks("UPI payment via Razorpay");

        log.info("Payment verified for fee {}. Razorpay paymentId: {}", feeId, request.getRazorpayPaymentId());
        return recordPayment(feeId, paymentRequest);
    }

    private String buildStudentName(Student student) {
        String name = ((student.getFirstName() != null ? student.getFirstName() : "") + " "
                + (student.getLastName() != null ? student.getLastName() : "")).trim();
        return name.isEmpty() ? student.getStudentId() : name;
    }

    // ─────────────────────────────────────────────────────────────────────────

    private StudentFeeItemDto mapToDto(StudentFees f) {
        String studentName = (f.getStudent().getFirstName() != null ? f.getStudent().getFirstName() : "") + " " +
                (f.getStudent().getLastName() != null ? f.getStudent().getLastName() : "");
        if (studentName.trim().isEmpty()) studentName = f.getStudent().getStudentId();
        return StudentFeeItemDto.builder()
                .id(f.getId())
                .studentId(f.getStudent().getId())
                .studentCode(f.getStudent().getStudentId())
                .studentName(studentName.trim())
                .feeType(f.getFeeType() != null ? f.getFeeType().name() : null)
                .feeName(f.getFeeName())
                .amount(f.getFinalAmount())
                .paidAmount(f.getPaidAmount())
                .dueAmount(f.getDueAmount())
                .dueDate(f.getDueDate())
                .paymentStatus(f.getPaymentStatus())
                .academicYear(f.getAcademicYear())
                .semester(f.getSemester())
                .paymentDate(f.getPaymentDate())
                .paymentMode(f.getPaymentMode())
                .transactionId(f.getTransactionId())
                .receiptNumber(f.getReceiptNumber())
                .build();
    }
}
