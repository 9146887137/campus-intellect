package com.smartcampus.campusIntellect.model;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Table(name = "EMERGENCY_SUPPORT_DOCUMENT")
@Data
public class EmergencySupportDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "SUPPORT_FK", nullable = false)
    private EmergencySupport emergencySupport;

    @Column(name = "FILE_NAME")
    private String fileName;

    @Column(name = "FILE_PATH")
    private String filePath;

    @Column(name = "FILE_TYPE")
    private String fileType;
}
