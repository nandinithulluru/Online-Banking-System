package com.geosecure.bank.controller;

import com.geosecure.bank.dto.LoginRequest;
import com.geosecure.bank.dto.RegisterRequest;
import com.geosecure.bank.dto.TransactionRequest;
import com.geosecure.bank.dto.TransferRequest;
import com.geosecure.bank.model.Loan;
import com.geosecure.bank.model.Transaction;
import com.geosecure.bank.model.User;
import com.geosecure.bank.service.BankService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BankController {

    private final BankService bankService;

    public BankController(BankService bankService) {
        this.bankService = bankService;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "UP"));
    }

    @PostMapping("/auth/register")
    public ResponseEntity<User> register(@RequestBody RegisterRequest request) throws Exception {
        return ResponseEntity.ok(bankService.register(request));
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest request) throws Exception {
        return ResponseEntity.ok(bankService.loginWithOtp(request));
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<User> getUser(@PathVariable String userId) throws Exception {
        return ResponseEntity.ok(bankService.getUser(userId));
    }

    @GetMapping("/users")
    public ResponseEntity<List<User>> getAllUsers() throws Exception {
        return ResponseEntity.ok(bankService.getAllUsers());
    }

    @PutMapping("/users/{userId}")
    public ResponseEntity<User> updateProfile(@PathVariable String userId, @RequestBody Map<String, Object> updates) throws Exception {
        return ResponseEntity.ok(bankService.updateProfile(userId, updates));
    }

    @PostMapping("/transactions/deposit")
    public ResponseEntity<User> deposit(@RequestBody TransactionRequest request) throws Exception {
        return ResponseEntity.ok(bankService.deposit(request));
    }

    @PostMapping("/transactions/withdraw")
    public ResponseEntity<User> withdraw(@RequestBody TransactionRequest request) throws Exception {
        return ResponseEntity.ok(bankService.withdraw(request));
    }

    @PostMapping("/transactions/transfer")
    public ResponseEntity<Map<String, Object>> transfer(@RequestBody TransferRequest request) throws Exception {
        return ResponseEntity.ok(bankService.transfer(request));
    }

    @GetMapping("/transactions/{accountNumber}")
    public ResponseEntity<List<Transaction>> getTransactions(@PathVariable String accountNumber) throws Exception {
        return ResponseEntity.ok(bankService.getTransactions(accountNumber));
    }

    @PostMapping("/loans")
    public ResponseEntity<Loan> applyLoan(@RequestBody Loan loan, @RequestParam String accountNumber) throws Exception {
        return ResponseEntity.ok(bankService.applyLoan(accountNumber, loan));
    }

    @GetMapping("/loans")
    public ResponseEntity<List<Loan>> getLoans() throws Exception {
        return ResponseEntity.ok(bankService.getLoans());
    }

    @PatchMapping("/loans/{loanId}/approve")
    public ResponseEntity<Loan> approveLoan(@PathVariable String loanId) throws Exception {
        return ResponseEntity.ok(bankService.approveLoan(loanId));
    }

    @PatchMapping("/loans/{loanId}/reject")
    public ResponseEntity<Loan> rejectLoan(@PathVariable String loanId) throws Exception {
        return ResponseEntity.ok(bankService.rejectLoan(loanId));
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Void> deleteUser(@PathVariable String userId) throws Exception {
        bankService.deleteUser(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/stats")
    public ResponseEntity<Map<String, Object>> getAdminStats() throws Exception {
        return ResponseEntity.ok(bankService.getAdminStats());
    }
}
