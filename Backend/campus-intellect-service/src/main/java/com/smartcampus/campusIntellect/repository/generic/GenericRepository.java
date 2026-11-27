package com.smartcampus.campusIntellect.repository.generic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;// NOSONAR

@NoRepositoryBean
public interface GenericRepository<T> extends JpaRepository<T, Integer> {

}