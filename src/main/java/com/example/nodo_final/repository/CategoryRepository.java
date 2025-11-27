package com.example.nodo_final.repository;

import com.example.nodo_final.dto.response.CategoryProjection;
import com.example.nodo_final.entity.Category;
import com.example.nodo_final.enums.Status;
import jakarta.persistence.Tuple;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.query.Procedure;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long>, CategoryRepositoryCustom {
    Optional<Category> findByIdAndStatus(Long id, Status status);

    Optional<Category> findByCategoryCode(String categoryCode);

    boolean existsByCategoryCode(String categoryCode);

    List<Category> findAllByIdInAndStatus(List<Long> ids, Status status);

    // Using stored procedure

    @Query(value = "CALL sp_search_categories(:keyword, :fromDate, :toDate, :page, :size)", nativeQuery = true)
    List<CategoryProjection> searchCategoryData(@Param("keyword") String keyword,
                                                @Param("fromDate") Date fromDate,
                                                @Param("toDate") Date toDate,
                                                @Param("page") Integer page,
                                                @Param("size") Integer size);

    @Query(value = "CALL sp_search_categories(:keyword, :fromDate, :toDate, :page, :size)", nativeQuery = true)
    List<Tuple> searchCategoryDataWithReflection(@Param("keyword") String keyword,
                                                    @Param("fromDate") Date fromDate,
                                                    @Param("toDate") Date toDate,
                                                    @Param("page") Integer page,
                                                    @Param("size") Integer size);

    @Query(value = "CALL sp_count_categories(:keyword, :fromDate, :toDate)", nativeQuery = true)
    Integer countSearchCategories(@Param("keyword") String keyword,
                                  @Param("fromDate") Date fromDate,
                                  @Param("toDate") Date toDate);

    @Query(value = "CALL sp_create_category(:name, :categoryCode, :description, :image_urls);", nativeQuery = true)
    Long createCategory(@Param("name") String name,
                        @Param("categoryCode") String categoryCode,
                        @Param("description") String description,
                        @Param("image_urls") String imageUrls);

    @Query(value = "CALL sp_update_category(:id, :name, :categoryCode, :description, :image_urls, :delete_image_ids);", nativeQuery = true)
    List<Object[]> updateCategory(@Param("id") Long id,
                                   @Param("name") String name,
                                   @Param("categoryCode") String categoryCode,
                                   @Param("description") String description,
                                   @Param("image_urls") String imageUrls,
                                   @Param("delete_image_ids") String deleteImageIds);

    @Query(value = "CALL sp_update_category(:id, :name, :categoryCode, :description, :image_urls, :delete_image_ids);", nativeQuery = true)
    List<Tuple> updateCategoryWithReflection(@Param("id") Long id,
                                   @Param("name") String name,
                                   @Param("categoryCode") String categoryCode,
                                   @Param("description") String description,
                                   @Param("image_urls") String imageUrls,
                                   @Param("delete_image_ids") String deleteImageIds);

    @Modifying
    @Query(value = "CALL sp_delete_category(:category_id)", nativeQuery = true)
    void softDeleteById(@Param("category_id") Long categoryId);
}

