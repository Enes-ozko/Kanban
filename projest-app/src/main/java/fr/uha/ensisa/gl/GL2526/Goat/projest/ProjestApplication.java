package fr.uha.ensisa.gl.GL2526.Goat.projest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

@SpringBootApplication(scanBasePackages = "fr.uha.ensisa.gl.GL2526.Goat.projest")
public class ProjestApplication extends SpringBootServletInitializer {

    public static void main(String[] args) {
        SpringApplication.run(ProjestApplication.class, args);
    }
}

