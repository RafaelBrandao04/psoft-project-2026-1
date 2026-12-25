package pt.psoft.g1.psoftg1.readermanagement.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class PhoneNumber {

    @Column(name = "PHONE_NUMBER", nullable = false, length = 20)
    private String phoneNumber;

    public PhoneNumber(String phoneNumber) {
        setPhoneNumber(phoneNumber);
    }

    protected PhoneNumber() {
    }

    private void setPhoneNumber(String number) {
        if (number == null || !(number.startsWith("9") || number.startsWith("2")) || number.length() != 9
                || !number.chars().allMatch(Character::isDigit)) {
            throw new IllegalArgumentException("Phone number is not valid: " + number);
        }
        this.phoneNumber = number;
    }

    @Override
    public String toString() {
        return this.phoneNumber;
    }
}
