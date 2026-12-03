package com.example.backend_enrollment.controller;
import java.util.Map;
import org.springframework.dao.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.converter.HttpMessageNotReadableException;
@RestControllerAdvice
public class ErrosController {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> negocio(ResponseStatusException e) { return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", e.getReason() == null ? "Operação inválida." : e.getReason())); }
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<?> validacao(Exception e) { return ResponseEntity.badRequest().body(Map.of("message", "Confira os campos obrigatórios, formatos e limites informados.")); }
    @ExceptionHandler({DuplicateKeyException.class, OptimisticLockingFailureException.class})
    ResponseEntity<?> conflito(Exception e) { return ResponseEntity.status(409).body(Map.of("message", "Registro duplicado ou dados alterados por outro usuário. Atualize e tente novamente.")); }
    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<?> banco(DataAccessException e) { return ResponseEntity.status(503).body(Map.of("message", "Banco indisponível. Confira a conexão com o MongoDB.")); }
}
