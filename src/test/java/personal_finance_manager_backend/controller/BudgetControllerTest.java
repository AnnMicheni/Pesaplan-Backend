package personal_finance_manager_backend.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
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
import java.time.LocalDateTime;
import java.time.YearMonth;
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
import personal_finance_manager_backend.model.Budget;
import personal_finance_manager_backend.model.BudgetAlert;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.TransactionType;
import personal_finance_manager_backend.model.UserProfile;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.security.JwtAuthenticationFilter;
import personal_finance_manager_backend.service.BudgetMonitor;
import personal_finance_manager_backend.service.BudgetService;
import personal_finance_manager_backend.service.CategoryService;
import personal_finance_manager_backend.service.ProfileService;

/**
 * Tests the HTTP layer only: URLs, JSON, validation and status codes.
 * Services are mocked and the JWT filter is left out (the user comes from CurrentUserProvider).
 */
@WebMvcTest(
        controllers = {BudgetController.class, NotificationController.class, CategoryController.class},
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = JwtAuthenticationFilter.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
class BudgetControllerTest {

    private static final Long USER_ID = 7L;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private BudgetService budgetService;

    @MockitoBean
    private BudgetMonitor budgetMonitor;

    @MockitoBean
    private CategoryService categoryService;

    @MockitoBean
    private ProfileService profileService;

    @MockitoBean
    private CurrentUserProvider currentUser;

    @BeforeEach
    void loggedInUser() {
        when(currentUser.getCurrentUserId()).thenReturn(USER_ID);
        when(profileService.getProfile(USER_ID)).thenReturn(profile(true));
    }

    private UserProfile profile(boolean budgetAlerts) {
        return new UserProfile(USER_ID, "Grace Njoroge", "grace@test.com", null, null, "KES", "en", "MONDAY",
                false, budgetAlerts, true, LocalDateTime.of(2026, 12, 1, 9, 0));
    }

    private Budget budget(long id, String category, String limit, String spent) {
        Budget budget = new Budget(USER_ID, id + 100, category, new BigDecimal(limit), YearMonth.of(2026, 12));
        budget.setId(id);
        budget.setSpent(new BigDecimal(spent));
        return budget;
    }

    @Test
    void getBudgets_returnsCalculatedFields() throws Exception {
        when(budgetService.getBudgets(USER_ID, "2026-12"))
                .thenReturn(List.of(budget(1, "Food", "15000", "11500")));

        mvc.perform(get("/api/budgets").param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].categoryId").value(101))
                .andExpect(jsonPath("$[0].categoryName").value("Food"))
                .andExpect(jsonPath("$[0].period").value("2026-12"))
                .andExpect(jsonPath("$[0].limitAmount").value(15000))
                .andExpect(jsonPath("$[0].spent").value(11500))
                .andExpect(jsonPath("$[0].remaining").value(3500))
                .andExpect(jsonPath("$[0].usagePercent").value(76.67))
                .andExpect(jsonPath("$[0].exceeded").value(false));
    }

    @Test
    void getBudgets_withoutPeriod_passesNullForCurrentMonth() throws Exception {
        when(budgetService.getBudgets(eq(USER_ID), isNull())).thenReturn(List.of());

        mvc.perform(get("/api/budgets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void createBudget_validBody_returns201() throws Exception {
        when(budgetService.createBudget(eq(USER_ID), any())).thenReturn(budget(5, "Food", "15000", "0"));

        mvc.perform(post("/api/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":1,"limitAmount":15000,"period":"2026-12"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.usagePercent").value(0.0));
    }

    @Test
    void createBudget_invalidBody_returns400WithAMessagePerField() throws Exception {
        mvc.perform(post("/api/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"limitAmount":0,"period":"2026-13"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.categoryId").value("Choose a category."))
                .andExpect(jsonPath("$.fields.limitAmount").value("Enter a limit greater than 0."))
                .andExpect(jsonPath("$.fields.period").value("Use the format YYYY-MM."));

        verifyNoInteractions(budgetService);
    }

    @Test
    void createBudget_duplicate_returns400OnCategoryId() throws Exception {
        when(budgetService.createBudget(eq(USER_ID), any()))
                .thenThrow(new BusinessRuleException("categoryId", "You already have a budget for this category this month."));

        mvc.perform(post("/api/budgets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"categoryId":1,"limitAmount":15000,"period":"2026-12"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.categoryId").value("You already have a budget for this category this month."));
    }

    @Test
    void updateLimit_returnsUpdatedBudget() throws Exception {
        when(budgetService.updateLimit(eq(USER_ID), eq(4L), any())).thenReturn(budget(4, "Transport", "10000", "5000"));

        mvc.perform(put("/api/budgets/4")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"limitAmount":10000}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limitAmount").value(10000))
                .andExpect(jsonPath("$.usagePercent").value(50.0));
    }

    @Test
    void updateLimit_budgetOfAnotherUser_returns404() throws Exception {
        when(budgetService.updateLimit(eq(USER_ID), eq(99L), any()))
                .thenThrow(new ResourceNotFoundException("Budget not found."));

        mvc.perform(put("/api/budgets/99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"limitAmount":10000}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Budget not found."));
    }

    @Test
    void deleteBudget_returnsOk() throws Exception {
        mvc.perform(delete("/api/budgets/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));

        verify(budgetService).deleteBudget(USER_ID, 4L);
    }

    @Test
    void getNotifications_returnsAlerts() throws Exception {
        when(budgetMonitor.getAlerts(USER_ID)).thenReturn(List.of(new BudgetAlert(
                "budget-3", 3L, "danger", "Transport budget exceeded",
                "You have used 120% of your Transport budget this month.")));

        mvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("budget-3"))
                .andExpect(jsonPath("$[0].level").value("danger"))
                .andExpect(jsonPath("$[0].title").value("Transport budget exceeded"));
    }

    @Test
    void getNotifications_budgetAlertsSwitchedOff_returnsEmptyList() throws Exception {
        when(profileService.getProfile(USER_ID)).thenReturn(profile(false));

        mvc.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        verifyNoInteractions(budgetMonitor);
    }

    @Test
    void getCategories_returnsIdNameTypeAndBuiltIn() throws Exception {
        when(categoryService.getCategories(USER_ID, "EXPENSE")).thenReturn(List.of(
                new Category(1L, null, "Food & groceries", TransactionType.EXPENSE),
                new Category(16L, USER_ID, "Pets", TransactionType.EXPENSE)));

        mvc.perform(get("/api/categories").param("type", "EXPENSE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Food & groceries"))
                .andExpect(jsonPath("$[0].type").value("EXPENSE"))
                .andExpect(jsonPath("$[0].builtIn").value(true))
                .andExpect(jsonPath("$[1].builtIn").value(false));
    }
}
