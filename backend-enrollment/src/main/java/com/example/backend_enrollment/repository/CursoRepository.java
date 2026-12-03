package com.example.backend_enrollment.repository;
import com.example.backend_enrollment.model.Curso;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface CursoRepository extends MongoRepository<Curso, String> {}
