package com.geosecure.bank.model;

public class Loan {
    private String loanId;
    private String accountNumber;
    private String loanType;
    private double amount;
    private int duration;
    private String reason;
    private String status = "PENDING";

    public Loan() {}

    public Loan(String loanId, String accountNumber, String loanType, double amount, int duration, String reason) {
        this.loanId = loanId;
        this.accountNumber = accountNumber;
        this.loanType = loanType;
        this.amount = amount;
        this.duration = duration;
        this.reason = reason;
    }

    public String getLoanId() { return loanId; }
    public void setLoanId(String loanId) { this.loanId = loanId; }
    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }
    public String getLoanType() { return loanType; }
    public void setLoanType(String loanType) { this.loanType = loanType; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public int getDuration() { return duration; }
    public void setDuration(int duration) { this.duration = duration; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
