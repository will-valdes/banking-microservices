package com.banking.customer.domain.model;

import com.banking.customer.domain.exception.InvalidCustomerException;

public abstract class Person {

    private final Long id;
    private String name;
    private Gender gender;
    private int age;
    private final String identification;
    private String address;
    private String phone;

    protected Person(
            Long id,
            String name,
            Gender gender,
            int age,
            String identification,
            String address,
            String phone) {
        this.id = id;
        this.name = requireNonBlank(name, "name");
        this.gender = requireGender(gender);
        this.age = requireNonNegativeAge(age);
        this.identification = requireNonBlank(identification, "identification");
        this.address = requireNonBlank(address, "address");
        this.phone = requireNonBlank(phone, "phone");
    }

    public final Long id() {
        return id;
    }

    public final String name() {
        return name;
    }

    public final Gender gender() {
        return gender;
    }

    public final int age() {
        return age;
    }

    public final String identification() {
        return identification;
    }

    public final String address() {
        return address;
    }

    public final String phone() {
        return phone;
    }

    protected final void updateContactInfo(String address, String phone) {
        String validatedAddress = requireNonBlank(address, "address");
        String validatedPhone = requireNonBlank(phone, "phone");
        this.address = validatedAddress;
        this.phone = validatedPhone;
    }

    protected final void updatePersonalInfo(String name, Gender gender, int age) {
        String validatedName = requireNonBlank(name, "name");
        Gender validatedGender = requireGender(gender);
        int validatedAge = requireNonNegativeAge(age);
        this.name = validatedName;
        this.gender = validatedGender;
        this.age = validatedAge;
    }

    protected static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new InvalidCustomerException(fieldName + " must not be blank");
        }
        return value;
    }

    protected static Gender requireGender(Gender gender) {
        if (gender == null) {
            throw new InvalidCustomerException("gender must not be null");
        }
        return gender;
    }

    protected static int requireNonNegativeAge(int age) {
        if (age < 0) {
            throw new InvalidCustomerException("age must not be negative");
        }
        return age;
    }
}
