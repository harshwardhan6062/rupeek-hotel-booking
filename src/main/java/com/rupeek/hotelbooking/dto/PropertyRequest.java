package com.rupeek.hotelbooking.dto;

import com.rupeek.hotelbooking.model.Amenity;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropertyRequest {
    @NotBlank
    private String name;
    @NotBlank
    private String city;
    @NotBlank
    private String locality;
    @Min(1)
    @Max(5)
    private int starRating;
    @Builder.Default
    private Set<Amenity> amenities = new HashSet<>();
    @NotEmpty
    @Valid
    private List<RoomTypeRequest> roomTypes;
}
