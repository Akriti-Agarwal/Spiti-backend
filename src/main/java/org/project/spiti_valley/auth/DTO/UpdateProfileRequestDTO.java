package org.project.spiti_valley.auth.DTO;

public class UpdateProfileRequestDTO {
    private String name;
    private String phoneNumber;


    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

//    public String getPfp() {
//        return pfp;
//    }
//
//    public void setPfp(String pfp) {
//        this.pfp = pfp;
//    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }
}
