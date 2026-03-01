package service.Impl;

import domain.Account;
import domain.Customer;
import domain.Transaction;
import domain.Type;
import exceptions.AccountNotFoundException;
import exceptions.InsufficientFundsException;
import exceptions.ValidationException;
import repository.AccountRepository;
import repository.CustomerRepository;
import repository.TransactionRepository;
import service.BankService;
import util.Validation;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class BankServiceImpl implements BankService {
    private final AccountRepository accountRepository = new AccountRepository();
    private final TransactionRepository transactionRepository = new TransactionRepository();
    private final CustomerRepository customerRepository = new CustomerRepository();

    private final Validation<String> validateNanme = name -> {
        if(name == null || name.isBlank()) throw new ValidationException("Name is Required ");
    };

    private final Validation<String> validateEmail = email ->{
        if(email == null || !email.contains("@"))throw new ValidationException("Email is Required ");
    };

    private final Validation<String> validateType = type ->{
        if(type == null || !(type.equalsIgnoreCase("SAVINGS")|| type.contains("CURRENT")))
            throw new ValidationException("Type must be SAVINGS OR CURRENT");
    };

    private final Validation<Double> validateAmmount = amount ->{
        if (amount == null || amount < 0)
            throw new ValidationException("Please Enter Valid Ammount");
    };

    @Override
    public String openAccount(String name, String email, String accountType) {
        validateNanme.validate(name);
        validateEmail.validate(email);
        validateType.validate(accountType);

        String customerId = UUID.randomUUID().toString();

//        String accountNumber = UUID.randomUUID().toString();
        String accountNumber = getAccountNumber();
        Customer c = new Customer(name, email, customerId);
        customerRepository.save(c);




        Account account = new Account(accountNumber, customerId, (double) 0, accountType);

        accountRepository.save(account);


        return accountNumber;
    }

    @Override
    public List<Account> listAccounts() {
        return accountRepository.findAll().stream().sorted(Comparator.comparing(Account::getAccountNumber))
                .collect(Collectors.toList());
    }

    private String getAccountNumber() {
        int size = accountRepository.findAll().size() + 1;
        return String.format("AC%06d", size);
    }

    @Override
    public void deposit(String accountNumber, Double amount, String note) {
        validateAmmount.validate(amount);
        Account account = accountRepository.findByNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found " + accountNumber));
        account.setBalance(account.getBalance() + amount);
        Transaction transaction = new Transaction(account.getAccountNumber(), UUID.randomUUID().toString(),
                amount, LocalDateTime.now(), note, Type.DEPOSIT);
        transactionRepository.add(transaction);


    }

    @Override
    public void withdraw(String accountNumber, Double amount, String note) {
        validateAmmount.validate(amount);
        Account account = accountRepository.findByNumber(accountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Account not found " + accountNumber));
        if(account.getBalance().compareTo(amount)<0)
            throw new InsufficientFundsException("Insufficient Balance");
        account.setBalance(account.getBalance() - amount);
        Transaction transaction = new Transaction(account.getAccountNumber(), UUID.randomUUID().toString(),
                amount, LocalDateTime.now(), note, Type.WITHDRAW);
        transactionRepository.add(transaction);
    }

    @Override
    public void transfer(String fromAcc, String toAcc, Double amount, String note) {
        validateAmmount.validate(amount);
        if(fromAcc.equals(toAcc))
            throw new ValidationException("Cannot transfer to your own Account ");
        Account from = accountRepository.findByNumber(fromAcc)
                .orElseThrow(() -> new AccountNotFoundException("Account not found " + fromAcc));
        Account to = accountRepository.findByNumber(toAcc)
                .orElseThrow(() -> new AccountNotFoundException("Account not found " + toAcc));
        if(from.getBalance().compareTo(amount)<0)
            throw new InsufficientFundsException("Insufficient Balance");
        from.setBalance(from.getBalance() - amount);
        to.setBalance(to.getBalance() + amount);
        transactionRepository.add(new Transaction(from.getAccountNumber(),
                UUID.randomUUID().toString(),
                amount, LocalDateTime.now(), note, Type.TRANSFER_OUT));

        transactionRepository.add(new Transaction(to.getAccountNumber(),
                UUID.randomUUID().toString(),
                amount, LocalDateTime.now(), note, Type.TRANSFER_IN));
    }

    @Override
    public List<Transaction> getStatement(String account) {
        return transactionRepository.findByAccount(account).stream()
                .sorted(Comparator.comparing(Transaction :: getTimestamp))
                .collect(Collectors.toList());
    }

    @Override
    public List<Account> SearchAccountByName(String q) {
        String query = (q == null) ? "" : q.toLowerCase();
//        List<Account> result = new ArrayList<>();
//        for (Customer c : customerRepository.findAll()){
//            if(c.getName().toLowerCase().contains(query))
//                result.addAll(accountRepository.findByCustomerId(c.getId()));
//        }
//        result.sort(Comparator.comparing(Account :: getAccountNumber) );
        return customerRepository.findAll().stream()
                .filter(c -> c.getName().toLowerCase().contains(query))
                .flatMap(c -> accountRepository.findByCustomerId(c.getId()).stream())
                .sorted(Comparator.comparing(Account :: getAccountNumber))
                .collect(Collectors.toList());

//        return result;



    }


}
