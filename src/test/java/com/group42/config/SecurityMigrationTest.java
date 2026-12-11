package com.group42.config;

import com.group42.constant.ErrorEnum;
import com.group42.model.bean.R;
import com.group42.security.JwtAccessDeniedHandler;
import com.group42.security.JwtAuthenticationEntryPoint;
import com.group42.security.filter.JwtAuthorizationTokenFilter;
import com.group42.service.IUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.lang.reflect.Proxy;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class SecurityMigrationTest {
    private AnnotationConfigWebApplicationContext context;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        context = new AnnotationConfigWebApplicationContext();
        context.setServletContext(new MockServletContext());
        context.register(TestConfig.class, SecurityConfig.class);
        context.refresh();
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @AfterEach
    void tearDown() {
        context.close();
    }

    @Test
    void keepsPublicRoutesAccessible() throws Exception {
        mvc.perform(get("/druid/migration-public")).andExpect(status().isOk()).andExpect(content().string("public"));
    }

    @Test
    void rejectsAnonymousAccessWithTheExistingErrorContract() throws Exception {
        mvc.perform(get("/migration/private")).andExpect(content().string(new R(ErrorEnum.NEED_AUTHORIZATION).toString()));
    }

    @Test
    void keepsAuthenticatedRequestsWorking() throws Exception {
        mvc.perform(get("/migration/private").header("authorization", "Bearer migration-uid"))
                .andExpect(status().isOk()).andExpect(content().string("private"));
    }

    @Test
    void preservesMethodLevelAuthorization() throws Exception {
        mvc.perform(get("/migration/admin").header("authorization", "Bearer migration-uid"))
                .andExpect(content().string(new R(ErrorEnum.NO_AUTHORIZED).toString()));
    }

    @org.springframework.boot.test.context.TestConfiguration
    @EnableWebMvc
    static class TestConfig {
        @Bean
        IUserService userService() {
            return (IUserService) Proxy.newProxyInstance(IUserService.class.getClassLoader(), new Class<?>[]{IUserService.class}, (proxy, method, args) -> {
                if (method.getName().equals("findUserByUid")) {
                    if (!"migration-uid".equals(args[0])) return null;
                    com.group42.model.entity.User user = new com.group42.model.entity.User();
                    user.setUserName("migration-user");
                    user.setUserUid("migration-uid");
                    return user;
                }
                if (method.getName().equals("toString")) return "InMemoryTestUserService";
                throw new AssertionError("Unexpected persistence call: " + method.getName());
            });
        }
        @Bean org.springframework.boot.restclient.RestTemplateBuilder restTemplateBuilder() { return new org.springframework.boot.restclient.RestTemplateBuilder(); }
        @Bean UserDetailsService userDetailsService() {
            return username -> org.springframework.security.core.userdetails.User.withUsername(username).password("unused-test-password").authorities("USER").build();
        }
        @Bean JwtAuthenticationEntryPoint entryPoint() { return new JwtAuthenticationEntryPoint(); }
        @Bean JwtAccessDeniedHandler deniedHandler() { return new JwtAccessDeniedHandler(); }
        @Bean JwtAuthorizationTokenFilter jwtFilter(IUserService users, UserDetailsService details) { return new JwtAuthorizationTokenFilter(users, details); }
        @Bean TestController controller() { return new TestController(); }
    }

    @org.springframework.boot.test.context.TestComponent
    @RestController
    public static class TestController {
        @GetMapping("/druid/migration-public") public String publicRoute() { return "public"; }
        @GetMapping("/migration/private") public String privateRoute() { return "private"; }
        @PreAuthorize("hasAuthority('ADMIN')")
        @GetMapping("/migration/admin") public String adminRoute() { return "admin"; }
    }
}
