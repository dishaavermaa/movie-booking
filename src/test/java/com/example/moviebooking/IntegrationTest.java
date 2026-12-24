package com.example.moviebooking;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = {
        "app.hold-cleanup-interval=1h",
        "spring.datasource.hikari.maximum-pool-size=50"
})
@AutoConfigureMockMvc
@Import({IntegrationTestConfig.class, ShowFixture.class})
public @interface IntegrationTest {
}
