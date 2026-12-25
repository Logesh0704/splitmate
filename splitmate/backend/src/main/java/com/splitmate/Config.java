package com.splitmate;

import com.google.auth.oauth2.*;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.*;
import com.google.firebase.auth.*;
import com.google.firebase.cloud.FirestoreClient;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.*;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class Config {
    @Bean
    FirebaseApp firebaseApp(@Value("${splitmate.project-id}") String projectId) throws IOException {
        if (!FirebaseApp.getApps().isEmpty()) return FirebaseApp.getInstance();
        GoogleCredentials credentials = System.getenv("FIRESTORE_EMULATOR_HOST") != null
                ? GoogleCredentials.create(new AccessToken("owner", null))
                : GoogleCredentials.getApplicationDefault();
        return FirebaseApp.initializeApp(FirebaseOptions.builder()
                .setProjectId(projectId).setCredentials(credentials).build());
    }

    @Bean
    Firestore firestore(FirebaseApp app) { return FirestoreClient.getFirestore(app); }

    @Bean
    SecurityFilterChain security(HttpSecurity http, FirebaseApp app) throws Exception {
        FirebaseAuth auth = FirebaseAuth.getInstance(app);
        OncePerRequestFilter tokenFilter = new OncePerRequestFilter() {
            @Override
            protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
                    throws ServletException, IOException {
                String header = req.getHeader("Authorization");
                if (header != null && header.startsWith("Bearer ")) {
                    try {
                        String uid = auth.verifyIdToken(header.substring(7)).getUid();
                        SecurityContextHolder.getContext().setAuthentication(
                                new UsernamePasswordAuthenticationToken(uid, null, List.of()));
                    } catch (FirebaseAuthException | IllegalArgumentException e) {
                        res.sendError(401);
                        return;
                    }
                }
                chain.doFilter(req, res);
            }
        };
        return http.csrf(c -> c.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a.requestMatchers("/error").permitAll().anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint((q, r, x) -> r.sendError(401)))
                .addFilterBefore(tokenFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }
}
