package com.noviaralabs.ledger.service;

import com.noviaralabs.ledger.dto.Requests.*;
import com.noviaralabs.ledger.dto.Responses.*;
import com.noviaralabs.ledger.entity.*;
import com.noviaralabs.ledger.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** All mutations return the fresh dashboard so the app can simply replace its state. */
@Service
public class LedgerService {
    private final UserRepository users;
    private final BankRepository banks;
    private final CategoryRepository categories;
    private final CardRepository cards;
    private final BankUserRepository bankUsers;
    private final TransactionRepository transactions;

    public LedgerService(UserRepository users, BankRepository banks, CategoryRepository categories,
                         CardRepository cards, BankUserRepository bankUsers, TransactionRepository transactions) {
        this.users = users;
        this.banks = banks;
        this.categories = categories;
        this.cards = cards;
        this.bankUsers = bankUsers;
        this.transactions = transactions;
    }

    // ---------- catalog ----------
    @Transactional(readOnly = true)
    public List<BankDto> allBanks() {
        return banks.findAll().stream().map(b -> new BankDto(b.getId(), b.getName())).toList();
    }

    // ---------- dashboard ----------
    @Transactional(readOnly = true)
    public DashboardDto dashboard(Long userId) {
        AppUser user = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        List<Transaction> txns = transactions.findAllByUser(userId);

        Map<Long, BigDecimal> net = new HashMap<>();
        for (Transaction t : txns) {
            BigDecimal signed = t.getType() == TransactionType.CREDIT ? t.getAmount() : t.getAmount().negate();
            net.merge(t.getBankUser().getId(), signed, BigDecimal::add);
        }

        List<UserBankDto> bankList = bankUsers.findByUserIdAndActiveTrueOrderByLinkedAtAsc(userId).stream()
                .map(bu -> new UserBankDto(bu.getId(), bu.getBank().getId(), bu.getBank().getName(),
                        bu.getOpeningBalance(),
                        bu.getOpeningBalance().add(net.getOrDefault(bu.getId(), BigDecimal.ZERO))))
                .toList();

        return new DashboardDto(new UserDto(user.getId(), user.getName(), user.getMobileNumber()),
                bankList, txns.stream().map(this::toDto).toList());
    }

    // ---------- banks ----------
    @Transactional
    public DashboardDto addBank(Long userId, AddBankRequest r) {
        ensureUser(userId);
        Bank bank = banks.findById(r.bankId()).orElseThrow(() -> bad("Bank not found"));
        BankUser bu = bankUsers.findByUserIdAndBankId(userId, r.bankId()).orElse(null);
        if (bu == null) {
            bu = new BankUser();
            bu.setUserId(userId);
            bu.setBank(bank);
        } else if (bu.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bank already linked");
        } else {
            bu.setLinkedAt(Instant.now()); // re-link a previously removed bank
        }
        bu.setActive(true);
        bu.setOpeningBalance(scale(r.openingBalance()));
        bankUsers.save(bu);
        return dashboard(userId);
    }

    @Transactional
    public DashboardDto updateBank(Long userId, Long bankUserId, UpdateBankRequest r) {
        BankUser bu = ownBank(userId, bankUserId);
        if (!bu.isActive()) throw bad("Bank is not active");
        bu.setOpeningBalance(scale(r.openingBalance()));
        bankUsers.save(bu);
        return dashboard(userId);
    }

    @Transactional
    public DashboardDto removeBank(Long userId, Long bankUserId) {
        BankUser bu = ownBank(userId, bankUserId);
        bu.setActive(false); // soft delete: transactions are kept
        bankUsers.save(bu);
        return dashboard(userId);
    }

    // ---------- categories ----------
    @Transactional(readOnly = true)
    public List<CategoryDto> userCategories(Long userId) {
        ensureUser(userId);
        return categories.findByUserIdOrderByNameAsc(userId).stream().map(this::toCategoryDto).toList();
    }

    @Transactional
    public List<CategoryDto> addCategory(Long userId, CategoryRequest r) {
        ensureUser(userId);
        String name = cleanCategory(r.category());
        if (categories.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        }
        TransactionCategory category = new TransactionCategory();
        category.setUserId(userId);
        category.setName(name);
        categories.save(category);
        return userCategories(userId);
    }

    @Transactional
    public List<CategoryDto> updateCategory(Long userId, Long categoryId, CategoryRequest r) {
        TransactionCategory category = ownCategory(userId, categoryId);
        String name = cleanCategory(r.category());
        if (categories.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, categoryId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Category already exists");
        }
        category.setName(name);
        categories.save(category);
        return userCategories(userId);
    }

    @Transactional
    public List<CategoryDto> deleteCategory(Long userId, Long categoryId) {
        TransactionCategory category = ownCategory(userId, categoryId);
        if (transactions.existsByCategory_Id(categoryId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Category is used by transactions and cannot be deleted");
        }
        categories.delete(category);
        return userCategories(userId);
    }

    // ---------- cards ----------
    @Transactional(readOnly = true)
    public List<CardSummaryDto> userCards(Long userId, LocalDate from, LocalDate to) {
        ensureUser(userId);
        List<Transaction> txns = transactionsInRange(userId, from, to);
        return cards.findByUserIdWithCategories(userId).stream()
                .map(card -> toCardSummary(card, txns))
                .toList();
    }

    @Transactional(readOnly = true)
    public CardDetailDto cardDetail(Long userId, Long cardId, LocalDate from, LocalDate to) {
        UserCard card = ownCard(userId, cardId);
        List<Transaction> txns = transactionsInRange(userId, from, to).stream()
                .filter(t -> ownsCategory(card, t.getCategory().getId()))
                .toList();

        Map<Long, Totals> byCategory = new HashMap<>();
        for (TransactionCategory category : card.getCategories()) {
            byCategory.put(category.getId(), new Totals());
        }
        Totals cardTotals = new Totals();
        for (Transaction t : txns) {
            Totals categoryTotals = byCategory.get(t.getCategory().getId());
            if (categoryTotals != null) categoryTotals.add(t);
            cardTotals.add(t);
        }

        List<CardCategoryBreakdownDto> breakdown = card.getCategories().stream()
                .sorted(Comparator.comparing(TransactionCategory::getName, String.CASE_INSENSITIVE_ORDER))
                .map(category -> {
                    Totals totals = byCategory.getOrDefault(category.getId(), new Totals());
                    return new CardCategoryBreakdownDto(category.getId(), category.getName(),
                            totals.credit, totals.debit, totals.net(), totals.count);
                })
                .toList();

        return new CardDetailDto(card.getId(), card.getName(), categoryDtos(card),
                cardTotals.credit, cardTotals.debit, cardTotals.net(), cardTotals.count,
                breakdown, txns.stream().map(this::toDto).toList());
    }

    @Transactional
    public List<CardSummaryDto> addCard(Long userId, CardRequest r) {
        ensureUser(userId);
        String name = cleanCard(r.card());
        if (cards.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card already exists");
        }
        UserCard card = new UserCard();
        card.setUserId(userId);
        card.setName(name);
        card.setCategories(resolveCategories(userId, r.categoryIds()));
        cards.save(card);
        return userCards(userId, null, null);
    }

    @Transactional
    public List<CardSummaryDto> updateCard(Long userId, Long cardId, CardRequest r) {
        UserCard card = ownCard(userId, cardId);
        String name = cleanCard(r.card());
        if (cards.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, cardId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Card already exists");
        }
        card.setName(name);
        card.setCategories(resolveCategories(userId, r.categoryIds()));
        cards.save(card);
        return userCards(userId, null, null);
    }

    @Transactional
    public List<CardSummaryDto> deleteCard(Long userId, Long cardId) {
        cards.delete(ownCard(userId, cardId));
        return userCards(userId, null, null);
    }

    // ---------- transactions ----------
    @Transactional
    public DashboardDto addTransaction(Long userId, TransactionRequest r) {
        ensureUser(userId);
        Transaction t = new Transaction();
        apply(t, userId, r);
        transactions.save(t);
        return dashboard(userId);
    }

    @Transactional
    public DashboardDto updateTransaction(Long userId, Long id, TransactionRequest r) {
        Transaction t = ownTransaction(userId, id);
        apply(t, userId, r);
        transactions.save(t);
        return dashboard(userId);
    }

    @Transactional
    public DashboardDto deleteTransaction(Long userId, Long id) {
        transactions.delete(ownTransaction(userId, id)); // hard delete
        return dashboard(userId);
    }

    // ---------- helpers ----------
    private void apply(Transaction t, Long userId, TransactionRequest r) {
        BankUser bu = ownBank(userId, r.bankUserId());
        boolean sameBank = t.getBankUser() != null && t.getBankUser().getId().equals(bu.getId());
        if (!bu.isActive() && !sameBank) throw bad("Bank is not active");
        TransactionCategory c = ownCategory(userId, r.categoryId());
        t.setBankUser(bu);
        t.setType(r.type());
        t.setAmount(scale(r.amount()));
        t.setCategory(c);
        String note = r.details() == null ? null : r.details().trim();
        t.setDetails(note == null || note.isEmpty() ? null : note);
        t.setTransactionDate(r.transactionDate());
    }

    private TransactionDto toDto(Transaction t) {
        BankUser bu = t.getBankUser();
        return new TransactionDto(t.getId(), bu.getId(), bu.getBank().getName(), t.getType().name(),
                t.getAmount(), t.getCategory().getId(), t.getCategory().getName(), t.getDetails(),
                t.getTransactionDate(), t.getCreatedAt(), t.getUpdatedAt());
    }

    private CategoryDto toCategoryDto(TransactionCategory c) {
        return new CategoryDto(c.getId(), c.getName());
    }

    private CardSummaryDto toCardSummary(UserCard card, List<Transaction> txns) {
        Totals totals = new Totals();
        for (Transaction t : txns) {
            if (ownsCategory(card, t.getCategory().getId())) totals.add(t);
        }
        return new CardSummaryDto(card.getId(), card.getName(), categoryDtos(card),
                totals.credit, totals.debit, totals.net(), totals.count);
    }

    private List<CategoryDto> categoryDtos(UserCard card) {
        return card.getCategories().stream()
                .sorted(Comparator.comparing(TransactionCategory::getName, String.CASE_INSENSITIVE_ORDER))
                .map(this::toCategoryDto)
                .toList();
    }

    private List<Transaction> transactionsInRange(Long userId, LocalDate from, LocalDate to) {
        return transactions.findAllByUser(userId).stream()
                .filter(t -> from == null || !t.getTransactionDate().isBefore(from))
                .filter(t -> to == null || !t.getTransactionDate().isAfter(to))
                .toList();
    }

    private Set<TransactionCategory> resolveCategories(Long userId, List<Long> categoryIds) {
        Set<Long> unique = new LinkedHashSet<>(categoryIds);
        if (unique.isEmpty()) throw bad("Add at least one category");
        Set<TransactionCategory> resolved = new LinkedHashSet<>();
        for (Long categoryId : unique) resolved.add(ownCategory(userId, categoryId));
        return resolved;
    }

    private boolean ownsCategory(UserCard card, Long categoryId) {
        return card.getCategories().stream().anyMatch(c -> c.getId().equals(categoryId));
    }

    private UserCard ownCard(Long userId, Long cardId) {
        return cards.findByIdAndUserIdWithCategories(cardId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Card not found"));
    }

    private void ensureUser(Long userId) {
        if (!users.existsById(userId)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
    }

    private BankUser ownBank(Long userId, Long bankUserId) {
        return bankUsers.findByIdAndUserId(bankUserId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bank not found"));
    }

    private TransactionCategory ownCategory(Long userId, Long categoryId) {
        return categories.findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
    }

    private Transaction ownTransaction(Long userId, Long id) {
        return transactions.findOwned(id, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Transaction not found"));
    }

    private static String cleanCategory(String name) {
        String cleaned = name == null ? "" : name.trim();
        if (cleaned.isEmpty()) throw bad("Category name is required");
        return cleaned;
    }

    private static String cleanCard(String name) {
        String cleaned = name == null ? "" : name.trim();
        if (cleaned.isEmpty()) throw bad("Card name is required");
        return cleaned;
    }

    private static final class Totals {
        private BigDecimal credit = BigDecimal.ZERO.setScale(2);
        private BigDecimal debit = BigDecimal.ZERO.setScale(2);
        private int count;

        private void add(Transaction t) {
            if (t.getType() == TransactionType.CREDIT) credit = credit.add(t.getAmount());
            else debit = debit.add(t.getAmount());
            count++;
        }

        private BigDecimal net() { return credit.subtract(debit); }
    }

    private static BigDecimal scale(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }

    private static ResponseStatusException bad(String msg) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg); }
}
