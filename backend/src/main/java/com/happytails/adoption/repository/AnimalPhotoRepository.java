package com.happytails.adoption.repository;

import com.happytails.adoption.entity.AnimalPhoto;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AnimalPhotoRepository extends JpaRepository<AnimalPhoto, Long> {

  List<AnimalPhoto> findByAnimal_IdOrderBySortOrderAscIdAsc(Long animalId);

  List<AnimalPhoto> findByAnimal_IdInOrderBySortOrderAscIdAsc(Collection<Long> animalIds);

  Optional<AnimalPhoto> findByIdAndAnimal_Id(Long id, Long animalId);

  int countByAnimal_Id(Long animalId);
}
