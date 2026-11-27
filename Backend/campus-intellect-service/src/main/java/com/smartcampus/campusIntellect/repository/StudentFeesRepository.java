package com.smartcampus.campusIntellect.repository;

import com.smartcampus.campusIntellect.dto.StudentFeeItemDto;
import com.smartcampus.campusIntellect.model.StudentFees;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional(readOnly = true)
public interface StudentFeesRepository extends JpaRepository<StudentFees, Long> {
    
    @Query("SELECT sf FROM StudentFees sf WHERE sf.student.id = :studentId")
    List<StudentFees> findAllByStudentId(@Param("studentId") Long studentId);
    
    @Query("SELECT sf FROM StudentFees sf WHERE sf.student.id = :studentId AND sf.feeType = :feeType")
    List<StudentFees> findByStudentIdAndFeeType(@Param("studentId") Long studentId, 
                                                @Param("feeType") com.smartcampus.campusIntellect.enums.FeeType feeType);
    
    @Query("SELECT sf FROM StudentFees sf WHERE sf.student.id = :studentId AND sf.paymentStatus = :paymentStatus")
    List<StudentFees> findByStudentIdAndPaymentStatus(@Param("studentId") Long studentId, 
                                                      @Param("paymentStatus") com.smartcampus.campusIntellect.enums.PaymentStatus paymentStatus);
    
    @Query("SELECT sf FROM StudentFees sf WHERE sf.id = :id")
    Optional<StudentFees> findByLongId(@Param("id") Long id);

    @Query("SELECT sf FROM StudentFees sf WHERE sf.student.institution.id = :institutionId " +
           "AND sf.paymentStatus IN ('PENDING', 'PARTIAL') ORDER BY sf.dueDate ASC")
    List<StudentFees> findPayableByInstitutionId(@Param("institutionId") Long institutionId);

    /** Projection query to avoid loading entity associations (prevents shared collection errors) */
    @Query("SELECT new com.smartcampus.campusIntellect.dto.StudentFeeItemDto(" +
           "f.id, s.id, s.studentId, " +
           "CASE WHEN TRIM(CONCAT(COALESCE(s.firstName,''), ' ', COALESCE(s.lastName,''))) = '' THEN s.studentId ELSE TRIM(CONCAT(COALESCE(s.firstName,''), ' ', COALESCE(s.lastName,''))) END, " +
           "f.feeType, f.feeName, f.finalAmount, f.paidAmount, f.dueAmount, f.dueDate, f.paymentStatus, " +
           "f.academicYear, f.semester, f.paymentDate, f.paymentMode, f.transactionId, f.receiptNumber) " +
           "FROM StudentFees f JOIN f.student s WHERE f.id = :id")
    Optional<StudentFeeItemDto> findFeeDtoById(@Param("id") Long id);

    /** Bulk update to avoid entity lifecycle and collection flush issues */
    @Modifying(clearAutomatically = true)
    @Transactional
    @Query(value = "UPDATE STUDENT_FEES SET PAID_AMOUNT = :paidAmount, DUE_AMOUNT = :dueAmount, " +
           "PAYMENT_DATE = :paymentDate, PAYMENT_MODE = :paymentMode, TRANSACTION_ID = :transactionId, " +
           "RECEIPT_NUMBER = :receiptNumber, REMARKS = :remarks, DUE_DATE = :dueDate, PAYMENT_STATUS = :paymentStatus, " +
           "MODIFIED_TIME = CURRENT_TIMESTAMP, LAST_MODIFIER_FK = :lastModifierId WHERE ID = :id", nativeQuery = true)
    int updatePayment(@Param("id") Long id, @Param("paidAmount") BigDecimal paidAmount, @Param("dueAmount") BigDecimal dueAmount,
                      @Param("paymentDate") LocalDate paymentDate, @Param("paymentMode") String paymentMode,
                      @Param("transactionId") String transactionId, @Param("receiptNumber") String receiptNumber,
                      @Param("remarks") String remarks, @Param("dueDate") LocalDate dueDate,
                      @Param("paymentStatus") String paymentStatus, @Param("lastModifierId") Long lastModifierId);
}
