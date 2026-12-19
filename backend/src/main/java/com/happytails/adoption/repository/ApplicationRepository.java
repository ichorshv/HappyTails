package com.happytails.adoption.repository;

import com.happytails.adoption.entity.Application;
import com.happytails.adoption.enums.ApplicationStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

  List<Application> findByApplicantIdOrderBySubmittedAtDescIdDesc(Long applicantId);

  List<Application> findByAnimalIdAndStatusInOrderBySubmittedAtAscIdAsc(
      Long animalId, Collection<ApplicationStatus> statuses);

  List<Application> findByAnimalIdOrderBySubmittedAtAscIdAsc(Long animalId);

  List<Application> findByStatusIn(Collection<ApplicationStatus> statuses);

  boolean existsByApplicantIdAndAnimalIdAndStatusIn(
      Long applicantId, Long animalId, Collection<ApplicationStatus> statuses);

  long countByAnimalIdAndStatusIn(Long animalId, Collection<ApplicationStatus> statuses);

  boolean existsByAnimalId(Long animalId);

  long countByApplicantIdAndStatusIn(Long applicantId, Collection<ApplicationStatus> statuses);

  List<Application> findByStatusAndTurnDeadlineLessThanEqual(
      ApplicationStatus status, Instant deadline);

  List<Application> findByStatusAndLatitudeIsNullOrderBySubmittedAtAscIdAsc(
      ApplicationStatus status, Limit limit);
}
