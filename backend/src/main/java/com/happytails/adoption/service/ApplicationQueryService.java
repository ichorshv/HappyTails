package com.happytails.adoption.service;

import com.happytails.adoption.dto.MyApplicationResponse;
import com.happytails.adoption.entity.Animal;
import com.happytails.adoption.entity.Application;
import com.happytails.adoption.repository.AnimalRepository;
import com.happytails.adoption.repository.ApplicationRepository;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApplicationQueryService {

  private final ApplicationRepository applicationRepository;
  private final AnimalRepository animalRepository;
  private final CurrentUserService currentUserService;
  private final QueueService queueService;

  public ApplicationQueryService(
      ApplicationRepository applicationRepository,
      AnimalRepository animalRepository,
      CurrentUserService currentUserService,
      QueueService queueService) {

    this.applicationRepository = applicationRepository;
    this.animalRepository = animalRepository;
    this.currentUserService = currentUserService;
    this.queueService = queueService;
  }

  @Transactional(readOnly = true)
  public List<MyApplicationResponse> findMyApplications() {

    Long applicantId = currentUserService.getCurrentUserId();

    List<Application> applications =
        applicationRepository.findByApplicantIdOrderBySubmittedAtDescIdDesc(applicantId);

    Set<Long> animalIds =
        applications.stream().map(Application::getAnimalId).collect(Collectors.toSet());

    Map<Long, String> animalNames =
        animalRepository.findAllById(animalIds).stream()
            .collect(Collectors.toMap(Animal::getId, Animal::getName));

    return applications.stream()
        .map(
            application ->
                new MyApplicationResponse(
                    application.getId(),
                    application.getAnimalId(),
                    animalNames.get(application.getAnimalId()),
                    application.getStatus(),
                    queueService.getQueuePosition(application.getId()),
                    application.getTurnDeadline(),
                    application.getSubmittedAt()))
        .toList();
  }
}
