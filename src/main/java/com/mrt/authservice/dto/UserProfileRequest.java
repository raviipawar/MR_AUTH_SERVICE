package com.mrt.authservice.dto;

public class UserProfileRequest {
    private Long id;
    private String username;
    private String email;
    private Long roleId;
    private String region;
    private String contactNo;   // ✅ camelCase

    public UserProfileRequest() {}

    public UserProfileRequest(Long id, String username, String email,
                              Long roleId, String contactNo, String region) { // ✅ correct order
        this.id = id;
        this.username = username;
        this.email = email;
        this.roleId = roleId;
        this.contactNo = contactNo;
        this.region = region;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }

    public String getContactNo() { return contactNo; }   // ✅ fixed
    public void setContactNo(String contactNo) { this.contactNo = contactNo; } // ✅ fixed

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }
}
