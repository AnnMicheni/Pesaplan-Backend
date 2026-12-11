package personal_finance_manager_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import personal_finance_manager_backend.dto.ChangePasswordRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.model.UserProfile;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.security.JwtAuthenticationFilter;
import personal_finance_manager_backend.service.ProfileService;

/**
 * Tests the HTTP layer only: URLs, JSON, validation and status codes.
 * The service is mocked and the JWT filter is left out (the user comes from CurrentUserProvider).
 */
@WebMvcTest(
        controllers = ProfileController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
class ProfileControllerTest {

    private static final Long USER_ID = 7L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProfileService profileService;

    @MockitoBean
    private CurrentUserProvider currentUser;

    @BeforeEach
    void loggedInUser() {
        when(currentUser.getCurrentUserId()).thenReturn(USER_ID);
    }

    private UserProfile grace() {
        return new UserProfile(USER_ID, "Grace Njoroge", "grace@test.com", "+254 712 345 678", "Kenya",
                "KES", "en", "MONDAY", false, true, true, LocalDateTime.of(2026, 12, 1, 9, 30));
    }

    @Test
    void getProfile_returnsFirstAndLastNameAndMemberSince() throws Exception {
        when(profileService.getProfile(USER_ID)).thenReturn(grace());

        mvc.perform(get("/api/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.firstName").value("Grace"))
                .andExpect(jsonPath("$.lastName").value("Njoroge"))
                .andExpect(jsonPath("$.fullName").value("Grace Njoroge"))
                .andExpect(jsonPath("$.email").value("grace@test.com"))
                .andExpect(jsonPath("$.currency").value("KES"))
                .andExpect(jsonPath("$.weekStart").value("MONDAY"))
                .andExpect(jsonPath("$.budgetAlerts").value(true))
                .andExpect(jsonPath("$.memberSince").value("2026-12-01"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void updateProfile_validBody_returnsUpdatedProfile() throws Exception {
        when(profileService.updateProfile(eq(USER_ID), any())).thenReturn(grace());

        mvc.perform(put("/api/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Grace","lastName":"Njoroge","email":"grace@test.com",
                                 "phone":"+254 712 345 678","country":"Kenya","currency":"KES"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Grace"));
    }

    @Test
    void updateProfile_invalidBody_returns400WithAMessagePerField() throws Exception {
        mvc.perform(put("/api/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"","lastName":"","email":"not-an-email","phone":"abc","currency":"XYZ"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.firstName").value("Enter your first name."))
                .andExpect(jsonPath("$.fields.lastName").value("Enter your last name."))
                .andExpect(jsonPath("$.fields.email").value("Enter a valid email address."))
                .andExpect(jsonPath("$.fields.phone").exists())
                .andExpect(jsonPath("$.fields.currency").value("Choose a currency from the list."));

        verifyNoInteractions(profileService);
    }

    @Test
    void updateProfile_emptyOptionalFields_areAccepted() throws Exception {
        when(profileService.updateProfile(eq(USER_ID), any())).thenReturn(grace());

        mvc.perform(put("/api/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Grace","lastName":"Njoroge","email":"grace@test.com",
                                 "phone":"","country":"","currency":""}
                                """))
                .andExpect(status().isOk());
    }

    @Test
    void updateProfile_changedEmail_returns400OnEmail() throws Exception {
        when(profileService.updateProfile(eq(USER_ID), any()))
                .thenThrow(new BusinessRuleException("email", "Your email address can't be changed."));

        mvc.perform(put("/api/users/me")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"firstName":"Grace","lastName":"Njoroge","email":"new@test.com"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.email").value("Your email address can't be changed."));
    }

    @Test
    void updatePreferences_notificationsTabOnly_returnsProfile() throws Exception {
        when(profileService.updatePreferences(eq(USER_ID), any())).thenReturn(grace());

        mvc.perform(put("/api/users/me/preferences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"budgetAlerts":false,"goalReminders":true}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("grace@test.com"));
    }

    @Test
    void updatePreferences_invalidValues_returns400() throws Exception {
        mvc.perform(put("/api/users/me/preferences")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"language":"fr","currency":"XYZ","weekStart":"FRIDAY"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.language").value("Choose English or Kiswahili."))
                .andExpect(jsonPath("$.fields.currency").value("Choose a currency from the list."))
                .andExpect(jsonPath("$.fields.weekStart").value("Choose Monday or Sunday."));

        verifyNoInteractions(profileService);
    }

    @Test
    void changePassword_valid_returnsOk() throws Exception {
        mvc.perform(put("/api/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"old-password","newPassword":"new-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        verify(profileService).changePassword(USER_ID, new ChangePasswordRequest("old-password", "new-password"));
    }

    @Test
    void changePassword_tooShort_returns400() throws Exception {
        mvc.perform(put("/api/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"old-password","newPassword":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.newPassword").value("Use between 8 and 72 characters."));

        verifyNoInteractions(profileService);
    }

    @Test
    void changePassword_wrongCurrent_returns400NotA401() throws Exception {
        doThrow(new BusinessRuleException("currentPassword", "Your current password is incorrect."))
                .when(profileService).changePassword(eq(USER_ID), any());

        mvc.perform(put("/api/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"wrong-one","newPassword":"new-password"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.currentPassword").value("Your current password is incorrect."));
    }

    @Test
    void deleteAccount_returnsOk() throws Exception {
        mvc.perform(delete("/api/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        verify(profileService).deleteAccount(USER_ID);
    }
}
