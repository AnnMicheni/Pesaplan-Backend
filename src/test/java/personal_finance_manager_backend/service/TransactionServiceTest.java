package personal_finance_manager_backend.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import personal_finance_manager_backend.dto.TransactionRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.Transaction;
import personal_finance_manager_backend.model.TransactionType;
import personal_finance_manager_backend.model.User;
import personal_finance_manager_backend.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {
    @Mock private TransactionRepository transactionRepository;
    @Mock private UserService userService;
    @Mock private CategoryService categoryService;
    @InjectMocks private TransactionService transactionService;

    private User testUser() {
        User user = new User();
        user.setId(17L);
        user.setEmail("test@example.com");
        return user;
    }

    private Category foodCategory() {
        return new Category(4L, null, "Food & groceries", TransactionType.EXPENSE);
    }

    private TransactionRequest expenseRequest() {
        return new TransactionRequest("EXPENSE", new BigDecimal("125.50"),
                4L, "Lunch", LocalDate.of(2026, 11, 27));
    }

    @Test
    void createsExpenseForAuthenticatedUserUsingCategoryId() {
        when(userService.findUserByEmail("test@example.com")).thenReturn(Optional.of(testUser()));
        when(categoryService.findCategory(17L, 4L)).thenReturn(Optional.of(foodCategory()));
        when(transactionRepository.save(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Transaction saved = transactionService.create("test@example.com", expenseRequest());

        assertEquals(17L, saved.getUserId());
        assertEquals("EXPENSE", saved.getType());
        assertEquals(new BigDecimal("125.50"), saved.getAmount());
        assertEquals(4L, saved.getCategoryId());
        assertEquals("Food & groceries", saved.getCategoryName());
        assertEquals("Food & groceries", saved.getCategory());
        verify(transactionRepository).save(any(Transaction.class));
    }

    @Test
    void rejectsCategoryThatDoesNotExistOrBelongToAnotherUser() {
        when(userService.findUserByEmail("test@example.com")).thenReturn(Optional.of(testUser()));
        when(categoryService.findCategory(17L, 999L)).thenReturn(Optional.empty());
        TransactionRequest request = new TransactionRequest("EXPENSE", new BigDecimal("10.00"),
                999L, null, LocalDate.of(2026, 11, 27));

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> transactionService.create("test@example.com", request));
        assertTrue(exception.getFields().containsKey("categoryId"));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void rejectsCategoryTypeMismatch() {
        when(userService.findUserByEmail("test@example.com")).thenReturn(Optional.of(testUser()));
        when(categoryService.findCategory(17L, 4L)).thenReturn(Optional.of(foodCategory()));
        TransactionRequest request = new TransactionRequest("INCOME", new BigDecimal("10.00"),
                4L, null, LocalDate.of(2026, 11, 27));

        BusinessRuleException exception = assertThrows(BusinessRuleException.class,
                () -> transactionService.create("test@example.com", request));
        assertTrue(exception.getFields().containsKey("categoryId"));
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void listsTransactionsForAuthenticatedUserWithCategoryIdFilter() {
        when(userService.findUserByEmail("test@example.com")).thenReturn(Optional.of(testUser()));
        when(transactionRepository.findAll(eq(17L), eq("EXPENSE"), eq(4L), any(), any()))
                .thenReturn(List.of());

        List<Transaction> result = transactionService.findAll("test@example.com", "EXPENSE",
                4L, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertTrue(result.isEmpty());
        verify(transactionRepository).findAll(eq(17L), eq("EXPENSE"), eq(4L), any(), any());
    }

    @Test
    void rejectsInvalidTransactionTypeFilter() {
        assertThrows(ResponseStatusException.class, () -> transactionService.findAll(
                "test@example.com", "TRANSFER", null, null, null));
        verifyNoInteractions(transactionRepository, userService);
    }

    @Test
    void rejectsReversedDateRange() {
        assertThrows(ResponseStatusException.class, () -> transactionService.findAll(
                "test@example.com", null, null,
                LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1)));
        verifyNoInteractions(transactionRepository, userService);
    }

    @Test
    void returnsNotFoundWhenTransactionDoesNotBelongToUser() {
        when(userService.findUserByEmail("test@example.com")).thenReturn(Optional.of(testUser()));
        when(transactionRepository.findByIdAndUserId(999L, 17L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class,
                () -> transactionService.findOne("test@example.com", 999L));
    }

    @Test
    void deletesOnlyUsersOwnTransaction() {
        when(userService.findUserByEmail("test@example.com")).thenReturn(Optional.of(testUser()));
        when(transactionRepository.delete(5L, 17L)).thenReturn(true);

        assertDoesNotThrow(() -> transactionService.delete("test@example.com", 5L));
        verify(transactionRepository).delete(5L, 17L);
    }
}
