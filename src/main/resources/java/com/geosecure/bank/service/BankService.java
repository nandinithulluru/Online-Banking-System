package com.geosecure.bank.service;

import com.geosecure.bank.dto.LoginRequest;
import com.geosecure.bank.dto.RegisterRequest;
import com.geosecure.bank.dto.TransactionRequest;
import com.geosecure.bank.dto.TransferRequest;
import com.geosecure.bank.exception.ApiException;
import com.geosecure.bank.model.Loan;
import com.geosecure.bank.model.Transaction;
import com.geosecure.bank.model.User;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.FirestoreOptions;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Service
public class BankService {
    private final PasswordEncoder passwordEncoder;
    private final Firestore firestore;
    private final Map<String, User> usersById = new ConcurrentHashMap<>();
    private final Map<String, User> usersByUsername = new ConcurrentHashMap<>();
    private final Map<String, User> usersByAccount = new ConcurrentHashMap<>();
    private final Map<String, Transaction> transactions = new ConcurrentHashMap<>();
    private final Map<String, Loan> loans = new ConcurrentHashMap<>();
    private final Map<String, String> pendingOtps = new ConcurrentHashMap<>();

    public BankService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
        this.firestore = initializeFirestore();
    }

    public User register(RegisterRequest request) throws Exception {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new ApiException("Passwords do not match");
        }
        if (usersByUsername.containsKey(request.getUsername())) {
            throw new ApiException("Username already exists");
        }

        String userId = UUID.randomUUID().toString();
        String accountNumber = generateAccountNumber();
        User user = new User(userId, request.getFullName(), request.getEmail(), request.getPhone(), request.getAddress(),
                request.getDateOfBirth(), request.getGender(), request.getAadhaarNumber(), request.getPanNumber(),
                request.getUsername(), passwordEncoder.encode(request.getPassword()), accountNumber, 1000.0);

        saveUser(user);
        return user;
    }

    public Map<String, Object> loginWithOtp(LoginRequest request) throws Exception {
        User user = usersByUsername.get(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException("Invalid username or password");
        }
        if (request.getOtp() == null || request.getOtp().isBlank()) {
            String otp = generateOtp(user.getUsername());
            pendingOtps.put(user.getUsername(), otp);
            Map<String, Object> response = new HashMap<>();
            response.put("user", null);
            response.put("requiresOtp", true);
            response.put("otpSent", true);
            response.put("otp", otp);
            return response;
        }

        String expectedOtp = pendingOtps.get(user.getUsername());
        if (expectedOtp == null || !expectedOtp.equals(request.getOtp())) {
            throw new ApiException("Invalid OTP");
        }
        pendingOtps.remove(user.getUsername());

        Map<String, Object> response = new HashMap<>();
        response.put("user", user);
        response.put("requiresOtp", false);
        return response;
    }

    public User login(LoginRequest request) throws Exception {
        User user = usersByUsername.get(request.getUsername());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException("Invalid username or password");
        }
        return user;
    }

    public User getUser(String userId) throws Exception {
        User user = usersById.get(userId);
        if (user == null) {
            throw new ApiException("User not found");
        }
        return user;
    }

    public List<User> getAllUsers() throws Exception {
        return new ArrayList<>(usersById.values());
    }

    public User updateProfile(String userId, Map<String, Object> updates) throws Exception {
        User user = getUser(userId);
        if (updates.containsKey("address")) user.setAddress((String) updates.get("address"));
        if (updates.containsKey("phone")) user.setPhone((String) updates.get("phone"));
        if (updates.containsKey("email")) user.setEmail((String) updates.get("email"));
        if (updates.containsKey("password") && updates.get("password") != null) {
            user.setPassword(passwordEncoder.encode((String) updates.get("password")));
        }
        saveUser(user);
        return user;
    }

    public User deposit(TransactionRequest request) throws Exception {
        User user = findUserByAccount(request.getAccountNumber());
        user.setBalance(user.getBalance() + request.getAmount());
        saveUser(user);
        createTransaction(user.getAccountNumber(), user.getAccountNumber(), request.getAmount(), "DEPOSIT", request.getDescription(), "COMPLETED");
        return user;
    }

    public User withdraw(TransactionRequest request) throws Exception {
        User user = findUserByAccount(request.getAccountNumber());
        if (user.getBalance() < request.getAmount()) {
            throw new ApiException("Insufficient balance");
        }
        user.setBalance(user.getBalance() - request.getAmount());
        saveUser(user);
        createTransaction(user.getAccountNumber(), user.getAccountNumber(), request.getAmount(), "WITHDRAW", request.getDescription(), "COMPLETED");
        return user;
    }

    public Map<String, Object> transfer(TransferRequest request) throws Exception {
        User sender = findUserByAccount(request.getSenderAccountNumber());
        User receiver = findUserByAccount(request.getReceiverAccountNumber());
        if (sender.getBalance() < request.getAmount()) {
            throw new ApiException("Insufficient balance");
        }
        sender.setBalance(sender.getBalance() - request.getAmount());
        receiver.setBalance(receiver.getBalance() + request.getAmount());
        saveUser(sender);
        saveUser(receiver);
        createTransaction(sender.getAccountNumber(), receiver.getAccountNumber(), request.getAmount(), "TRANSFER", request.getDescription(), "COMPLETED");
        Map<String, Object> result = new HashMap<>();
        result.put("sender", sender);
        result.put("receiver", receiver);
        return result;
    }

    public List<Transaction> getTransactions(String accountNumber) throws Exception {
        List<Transaction> list = new ArrayList<>();
        for (Transaction tx : transactions.values()) {
            if (tx.getSenderAccountNumber().equals(accountNumber) || tx.getReceiverAccountNumber().equals(accountNumber)) {
                list.add(tx);
            }
        }
        return list;
    }

    public Loan applyLoan(String accountNumber, Loan loan) throws Exception {
        loan.setAccountNumber(accountNumber);
        loan.setLoanId(UUID.randomUUID().toString());
        saveLoan(loan);
        return loan;
    }

    public List<Loan> getLoans() throws Exception {
        return new ArrayList<>(loans.values());
    }

    public Loan getLoanById(String loanId) throws Exception {
        Loan loan = loans.get(loanId);
        if (loan == null) {
            throw new ApiException("Loan not found");
        }
        return loan;
    }

    public Loan approveLoan(String loanId) throws Exception {
        Loan loan = getLoanById(loanId);
        loan.setStatus("APPROVED");
        saveLoan(loan);
        return loan;
    }

    public Loan rejectLoan(String loanId) throws Exception {
        Loan loan = getLoanById(loanId);
        loan.setStatus("REJECTED");
        saveLoan(loan);
        return loan;
    }

    public Map<String, Object> getAdminStats() throws Exception {
        List<User> users = getAllUsers();
        List<Loan> loanList = getLoans();
        double deposits = 0.0;
        for (User u : users) {
            deposits += u.getBalance();
        }
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalUsers", users.size());
        stats.put("totalAccounts", users.size());
        stats.put("totalLoans", loanList.size());
        stats.put("totalDeposits", deposits);
        return stats;
    }

    public void deleteUser(String userId) throws Exception {
        User user = usersById.remove(userId);
        if (user != null) {
            usersByUsername.remove(user.getUsername());
            usersByAccount.remove(user.getAccountNumber());
        }
    }

    private User findUserByAccount(String accountNumber) throws Exception {
        User user = usersByAccount.get(accountNumber);
        if (user == null) {
            throw new ApiException("Account not found");
        }
        return user;
    }

    private void saveUser(User user) throws Exception {
        usersById.put(user.getUserId(), user);
        usersByUsername.put(user.getUsername(), user);
        usersByAccount.put(user.getAccountNumber(), user);
        persistDocument("users", user.getUserId(), user);
    }

    private void saveLoan(Loan loan) throws Exception {
        loans.put(loan.getLoanId(), loan);
        persistDocument("loans", loan.getLoanId(), loan);
    }

    private void createTransaction(String sender, String receiver, double amount, String type, String description, String status) throws Exception {
        Transaction transaction = new Transaction(UUID.randomUUID().toString(), sender, receiver, amount, type, Instant.now().toString(), status, description);
        transactions.put(transaction.getTransactionId(), transaction);
        persistDocument("transactions", transaction.getTransactionId(), transaction);
    }

    private void persistDocument(String collection, String documentId, Object payload) throws Exception {
        if (firestore == null) {
            return;
        }
        try {
            firestore.collection(collection).document(documentId).set(payload).get(5, TimeUnit.SECONDS);
        } catch (Exception ignored) {
            // Fall back to in-memory mode when Firestore is unavailable.
        }
    }

    private Firestore initializeFirestore() {
        try {
            String credentialsPath = System.getenv("GOOGLE_APPLICATION_CREDENTIALS");
            if (credentialsPath != null && Files.exists(Paths.get(credentialsPath))) {
                GoogleCredentials credentials = GoogleCredentials.fromStream(new FileInputStream(credentialsPath));
                FirestoreOptions options = FirestoreOptions.newBuilder().setCredentials(credentials).build();
                return options.getService();
            }
            FirestoreOptions options = FirestoreOptions.getDefaultInstance().toBuilder().build();
            return options.getService();
        } catch (Exception ignored) {
            return null;
        }
    }

    private String generateAccountNumber() {
        return String.valueOf(1000000000L + (long) (Math.random() * 9000000000L));
    }

    private String generateOtp(String username) {
        String seed = username + Instant.now().toEpochMilli();
        Random random = new Random(seed.hashCode());
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }
}
