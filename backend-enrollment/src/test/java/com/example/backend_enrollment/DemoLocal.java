package com.example.backend_enrollment;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.springframework.boot.SpringApplication;
import java.util.Map;
/** Demonstração descartável para testes de interface. Não substitui o MongoDB Atlas. */
public class DemoLocal {
    public static void main(String[] args) {
        MongoServer mongo=new MongoServer(new MemoryBackend());
        var address=mongo.bind();
        System.setProperty("spring.mongodb.uri","mongodb://localhost:"+address.getPort()+"/demo_ui");
        System.setProperty("app.demo","true");
        Runtime.getRuntime().addShutdownHook(new Thread(mongo::shutdownNow));
        SpringApplication app=new SpringApplication(BackendEnrollmentApplication.class);
        app.setDefaultProperties(Map.of("server.port","8080"));
        app.run(args);
    }
}
