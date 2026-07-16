package org.project.spiti_valley.auth.DTO;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class SosRequest {

    private Double latitude;

    private Double longitude;

    private String locationName;
}