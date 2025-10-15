package com.example.notification.repository;

import com.example.notification.entity.LogTrace;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface LogTraceRepository extends JpaRepository<LogTrace, Long> {}
