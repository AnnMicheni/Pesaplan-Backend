package personal_finance_manager_backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.TransactionType;
import personal_finance_manager_backend.repository.CategoryRepository;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    private static final Long USER_ID = 7L;

    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private CategoryServiceImpl service;

    @Test
    void getCategories_noType_returnsBoth() {
        List<Category> all = List.of(new Category(1L, null, "Transport", TransactionType.EXPENSE));
        when(categoryRepository.findAvailableToUser(USER_ID, null)).thenReturn(all);

        assertThat(service.getCategories(USER_ID, null)).isSameAs(all);
    }

    @Test
    void getCategories_typeIgnoresCase() {
        service.getCategories(USER_ID, " expense ");

        verify(categoryRepository).findAvailableToUser(USER_ID, TransactionType.EXPENSE);
    }

    @Test
    void getCategories_unknownType_isRejected() {
        assertThatThrownBy(() -> service.getCategories(USER_ID, "SPENDING"))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessage("Use INCOME or EXPENSE.");
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void findCategory_nullId_isEmptyWithoutQuery() {
        assertThat(service.findCategory(USER_ID, null)).isEmpty();
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void findCategory_delegatesWithUserId() {
        Category food = new Category(1L, null, "Food & groceries", TransactionType.EXPENSE);
        when(categoryRepository.findAvailableById(1L, USER_ID)).thenReturn(Optional.of(food));

        assertThat(service.findCategory(USER_ID, 1L)).contains(food);
    }
}