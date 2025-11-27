package com.example.nodo_final.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.lang.NonNullFields;

import java.util.Date;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CategoryDetailResDTO {

    Long id;
    String name;
    @JsonProperty("category_code")
    String categoryCode;
    String description;
    String status;
    @JsonProperty("created_date")
    Date createdDate;
    @JsonProperty("created_by")
    String createdBy;
    List<ResourceResponseDTO> images;
    List<SimpleProductResponse> products;

}
