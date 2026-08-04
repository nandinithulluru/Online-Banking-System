package com.geosecure.bank.service;

import com.geosecure.bank.dto.RegisterRequest;
import com.geosecure.bank.dto.TransactionRequest;
import com.geosecure.bank.dto.TransferRequest;
import com.geosecure.bank.model.Loan;
import com.geosecure.bank.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class BankServiceTest {

    @Test
    void registerAndDepositFlowWorks() throws Exception {
        BankService service = new BankService(new BCryptPasswordEncoder());
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Ava Patel");
        request.setEmail("ava@example.com");
        request.setPhone("9123456780");
        request.setAddress("Mumbai");
        request.setDateOfBirth("1995-05-22");
        request.setGender("Female");
        request.setAadhaarNumber("111122223333");
        request.setPanNumber("ABCDE1234F");
        request.setUsername("ava");
        request.setPassword("secret123");
        request.setConfirmPassword("secret123");

        User user = service.register(request);
        assertEquals(1000.0, user.getBalance());

        TransactionRequest deposit = new TransactionRequest();
        deposit.setAccountNumber(user.getAccountNumber());
        deposit.setAmount(250.0);
        deposit.setDescription("Salary");
        User updated = service.deposit(deposit);
        assertEquals(1250.0, updated.getBalance());
    }

    @Test
    void loanApprovalWorkflowUpdatesStatus() throws Exception {
        BankService service = new BankService(new BCryptPasswordEncoder());
        RegisterRequest request = new RegisterRequest();
        request.setFullName("Noah Shah");
        request.setEmail("noah@example.com");
        request.setPhone("9988776655");
        request.setAddress("Delhi");
        request.setDateOfBirth("1992-11-02");
        request.setGender("Male");
        request.setAadhaarNumber("444455556666");
        request.setPanNumber("FGHIJ5678K");
        request.setUsername("noah");
        request.setPassword("mypass");
        request.setConfirmPassword("mypass");

        User user = service.register(request);
        Loan loan = new Loan();
        loan.setLoanType("PERSONAL");
        loan.setAmount(5000.0);
        loan.setDuration(12);
        loan.setReason("Emergency");

        Loan saved = service.applyLoan(user.getAccountNumber(), loan);
        assertEquals("PENDING", saved.getStatus());

        service.approveLoan(saved.getLoanId());
        Loan approved = service.getLoanById(saved.getLoanId());
        assertEquals("APPROVED", approved.getStatus());
    }
}
