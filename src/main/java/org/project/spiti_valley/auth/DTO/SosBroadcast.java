package org.project.spiti_valley.auth.DTO;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
public class SosBroadcast {

    private Long tripId;

    private String user;

    private Double latitude;

    private Double longitude;

    private String locationName;

    private LocalDateTime time;
}
