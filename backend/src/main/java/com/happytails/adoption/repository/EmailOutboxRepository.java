package com.happytails.adoption.repository;

import com.happytails.adoption.entity.EmailOutbox;
import com.happytails.adoption.enums.OutboxStatus;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, Long> {

  List<EmailOutbox> findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAsc(
      OutboxStatus status, Instant now);
}
