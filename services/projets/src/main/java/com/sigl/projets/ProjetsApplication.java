package com.sigl.projets;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ProjetsApplication {
  public static void main(String[] args) {
    SpringApplication.run(ProjetsApplication.class, args);
  }
}
