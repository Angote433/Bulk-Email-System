package test;

/*
This class stores information about one person.
Fields
- email -> person's email address
- firstName -> person's first name
- lastName -> person's last name
- phoneNumber -> person's phone

 */

public class EmailRecipientData {
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;
    private String transactionId;
    private double amount;
    private String status;

    public EmailRecipientData(String email, String firstName, String lastName, String phoneNumber){
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        this.phoneNumber = phoneNumber;

    }
    public String getFullName() {
        return firstName + " " + lastName;
    }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
