package com.smartcampus.campusIntellect.model;

import java.time.Instant;
import java.util.Date;

import com.smartcampus.campusIntellect.audit.BaseEntityListener;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.Data;


@MappedSuperclass
@EntityListeners(BaseEntityListener.class)
@Data
public class Base {

  @Column(name = "CREATED_TIME", insertable = true, updatable = false)
  private Date createdTime;

  @Column(name = "MODIFIED_TIME", insertable = true, updatable = true)
  private Date modifiedTime;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "CREATOR")
  @com.fasterxml.jackson.annotation.JsonIgnore
  private User creator;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "LAST_MODIFIER")
  @com.fasterxml.jackson.annotation.JsonIgnore
  private User lastModifier;
  
  @PrePersist
  protected void onCreate() {
    Instant now = Instant.now();
    Date date = Date.from(now);
    this.createdTime = date;
    this.modifiedTime = date;
  }
  
  @PreUpdate
  protected void onUpdate() {
    Instant now = Instant.now();
    Date date = Date.from(now);
    this.modifiedTime = date;
  }
}
