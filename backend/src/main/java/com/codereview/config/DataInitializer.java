package com.codereview.config;

import com.codereview.dto.SnippetReviewRequest;
import com.codereview.entity.Role;
import com.codereview.entity.User;
import com.codereview.repository.ReviewRepository;
import com.codereview.repository.UserRepository;
import com.codereview.security.UserDetailsImpl;
import com.codereview.service.CodeReviewService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ReviewRepository reviewRepository;
    private final PasswordEncoder passwordEncoder;
    private final CodeReviewService codeReviewService;

    private static final String SAMPLE_BUGGY_JAVA = """
            import java.sql.Connection;
            import java.sql.DriverManager;
            import java.sql.ResultSet;
            import java.sql.Statement;

            public class OrderPaymentService {
                private static final String API_KEY = "sk_live_demo_secret_token_9911";

                public String findOrderStatus(String orderId) {
                    String status = null;
                    try {
                        Connection conn = DriverManager.getConnection("jdbc:postgresql://localhost/orders", "sa", "pass123");
                        Statement stmt = conn.createStatement();
                        ResultSet rs = stmt.executeQuery("SELECT status FROM orders WHERE id = '" + orderId + "'");
                        if (rs.next()) {
                            status = rs.getString("status");
                        }
                        System.out.println("Fetched order status: " + status);
                    } catch (Exception e) {
                    }
                    return status.trim();
                }
            }
            """;

    @Override
    public void run(String... args) {
        User demoUser = userRepository.findByEmail("demo@codereview.dev")
                .orElseGet(() -> userRepository.save(User.builder()
                        .name("Asif Ali (Demo)")
                        .email("demo@codereview.dev")
                        .password(passwordEncoder.encode("password123"))
                        .role(Role.USER)
                        .bio("Senior Java & Spring Boot Architect exploring AI Code Reviews")
                        .build()));

        if (reviewRepository.count() == 0) {
            SnippetReviewRequest sample = new SnippetReviewRequest();
            sample.setProjectName("OrderPaymentService");
            sample.setLanguage("java");
            sample.setCode(SAMPLE_BUGGY_JAVA);
            codeReviewService.reviewSnippet(sample, UserDetailsImpl.build(demoUser));
            log.info("Seeded demo user (demo@codereview.dev / password123) and sample Java review.");
        }
    }
}
