package org.project.spiti_valley.location.DTO;


import lombok.Data;


@Data
public class LocationRequest {

    private Long tripId;

    private String locationName;

    private Double latitude;

    private Double longitude;
    private Double speed;

    private Double heading;

}