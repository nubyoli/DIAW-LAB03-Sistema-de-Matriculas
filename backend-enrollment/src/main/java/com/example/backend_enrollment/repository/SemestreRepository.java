package com.example.backend_enrollment.repository;
import com.example.backend_enrollment.model.Semestre;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface SemestreRepository extends MongoRepository<Semestre, String> {}
