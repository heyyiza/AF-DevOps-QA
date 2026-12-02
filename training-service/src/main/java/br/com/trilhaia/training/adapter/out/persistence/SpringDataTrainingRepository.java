package br.com.trilhaia.training.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

interface SpringDataTrainingRepository extends JpaRepository<TrainingEntity, UUID> {

    List<TrainingEntity> findAllByOrderByCreatedAtDesc();

    List<TrainingEntity> findByPublishedFalseOrderByCreatedAtAsc();
}
