package personal_finance_manager_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import personal_finance_manager_backend.dto.SavingsGoalRequest;
import personal_finance_manager_backend.exception.ResourceNotFoundException;
import personal_finance_manager_backend.model.SavingsGoal;
import personal_finance_manager_backend.repository.SavingsGoalRepository;

/** Service rules tested with a mocked repository (no database). */
@ExtendWith(MockitoExtension.class)
class SavingsGoalServiceImplTest {

    private static final Long USER_ID = 7L;
    private static final LocalDate TARGET_DATE = LocalDate.of(2027, 8, 1);

    @Mock
    private SavingsGoalRepository goalRepository;

    @InjectMocks
    private SavingsGoalServiceImpl service;

    private SavingsGoal existingGoal() {
        SavingsGoal goal = new SavingsGoal(USER_ID, "Laptop", new BigDecimal("120000"), TARGET_DATE);
        goal.setId(5L);
        goal.setCurrentAmount(new BigDecimal("35000"));
        return goal;
    }

    @Test
    void getGoals_returnsTheUsersGoals() {
        List<SavingsGoal> goals = List.of(existingGoal());
        when(goalRepository.findAllByUserId(USER_ID)).thenReturn(goals);

        assertThat(service.getGoals(USER_ID)).isSameAs(goals);
    }

    @Test
    void createGoal_savesTrimmedGoalForTheUser() {
        when(goalRepository.save(any(SavingsGoal.class))).thenAnswer(invocation -> {
            SavingsGoal saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        SavingsGoal created = service.createGoal(
                USER_ID, new SavingsGoalRequest("  New Laptop  ", new BigDecimal("120000"), TARGET_DATE));

        ArgumentCaptor<SavingsGoal> captor = ArgumentCaptor.forClass(SavingsGoal.class);
        verify(goalRepository).save(captor.capture());
        assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        assertThat(captor.getValue().getName()).isEqualTo("New Laptop");
        assertThat(created.getId()).isEqualTo(1L);
        assertThat(created.getCurrentAmount()).isEqualByComparingTo("0");
    }

    @Test
    void getGoal_notOwnedOrMissing_throwsNotFound() {
        when(goalRepository.findByIdAndUserId(5L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getGoal(USER_ID, 5L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Savings goal not found.");
    }

    @Test
    void updateGoal_changesFieldsKeepsSavedAmountAndPersists() {
        SavingsGoal goal = existingGoal();
        when(goalRepository.findByIdAndUserId(5L, USER_ID)).thenReturn(Optional.of(goal));
        LocalDate newDate = LocalDate.of(2027, 12, 1);

        SavingsGoal updated = service.updateGoal(
                USER_ID, 5L, new SavingsGoalRequest("Gaming Laptop", new BigDecimal("150000"), newDate));

        verify(goalRepository).update(goal);
        assertThat(updated.getName()).isEqualTo("Gaming Laptop");
        assertThat(updated.getTargetAmount()).isEqualByComparingTo("150000");
        assertThat(updated.getTargetDate()).isEqualTo(newDate);
        assertThat(updated.getCurrentAmount()).isEqualByComparingTo("35000");
    }

    @Test
    void updateGoal_belongingToAnotherUser_isNotUpdated() {
        when(goalRepository.findByIdAndUserId(99L, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateGoal(
                USER_ID, 99L, new SavingsGoalRequest("Hack", BigDecimal.ONE, TARGET_DATE)))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(goalRepository, never()).update(any());
    }

    @Test
    void deleteGoal_owned_deletes() {
        when(goalRepository.deleteByIdAndUserId(5L, USER_ID)).thenReturn(true);

        service.deleteGoal(USER_ID, 5L);

        verify(goalRepository).deleteByIdAndUserId(5L, USER_ID);
    }

    @Test
    void deleteGoal_notOwnedOrMissing_throwsNotFound() {
        when(goalRepository.deleteByIdAndUserId(99L, USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteGoal(USER_ID, 99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
