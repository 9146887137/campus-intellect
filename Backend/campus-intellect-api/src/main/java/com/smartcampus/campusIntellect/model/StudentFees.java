package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.FeeType;
import com.smartcampus.campusIntellect.enums.PaymentStatus;

@Entity
@Table(name = "STUDENT_FEES")
@AssociationOverrides({
    @AssociationOverride(name = "creator", joinColumns = @JoinColumn(name = "CREATOR_FK")),
    @AssociationOverride(name = "lastModifier", joinColumns = @JoinColumn(name = "LAST_MODIFIER_FK"))
})
@Data
@EqualsAndHashCode(callSuper = false)
public class StudentFees extends Base {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @NotNull(message = "Student is required")
    private Student student;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "FEE_TYPE", nullable = false)
    @NotNull(message = "Fee type is required")
    private FeeType feeType; // ADMISSION, TUITION, EXAM, LIBRARY, LAB, HOSTEL, TRANSPORT, OTHER
    
    @Column(name = "FEE_NAME", nullable = false)
    @NotNull(message = "Fee name is required")
    private String feeName;
    
    @Column(name = "AMOUNT", precision = 10, scale = 2, nullable = false)
    @NotNull(message = "Amount is required")
    private BigDecimal amount;
    
    @Column(name = "DISCOUNT_AMOUNT", precision = 10, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;
    
    @Column(name = "DISCOUNT_PERCENTAGE", precision = 5, scale = 2)
    private BigDecimal discountPercentage;
    
    @Column(name = "FINAL_AMOUNT", precision = 10, scale = 2, nullable = false)
    @NotNull(message = "Final amount is required")
    private BigDecimal finalAmount;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "PAYMENT_STATUS", nullable = false)
    @NotNull(message = "Payment status is required")
    private PaymentStatus paymentStatus = PaymentStatus.PENDING; // PENDING, PARTIAL, PAID, REFUNDED
    
    @Column(name = "PAID_AMOUNT", precision = 10, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;
    
    @Column(name = "DUE_AMOUNT", precision = 10, scale = 2)
    private BigDecimal dueAmount;
    
    @Column(name = "DUE_DATE")
    private LocalDate dueDate;
    
    @Column(name = "PAYMENT_DATE")
    private LocalDate paymentDate;
    
    @Column(name = "PAYMENT_MODE")
    private String paymentMode; // CASH, CHEQUE, ONLINE, UPI, CARD, BANK_TRANSFER
    
    @Column(name = "TRANSACTION_ID", length = 100)
    private String transactionId;
    
    @Column(name = "RECEIPT_NUMBER", length = 50)
    private String receiptNumber;
    
    @Column(name = "ACADEMIC_YEAR")
    private Integer academicYear;
    
    @Column(name = "SEMESTER")
    private String semester;
    
    @Column(name = "REMARKS", length = 500)
    private String remarks;
    
    @Column(name = "IS_REFUNDABLE")
    private Boolean isRefundable = false;
    
    @Column(name = "REFUND_AMOUNT", precision = 10, scale = 2)
    private BigDecimal refundAmount;
    
    @Column(name = "REFUND_DATE")
    private LocalDate refundDate;
}
