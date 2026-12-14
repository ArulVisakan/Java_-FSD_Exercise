package com.ridehailing.service;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Customer;

public class CustomerService {
    public void topUp(Customer customer, Money amount) { customer.topUpWallet(amount); }
}
