package org.project.spiti_valley.auth.DTO;

public class LoginResponseDTO {
    private String token;
    private Integer userId;
    private String email;
    private String name;
    private String globalRole;
    public LoginResponseDTO(String token, Integer userId, String email, String name, String globalRole) {
        this.token = token;
        this.userId = userId;
        this.email = email;
        this.name = name;
        this.globalRole = globalRole;
    }
    public String getToken() {
        return token;
    }
    public void setToken(String token) {
        this.token = token;
    }
    public Integer getUserId() { return userId; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public String getGlobalRole() { return globalRole; }
}
