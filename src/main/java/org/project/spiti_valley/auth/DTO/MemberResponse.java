package org.project.spiti_valley.auth.DTO;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MemberResponse {

    private Long id;

    private String name;

    private String profilePicture;

    private String role;

    private Boolean online;

    private Integer batteryPercentage;

    private Double currentSpeed;

    private LocalDateTime lastUpdated;

}
