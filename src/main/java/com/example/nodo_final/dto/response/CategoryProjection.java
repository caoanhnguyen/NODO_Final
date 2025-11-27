package com.example.nodo_final.dto.response;

import java.util.Date;

public interface CategoryProjection {
    Long getId();
    String getName();
    String getCategoryCode();
    String getDescription();
    Integer getStatus();
    Date getCreatedDate();
    Date getModifiedDate();
    String getImages();
}
