package org.project.spiti_valley.auth.DTO;

public class RegisterResponseDTO {
    private String name;
    private String phoneNumber;
    private String message;
    private String email;
    private int id;
    public RegisterResponseDTO() {
    }
    public RegisterResponseDTO(String name, String phoneNumber,String email , int id) {
        this.name = name;
        this.phoneNumber= phoneNumber;
        this.email = email;
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
