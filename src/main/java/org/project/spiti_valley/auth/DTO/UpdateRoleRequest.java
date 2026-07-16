package org.project.spiti_valley.auth.DTO;

import lombok.Data;
import org.project.spiti_valley.auth.entity.TripRole;

@Data
public class UpdateRoleRequest {

    private TripRole role;

}