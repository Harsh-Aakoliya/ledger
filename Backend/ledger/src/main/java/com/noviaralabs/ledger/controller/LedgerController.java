package com.noviaralabs.ledger.controller;

import com.noviaralabs.ledger.dto.Requests.*;
import com.noviaralabs.ledger.dto.Responses.CardDetailDto;
import com.noviaralabs.ledger.dto.Responses.CardSummaryDto;
import com.noviaralabs.ledger.dto.Responses.CategoryDto;
import com.noviaralabs.ledger.dto.Responses.DashboardDto;
import com.noviaralabs.ledger.service.LedgerService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/users/{userId}")
public class LedgerController {
    private final LedgerService service;

    public LedgerController(LedgerService service) { this.service = service; }

    @GetMapping("/dashboard")
    public DashboardDto dashboard(@PathVariable Long userId) { return service.dashboard(userId); }

    // ----- banks -----
    @PostMapping("/banks")
    public DashboardDto addBank(@PathVariable Long userId, @Valid @RequestBody AddBankRequest r) {
        return service.addBank(userId, r);
    }

    @PutMapping("/banks/{bankUserId}")
    public DashboardDto updateBank(@PathVariable Long userId, @PathVariable Long bankUserId,
                                   @Valid @RequestBody UpdateBankRequest r) {
        return service.updateBank(userId, bankUserId, r);
    }

    @DeleteMapping("/banks/{bankUserId}")
    public DashboardDto removeBank(@PathVariable Long userId, @PathVariable Long bankUserId) {
        return service.removeBank(userId, bankUserId);
    }

    // ----- categories -----
    @GetMapping("/categories")
    public List<CategoryDto> categories(@PathVariable Long userId) {
        return service.userCategories(userId);
    }

    @PostMapping("/categories")
    public List<CategoryDto> addCategory(@PathVariable Long userId, @Valid @RequestBody CategoryRequest r) {
        return service.addCategory(userId, r);
    }

    @PutMapping("/categories/{categoryId}")
    public List<CategoryDto> updateCategory(@PathVariable Long userId, @PathVariable Long categoryId,
                                            @Valid @RequestBody CategoryRequest r) {
        return service.updateCategory(userId, categoryId, r);
    }

    @DeleteMapping("/categories/{categoryId}")
    public List<CategoryDto> deleteCategory(@PathVariable Long userId, @PathVariable Long categoryId) {
        return service.deleteCategory(userId, categoryId);
    }

    // ----- cards -----
    @GetMapping("/cards")
    public List<CardSummaryDto> cards(@PathVariable Long userId,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.userCards(userId, from, to);
    }

    @GetMapping("/cards/{cardId}")
    public CardDetailDto card(@PathVariable Long userId, @PathVariable Long cardId,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return service.cardDetail(userId, cardId, from, to);
    }

    @PostMapping("/cards")
    public List<CardSummaryDto> addCard(@PathVariable Long userId, @Valid @RequestBody CardRequest r) {
        return service.addCard(userId, r);
    }

    @PutMapping("/cards/{cardId}")
    public List<CardSummaryDto> updateCard(@PathVariable Long userId, @PathVariable Long cardId,
                                           @Valid @RequestBody CardRequest r) {
        return service.updateCard(userId, cardId, r);
    }

    @DeleteMapping("/cards/{cardId}")
    public List<CardSummaryDto> deleteCard(@PathVariable Long userId, @PathVariable Long cardId) {
        return service.deleteCard(userId, cardId);
    }

    // ----- transactions -----
    @PostMapping("/transactions")
    public DashboardDto addTransaction(@PathVariable Long userId, @Valid @RequestBody TransactionRequest r) {
        return service.addTransaction(userId, r);
    }

    @PutMapping("/transactions/{id}")
    public DashboardDto updateTransaction(@PathVariable Long userId, @PathVariable Long id,
                                          @Valid @RequestBody TransactionRequest r) {
        return service.updateTransaction(userId, id, r);
    }

    @DeleteMapping("/transactions/{id}")
    public DashboardDto deleteTransaction(@PathVariable Long userId, @PathVariable Long id) {
        return service.deleteTransaction(userId, id);
    }
}
