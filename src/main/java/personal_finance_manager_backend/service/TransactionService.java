package personal_finance_manager_backend.service;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import personal_finance_manager_backend.dto.TransactionRequest;
import personal_finance_manager_backend.exception.BusinessRuleException;
import personal_finance_manager_backend.model.Category;
import personal_finance_manager_backend.model.Transaction;
import personal_finance_manager_backend.model.Income;
import personal_finance_manager_backend.model.Expense;
import personal_finance_manager_backend.repository.TransactionRepository;
import personal_finance_manager_backend.repository.TransactionRepository.CategoryTotal;

@Service
public class TransactionService {
    private final TransactionRepository transactionRepository;
    private final UserService userService;
    private final CategoryService categoryService;

    public TransactionService(TransactionRepository transactionRepository,
                              UserService userService,
                              CategoryService categoryService) {
        this.transactionRepository = transactionRepository;
        this.userService = userService;
        this.categoryService = categoryService;
    }

    public Transaction create(String email, TransactionRequest request) {
        Long userId = resolveUserId(email);
        Transaction item = fromRequest(userId, request);
        return transactionRepository.save(item);
    }

    public List<Transaction> findAll(String email, String type, Long categoryId,
                                     LocalDate fromDate, LocalDate toDate) {
        validateDateRange(fromDate, toDate);
        validateType(type);
        return transactionRepository.findAll(resolveUserId(email), type, categoryId, fromDate, toDate);
    }

    public Transaction findOne(String email, Long id) {
        return transactionRepository.findByIdAndUserId(id, resolveUserId(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found."));
    }

    public Transaction update(String email, Long id, TransactionRequest request) {
        Long userId = resolveUserId(email);
        Transaction item = fromRequest(userId, request);
        if (!transactionRepository.update(id, userId, item)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found.");
        }
        return findOne(email, id);
    }

    public void delete(String email, Long id) {
        if (!transactionRepository.delete(id, resolveUserId(email))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found.");
        }
    }

    public List<CategoryTotal> categoryTotals(String email, String type,
                                               LocalDate fromDate, LocalDate toDate) {
        validateType(type);
        validateDateRange(fromDate, toDate);
        return transactionRepository.categoryTotals(resolveUserId(email), type, fromDate, toDate);
    }

    private Transaction fromRequest(Long userId, TransactionRequest request) {
        String normalizedType = request.type().trim().toUpperCase();
        Category category = categoryService.findCategory(userId, request.categoryId())
                .orElseThrow(() -> new BusinessRuleException("categoryId", "Choose a valid category."));
        if (!category.getType().name().equals(normalizedType)) {
            throw new BusinessRuleException("categoryId",
                    "This category does not match the transaction type.");
        }

        Transaction item = normalizedType.equals("INCOME") ? new Income() : new Expense();
        item.setUserId(userId);
        item.setType(normalizedType);
        item.setAmount(request.amount());
        item.setCategoryId(category.getId());
        item.setCategoryName(category.getName());
        // Keep the legacy text column populated until the separate V8 migration is applied.
        item.setCategory(category.getName());
        item.setDescription(request.description() == null ? null : request.description().trim());
        item.setTransactionDate(request.transactionDate());
        return item;
    }

    private Long resolveUserId(String email) {
        return userService.findUserByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."))
                .getId();
    }

    private void validateType(String type) {
        if (type != null && !type.isBlank()
                && !type.equalsIgnoreCase("INCOME") && !type.equalsIgnoreCase("EXPENSE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type must be INCOME or EXPENSE.");
        }
    }

    private void validateDateRange(LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "fromDate must be on or before toDate.");
        }
    }
}
