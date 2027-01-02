package es.urjc.kombo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

// EnableAsync: the welcome email is sent in another thread (see EmailService)
@SpringBootApplication
@EnableAsync
public class KomboApplication {

	public static void main(String[] args) {
		SpringApplication.run(KomboApplication.class, args);
	}

}
