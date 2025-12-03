package fr.uha.ensisa.gl.GL2526.Goat.projest.config;

import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.RepoFactory;
import fr.uha.ensisa.gl.GL2526.Goat.projest.repo.mem.RepoFactoryMem;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
@ComponentScan(basePackages = "fr.uha.ensisa.gl.GL2526.Goat.projest.controller")
public class MvcConfiguration implements WebMvcConfigurer {

    @Bean
    public RepoFactory getRepoFactory() {
        return new RepoFactoryMem();
    }
}