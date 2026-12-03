package com.example.backend_enrollment.repository;
import com.example.backend_enrollment.model.Usuario;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
public interface UsuarioRepository extends MongoRepository<Usuario, String> {
    Optional<Usuario> findByLogin(String login);
}
