package com.example.backend_enrollment.repository;
import com.example.backend_enrollment.model.Disciplina;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface DisciplinaRepository extends MongoRepository<Disciplina, String> {}
