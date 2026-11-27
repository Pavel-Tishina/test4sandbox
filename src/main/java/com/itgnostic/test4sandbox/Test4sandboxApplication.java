package com.itgnostic.test4sandbox;

import com.itgnostic.test4sandbox.db.dao.EmployeeDbService;
import com.itgnostic.test4sandbox.db.dao.impl.EmployeeDbServiceImpl;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;

@SpringBootApplication
public class Test4sandboxApplication {

	static void main(String[] args) {
		SpringApplication.run(Test4sandboxApplication.class, args);
	}

	/** Uses the DataSource from application.yml (spring.datasource.*), so tests can point it elsewhere. */
	@Bean
	public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
		LocalContainerEntityManagerFactoryBean emf = new LocalContainerEntityManagerFactoryBean();
		emf.setEntityManagerFactoryInterface(EntityManagerFactory.class);
		emf.setDataSource(dataSource);
		return emf;
	}

	@Bean
	public EmployeeDbService employeeDbService(EntityManagerFactory entityManagerFactory) {
		return new EmployeeDbServiceImpl(entityManagerFactory.unwrap(SessionFactory.class));
	}

	@Bean
	public WebMvcConfigurer corsConfigurer() {
		return new WebMvcConfigurer() {
			@Override
			public void addCorsMappings(@NonNull CorsRegistry registry) {
				registry.addMapping("/**").allowedOrigins("http://localhost:3000");
			}
		};
	}




}
