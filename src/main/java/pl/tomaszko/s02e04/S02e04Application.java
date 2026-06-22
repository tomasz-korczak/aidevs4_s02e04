package pl.tomaszko.s02e04;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class S02e04Application {

    public static void main(String[] args) {
        int exitCode = SpringApplication.exit(SpringApplication.run(S02e04Application.class, args));
        System.exit(exitCode);
    }
}
