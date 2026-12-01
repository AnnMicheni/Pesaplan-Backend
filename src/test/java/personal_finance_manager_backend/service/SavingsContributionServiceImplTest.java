package personal_finance_manager_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import personal_finance_manager_backend.dto.ContributionRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.SavingsContribution;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.repository.SavingsContributionRepository;

@ExtendWith(MockitoExtension.class)
class SavingsContributionServiceImplTest {

    private static final Long USER_ID = 7L;

    // A fixed "today" so the test gives the same result on any day
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T07:00:00Z"), ZoneOffset.UTC);

    @Mock
    private SavingsGoalService goalService;

    @Mock
    private SavingsContributionRepository contributionRepository;

    private SavingsContributionServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new SavingsContributionServiceImpl(goalService, contributionRepository, clock);
    }

    private SavingsGoal goal(String target, String saved) {
        SavingsGoal goal = new SavingsGoal(USER_ID, "Emergency Fund", new BigDecimal(target), LocalDate.of(2027, 6, 30));
        goal.setId(3L);
        goal.setCurrentAmount(new BigDecimal(saved));
        return goal;
    }

    @Test
    void addContribution_savesWithTodaysDateAndReturnsUpdatedGoal() {
        when(goalService.getGoal(USER_ID, 3L)).thenReturn(goal("100000", "60000"));

        SavingsGoal result = service.addContribution(
                USER_ID, 3L, new ContributionRequest(new BigDecimal("10000"), "Bonus"));

        ArgumentCaptor<SavingsContribution> captor = ArgumentCaptor.forClass(SavingsContribution.class);
        verify(contributionRepository).save(captor.capture());
        SavingsContribution saved = captor.getValue();
        assertThat(saved.getGoalId()).isEqualTo(3L);
        assertThat(saved.getAmount()).isEqualByComparingTo("10000");
        assertThat(saved.getContributionDate()).isEqualTo(LocalDate.of(2026, 12, 1));
        assertThat(saved.getMemo()).isEqualTo("Bonus");

        assertThat(result.getCurrentAmount()).isEqualByComparingTo("70000");
        assertThat(result.calculateProgress()).isEqualTo(70.0);
    }

    @Test
    void addContribution_withoutMemo_usesDefaultMemo() {
        when(goalService.getGoal(USER_ID, 3L)).thenReturn(goal("100000", "0"));

        service.addContribution(USER_ID, 3L, new ContributionRequest(new BigDecimal("500"), "   "));

        ArgumentCaptor<SavingsContribution> captor = ArgumentCaptor.forClass(SavingsContribution.class);
        verify(contributionRepository).save(captor.capture());
        assertThat(captor.getValue().getMemo()).isEqualTo("Manual contribution");
    }

    @Test
    void addContribution_toCompletedGoal_isRejectedAndNothingSaved() {
        when(goalService.getGoal(USER_ID, 3L)).thenReturn(goal("50000", "50000"));

        assertThatThrownBy(() -> service.addContribution(
                USER_ID, 3L, new ContributionRequest(new BigDecimal("100"), null)))
                .isInstanceOf(BusinessRuleException.class);
        verify(contributionRepository, never()).save(any());
    }

    @Test
    void addContribution_toAnotherUsersGoal_returnsNotFoundAndNothingSaved() {
        when(goalService.getGoal(USER_ID, 99L))
                .thenThrow(new ResourceNotFoundException("Savings goal not found."));

        assertThatThrownBy(() -> service.addContribution(
                USER_ID, 99L, new ContributionRequest(new BigDecimal("100"), null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(contributionRepository);
    }

    @Test
    void getRecentContributions_limitIsKeptBetween1And100() {
        service.getRecentContributions(USER_ID, 1000);
        verify(contributionRepository).findRecentByUserId(USER_ID, 100);

        service.getRecentContributions(USER_ID, 0);
        verify(contributionRepository).findRecentByUserId(USER_ID, 1);

        service.getRecentContributions(USER_ID, 5);
        verify(contributionRepository).findRecentByUserId(USER_ID, 5);
    }
}
