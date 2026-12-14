
package personal_finance_manager_backend.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import personal_finance_manager_backend.dto.DashboardResponse;
import personal_finance_manager_backend.security.CurrentUserProvider;
import personal_finance_manager_backend.service.DashboardService;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DashboardControllerTest {

    private DashboardService dashboardService;
    private CurrentUserProvider currentUser;
    private DashboardController dashboardController;

    private final Long userId = 1L;

    @BeforeEach
    void setUp() {
        dashboardService = mock(DashboardService.class);
        currentUser = mock(CurrentUserProvider.class);

        dashboardController = new DashboardController(
                dashboardService,
                currentUser
        );
    }

    @Test
    void shouldReturnDashboardForAuthenticatedUser() {

        Long userId = 1L;

        DashboardResponse expectedResponse = new DashboardResponse(
                new BigDecimal("100000"),
                new BigDecimal("40000"),
                new BigDecimal("60000"),
                new BigDecimal("20000"),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );

        when(currentUser.getCurrentUserId()).thenReturn(userId);

        when(dashboardService.getDashboard(userId))
                .thenReturn(expectedResponse);

        DashboardResponse actualResponse =
                dashboardController.getDashboard();

        assertNotNull(actualResponse);
        assertSame(expectedResponse, actualResponse);

        verify(currentUser).getCurrentUserId();
        verify(dashboardService).getDashboard(userId);
    }

    @Test
    void shouldNotCallDashboardServiceWhenUserIsUnauthenticated() {

        when(currentUser.getCurrentUserId())
                .thenThrow(new RuntimeException("Unauthenticated"));

        assertThrows(
                RuntimeException.class,
                () -> dashboardController.getDashboard()
        );

        verify(dashboardService, never()).getDashboard(anyLong());
    }
}
}
