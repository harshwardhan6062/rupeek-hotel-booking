package com.rupeek.hotelbooking.dto;

import com.rupeek.hotelbooking.model.Property;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class OwnerResponse {
    private String id;
    private String name;
    private List<Property> properties;
}
