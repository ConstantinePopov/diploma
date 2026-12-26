package ru.netology.diploma;

import org.springframework.boot.SpringApplication;

public class TestDiplomaApplication {

	public static void main(String[] args) {
		SpringApplication.from(DiplomaApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
