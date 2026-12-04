package com.tasklink.backend;

import com.tasklink.backend.account.AccountRole;
import com.tasklink.backend.account.UserAccount;
import com.tasklink.backend.account.UserAccountRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class SchoolSectionsAccessTest {

    private static final String URL = "/api/admin/sections";
    private static final String ADMIN = "test-admin-sections";
    private static final String DOCENTE = "test-docente-sections";
    private static final String GRADO = "3.º de Secundaria";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserAccountRepository accounts;

    @BeforeEach
    void prepareAccounts() {
        accounts.saveAndFlush(new UserAccount(ADMIN, AccountRole.ADMIN));
        accounts.saveAndFlush(new UserAccount(DOCENTE, AccountRole.DOCENTE));
    }

    @Test
    void adminCanCreateAndListSections() throws Exception {
        mvc.perform(createSection(2026, GRADO, "A").with(account(ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.schoolYear").value(2026))
                .andExpect(jsonPath("$.period").value("2026"))
                .andExpect(jsonPath("$.grade").value(GRADO))
                .andExpect(jsonPath("$.name").value("A"));

        mvc.perform(get(URL).with(account(ADMIN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].grade", hasItem(GRADO)));
    }

    @Test
    void duplicateSectionReturns409() throws Exception {
        mvc.perform(createSection(2026, GRADO, "A").with(account(ADMIN)))
                .andExpect(status().isCreated());

        mvc.perform(createSection(2026, GRADO, " a ").with(account(ADMIN)))
                .andExpect(status().isConflict());
    }

    @Test
    void sameSectionIsAllowedInAnotherYear() throws Exception {
        mvc.perform(createSection(2026, GRADO, "A").with(account(ADMIN)))
                .andExpect(status().isCreated());

        mvc.perform(createSection(2027, GRADO, "A").with(account(ADMIN)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.schoolYear").value(2027));
    }

    @Test
    void adminCanCreateTheSameSectionInDistinctPeriodsOfTheSameYear() throws Exception {
        for (String period : new String[] {"2026-1", "2026-2"}) {
            mvc.perform(post(URL).with(account(ADMIN))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"schoolYear":2026,"grade":"%s","name":"A","period":"%s"}
                                    """.formatted(GRADO, period)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.period").value(period));
        }
    }

    @Test
    void blankGradeReturns400() throws Exception {
        mvc.perform(createSection(2026, "", "A").with(account(ADMIN)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void teacherCannotListOrCreateSections() throws Exception {
        mvc.perform(get(URL).with(account(DOCENTE)))
                .andExpect(status().isForbidden());

        mvc.perform(createSection(2026, GRADO, "A").with(account(DOCENTE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void requestsWithoutAuthenticationReturn401() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());

        mvc.perform(createSection(2026, GRADO, "A"))
                .andExpect(status().isUnauthorized());
    }

    private static RequestPostProcessor account(String uid) {
        return jwt().jwt(token -> token
                .subject(uid)
                .claim("email_verified", true));
    }

    private static MockHttpServletRequestBuilder createSection(
            int year, String grade, String name
    ) {
        return post(URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"schoolYear": %d, "grade": "%s", "name": "%s"}
                        """.formatted(year, grade, name));
    }
}
