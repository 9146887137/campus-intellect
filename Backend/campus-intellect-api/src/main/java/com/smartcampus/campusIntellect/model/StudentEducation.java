package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;

import com.smartcampus.campusIntellect.enums.EducationType;

@Entity
@Table(name = "STUDENT_EDUCATION")
@AssociationOverrides({
    @AssociationOverride(name = "creator", joinColumns = @JoinColumn(name = "CREATOR_FK")),
    @AssociationOverride(name = "lastModifier", joinColumns = @JoinColumn(name = "LAST_MODIFIER_FK"))
})
@Data
@EqualsAndHashCode(callSuper = false)
public class StudentEducation extends Base {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "STUDENT_FK", nullable = false)
    @NotNull(message = "Student is required")
    private Student student;
    
    @Enumerated(EnumType.STRING)
    @Column(name = "EDUCATION_TYPE", nullable = false)
    @NotNull(message = "Education type is required")
    private EducationType educationType; // TENTH, TWELFTH, GRADUATION, POST_GRADUATION, OTHER
    
    @NotBlank(message = "Board/University name is required")
    @Column(name = "BOARD_UNIVERSITY", nullable = false)
    private String boardUniversity;
    
    @NotBlank(message = "School/College name is required")
    @Column(name = "INSTITUTION_NAME", nullable = false)
    private String institutionName;
    
    @Column(name = "PASSING_YEAR")
    private Integer passingYear;
    
    @Column(name = "PERCENTAGE", precision = 5, scale = 2)
    private BigDecimal percentage;
    
    @Column(name = "CGPA", precision = 4, scale = 2)
    private BigDecimal cgpa;
    
    @Column(name = "MARKS_OBTAINED")
    private Integer marksObtained;
    
    @Column(name = "TOTAL_MARKS")
    private Integer totalMarks;
    
    @Column(name = "ROLL_NUMBER")
    private String rollNumber;
    
    @Column(name = "CERTIFICATE_NUMBER")
    private String certificateNumber;
    
    @Column(name = "SUBJECTS", length = 1000)
    private String subjects; // Comma-separated or JSON
    
    @Column(name = "REMARKS", length = 500)
    private String remarks;
    
    @Column(name = "IS_VERIFIED")
    private Boolean isVerified = false;
    
    @Column(name = "VERIFIED_DATE")
    private LocalDate verifiedDate;
    
    @Column(name = "VERIFIED_BY")
    private String verifiedBy;
}
