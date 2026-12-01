package personal_finance_manager_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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

import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.SavingsContribution;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.security.JwtAuthenticationFilter;
import personal_finance_manager_backend.security.JwtService;
import personal_finance_manager_backend.service.SavingsContributionService;
import personal_finance_manager_backend.service.SavingsGoalService;
import personal_finance_manager_backend.service.UserService;

/**
 * Tests the HTTP layer only: URLs, JSON, validation and status codes.
 * Services are mocked. Security filters are switched off because
 * who-is-logged-in is supplied by the mocked CurrentUserProvider.
 */
@WebMvcTest(
        controllers = {SavingsGoalController.class, SavingsContributionController.class},
        // The JWT filter isn't needed here: filters are off and the user comes from CurrentUserProvider
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
class SavingsControllerTest {

    private static final Long USER_ID = 7L;
    private static final String FUTURE_DATE = LocalDate.now().plusYears(1).toString();

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private SavingsGoalService goalService;

    @MockitoBean
    private SavingsContributionService contributionService;

    @MockitoBean
    private CurrentUserProvider currentUser;

    @BeforeEach
    void loggedInUser() {
        when(currentUser.getCurrentUserId()).thenReturn(USER_ID);
    }

    private SavingsGoal goal(long id, String target, String saved) {
        SavingsGoal goal = new SavingsGoal(USER_ID, "Emergency Fund", new BigDecimal(target), LocalDate.of(2027, 6, 30));
        goal.setId(id);
        goal.setCurrentAmount(new BigDecimal(saved));
        return goal;
    }

    // ---------- Goals ----------

    @Test
    void getGoals_returnsGoalsWithProgressFields() throws Exception {
        when(goalService.getGoals(USER_ID)).thenReturn(List.of(goal(3, "100000", "60000")));

        mvc.perform(get("/api/goals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].name").value("Emergency Fund"))
                .andExpect(jsonPath("$[0].targetDate").value("2027-06-30"))
                .andExpect(jsonPath("$[0].currentAmount").value(60000))
                .andExpect(jsonPath("$[0].remainingAmount").value(40000))
                .andExpect(jsonPath("$[0].progress").value(60.0))
                .andExpect(jsonPath("$[0].completed").value(false));
    }

    @Test
    void createGoal_validBody_returns201() throws Exception {
        when(goalService.createGoal(eq(USER_ID), any())).thenReturn(goal(4, "40000", "0"));

        mvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"New Phone","targetAmount":40000,"targetDate":"%s"}
                                """.formatted(FUTURE_DATE)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.progress").value(0.0));
    }

    @Test
    void createGoal_invalidBody_returns400WithAMessagePerField() throws Exception {
        mvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","targetAmount":-5,"targetDate":"2020-01-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.name").value("Give the goal a name."))
                .andExpect(jsonPath("$.fields.targetAmount").value("Enter a target greater than 0."))
                .andExpect(jsonPath("$.fields.targetDate").value("The target date must be in the future."));

        verifyNoInteractions(goalService);
    }

    @Test
    void createGoal_brokenJson_returns400() throws Exception {
        mvc.perform(post("/api/goals")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid request body."));
    }

    @Test
    void updateGoal_belongingToAnotherUser_returns404() throws Exception {
        when(goalService.updateGoal(eq(USER_ID), eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("Savings goal not found."));

        mvc.perform(put("/api/goals/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Hack","targetAmount":1,"targetDate":"%s"}
                                """.formatted(FUTURE_DATE)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Savings goal not found."));
    }

    @Test
    void deleteGoal_returnsOk() throws Exception {
        mvc.perform(delete("/api/goals/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        verify(goalService).deleteGoal(USER_ID, 3L);
    }

    @Test
    void goalIdThatIsNotANumber_returns400() throws Exception {
        mvc.perform(delete("/api/goals/abc"))
                .andExpect(status().isBadRequest());
    }

    // ---------- Contributions ----------

    @Test
    void addContribution_returnsGoalWithNewProgress() throws Exception {
        when(contributionService.addContribution(eq(USER_ID), eq(3L), any()))
                .thenReturn(goal(3, "100000", "70000"));

        mvc.perform(post("/api/goals/3/contributions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":10000,"memo":"Bonus"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentAmount").value(70000))
                .andExpect(jsonPath("$.progress").value(70.0));
    }

    @Test
    void addContribution_negativeAmount_returns400() throws Exception {
        mvc.perform(post("/api/goals/3/contributions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":-100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.amount").value("Enter an amount greater than 0."));

        verifyNoInteractions(contributionService);
    }

    @Test
    void addContribution_toCompletedGoal_returns400WithAmountMessage() throws Exception {
        when(contributionService.addContribution(eq(USER_ID), eq(3L), any()))
                .thenThrow(new BusinessRuleException("amount", "This goal is already complete."));

        mvc.perform(post("/api/goals/3/contributions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"amount":100}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("This goal is already complete."))
                .andExpect(jsonPath("$.fields.amount").value("This goal is already complete."));
    }

    @Test
    void getRecentContributions_returnsListWithGoalName() throws Exception {
        SavingsContribution contribution = new SavingsContribution(3L, new BigDecimal("10000"), LocalDate.of(2026, 11, 18), "Automatic deposit");
        contribution.setId(90L);
        contribution.setGoalName("Emergency Fund");
        when(contributionService.getRecentContributions(USER_ID, 3)).thenReturn(List.of(contribution));

        mvc.perform(get("/api/contributions").param("limit", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(90))
                .andExpect(jsonPath("$[0].goalName").value("Emergency Fund"))
                .andExpect(jsonPath("$[0].date").value("2026-11-18"))
                .andExpect(jsonPath("$[0].memo").value("Automatic deposit"));
    }
}
