package com.example.nodo_final.service.Impl;

import com.example.nodo_final.dto.request.CategoryRequestDTO;
import com.example.nodo_final.dto.request.CategorySearchReqDTO;
import com.example.nodo_final.dto.request.UpdateCategoryReqDTO;
import com.example.nodo_final.dto.response.*;
import com.example.nodo_final.entity.Category;
import com.example.nodo_final.entity.Resource;
import com.example.nodo_final.enums.Status;
import com.example.nodo_final.exception.DuplicateCodeException;
import com.example.nodo_final.exception.ResourceNotFoundException;
import com.example.nodo_final.mapper.CategoryMapper;
import com.example.nodo_final.mapper.ResourceMapper;
import com.example.nodo_final.repository.CategoryRepository;
import com.example.nodo_final.repository.ResourceRepository;
import com.example.nodo_final.service.CategoryService;
import com.example.nodo_final.service.FileStorageService;
import com.example.nodo_final.utils.EscapeHelper;
import com.example.nodo_final.utils.ReflectionMapper;
import com.example.nodo_final.utils.ReflectionMapperByName;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.Tuple;
import lombok.AllArgsConstructor;
import org.apache.coyote.BadRequestException;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

@Service
@AllArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final FileStorageService fileStorageService;
    private final ResourceRepository resourceRepository;
    private final ResourceMapper resourceMapper;
    private final ObjectMapper objectMapper;

    @Override
    public Page<?> searchCategoriesWithReflection(String keyword, Date fromDate, Date toDate, Pageable pageable) throws BadRequestException {
        Integer totalElements = categoryRepository.countSearchCategories(
                keyword,
                fromDate,
                toDate
        );

        List<Tuple> objects = categoryRepository.searchCategoryDataWithReflection(keyword, fromDate, toDate, pageable.getPageNumber(), pageable.getPageSize());

        List<CategoryDetailResDTO> categories = ReflectionMapperByName.map(objects, CategoryDetailResDTO.class);

        return new PageImpl<>(categories, pageable, totalElements);

    }

    @Override
    public Page<?> searchCategories(String keyword, Date fromDate, Date toDate, Pageable pageable) throws BadRequestException {

        keyword = EscapeHelper.escapeLike(keyword);

        Integer totalElements = categoryRepository.countSearchCategories(
                keyword,
                fromDate,
                toDate
        );

        List<CategoryProjection> categories = categoryRepository.searchCategoryData(
                keyword,
                fromDate,
                toDate,
                pageable.getPageNumber(),
                pageable.getPageSize()
        );

        // Convert to CategoryDetailResDTO
        List<CategoryDetailResDTO> categoryDTOs = categories.stream()
                .map(proj -> {
                    CategoryDetailResDTO dto = new CategoryDetailResDTO();
                    dto.setId(proj.getId());
                    dto.setName(proj.getName());
                    dto.setCategoryCode(proj.getCategoryCode());
                    dto.setDescription(proj.getDescription());
                    dto.setStatus(proj.getStatus().toString());
                    dto.setCreatedDate(proj.getCreatedDate());

                    String jsonString = proj.getImages();
                    if(jsonString != null && !jsonString.isEmpty() && !jsonString.equals("[]")) {
                        try {
                            List<ResourceResponseDTO> images = Arrays.asList(objectMapper.readValue(jsonString, ResourceResponseDTO[].class));
                            dto.setImages(images);
                        } catch (IOException e) {
                            dto.setImages(Collections.emptyList());
                        }
                    } else {
                        dto.setImages(Collections.emptyList());
                    }
                    return dto;
                })
                .toList();

        return new PageImpl<>(categoryDTOs, pageable, totalElements);
    }

    @Override
    @Transactional
    public Long createCategory(CategoryRequestDTO dto, List<MultipartFile> files) {
        // Lưu files sau đó lấy url tạo thành String image_urls
        StringBuilder imageurls = new StringBuilder();
        if(files!= null && !files.isEmpty())
        {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    Resource resource = fileStorageService.save(file);
                    imageurls.append(resource.getUrl()).append(",");
                }
            }
        }

        System.out.println("Image URLs: " + imageurls);

        return categoryRepository.createCategory(
                dto.getName(),
                dto.getCategoryCode(),
                dto.getDescription(),
                imageurls.toString()
        );
    }

    @Override
    public PageResponse<?> getAllCategories(CategorySearchReqDTO dto, Pageable pageable, Locale locale) throws BadRequestException {

        if (dto.getCreatedFrom() != null && dto.getCreatedTo() != null &&
                dto.getCreatedFrom().after(dto.getCreatedTo())) {
            throw new BadRequestException("common.date.range_invalid");
        }

        Page<Object[]> page = categoryRepository.searchCategories(dto, pageable);
        List<Object[]> results = page.getContent();

        if(results.isEmpty()) {
            return PageResponse.builder()
                    .data(Collections.emptyList())
                    .currentPage(page.getNumber())
                    .pageSize(page.getSize())
                    .totalElements(page.getTotalElements())
                    .totalPages(page.getTotalPages())
                    .build();
        }


        List<CategorySearchResDTO> responses = new ArrayList<>();
        for (Object[] row : results) {
            CategorySearchResDTO response = new CategorySearchResDTO();
            response.setId(((Number) row[0]).longValue());
            response.setName((String) row[1]);
            response.setCategoryCode((String) row[2]);
            response.setDescription((String) row[3]);
            response.setCreatedDate((Date) row[4]);
            response.setModifiedDate((Date) row[5]);
            responses.add(response);
        }

        Set<Long> categoryIds = responses.stream()
                .map(CategorySearchResDTO::getId)
                .collect(Collectors.toSet());

        List<Resource> images = resourceRepository.findByCategory_IdInAndStatus(categoryIds, Status.ACTIVE);

        Map<Long, List<Resource>> imageMap = images.stream()
                .collect(Collectors.groupingBy(img -> img.getCategory().getId()));

        for (CategorySearchResDTO categoryDTOs : responses) {
            List<Resource> categoryImages = imageMap.getOrDefault(categoryDTOs.getId(), Collections.emptyList());

            categoryDTOs.setImages(
                    categoryImages.stream()
                            .map(resourceMapper::toResponseDto)
                            .collect(Collectors.toList())
            );
        }

        return PageResponse.builder()
                .data(responses)
                .currentPage(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .build();
    }

    @Override
    @Transactional(rollbackFor = Throwable.class)
    public CategoryDetailResDTO updateCategory(Long id, UpdateCategoryReqDTO dto, List<MultipartFile> files, List<Long> deleteIds) {

        StringBuilder imageurls = new StringBuilder();

        if(files!= null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    Resource resource = fileStorageService.save(file);
                    imageurls.append(resource.getUrl()).append(",");
                }
            }
        }

        StringBuilder removedImageUrls = new StringBuilder();

        if(deleteIds != null && !deleteIds.isEmpty()) {
            for(Long deleteId : deleteIds) {
                if(deleteId != null) {
                    removedImageUrls.append(deleteId).append(",");
                }
            }
        }

        List<Object[]> categoryData = categoryRepository.updateCategory(id,
                                                                        dto.getName(),
                                                                        dto.getCategoryCode(),
                                                                        dto.getDescription(),
                                                                        imageurls.toString(),
                                                                        removedImageUrls.toString()
        );

        return ReflectionMapper.map(categoryData, CategoryDetailResDTO.class).get(0);
    }

    @Override
    public CategoryDetailResDTO updateCategoryWithReflection(Long id, UpdateCategoryReqDTO dto, List<MultipartFile> files, List<Long> deleteIds) {
        StringBuilder imageurls = new StringBuilder();

        if(files!= null && !files.isEmpty()) {
            for (MultipartFile file : files) {
                if (file != null && !file.isEmpty()) {
                    Resource resource = fileStorageService.save(file);
                    imageurls.append(resource.getUrl()).append(",");
                }
            }
        }

        StringBuilder removedImageUrls = new StringBuilder();

        if(deleteIds != null && !deleteIds.isEmpty()) {
            for(Long deleteId : deleteIds) {
                if(deleteId != null) {
                    removedImageUrls.append(deleteId).append(",");
                }
            }
        }

        List<Tuple> categoryData = categoryRepository.updateCategoryWithReflection(id,
                dto.getName(),
                dto.getCategoryCode(),
                dto.getDescription(),
                imageurls.toString(),
                removedImageUrls.toString()
        );

        return ReflectionMapperByName.map(categoryData, CategoryDetailResDTO.class).get(0);
    }

    @Override
    @Transactional
    public void softDelete(Long id, Locale locale) {
        categoryRepository.softDeleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public StreamingResponseBody exportCategories(String keyword, Date fromDate, Date toDate) throws BadRequestException {

//        return outputStream -> {
//
//            try (SXSSFWorkbook workbook = new SXSSFWorkbook(100)) {
//
//                Sheet sheet = workbook.createSheet("Categories");
//
//                String[] HEADERS = { "ID", "Tên", "Mã", "Mô tả", "Ngày tạo", "Ngày sửa", "Người tạo", "Người sửa" };
//                Row headerRow = sheet.createRow(0);
//                for (int col = 0; col < HEADERS.length; col++) {
//                    headerRow.createCell(col).setCellValue(HEADERS[col]);
//                }
//
//                CellStyle dateCellStyle = workbook.createCellStyle();
//                DataFormat dataFormat = workbook.createDataFormat();
//                dateCellStyle.setDataFormat(dataFormat.getFormat("dd/MM/yyyy HH:mm:ss"));
//
//                int page = 0;
//                final int BATCH_SIZE = 1000;
//                int currentRowIndex = 1;
//
//                while (true) {
//                    List<Object[]> categories = categoryRepository.searchCategoryDataWithReflection(keyword, fromDate, toDate, page, BATCH_SIZE);
//
//                    if (categories.isEmpty()) {
//                        break;
//                    }
//
//                    for (Object[] rowData : categories) {
//                        Row row = sheet.createRow(currentRowIndex++);
//
//                        for (int i = 0; i < HEADERS.length; i++) {
//                            Cell cell = row.createCell(i);
//                            Object value = rowData[i];
//
//                            if (value instanceof Date) {
//                                cell.setCellValue((Date) value);
//                                cell.setCellStyle(dateCellStyle);
//                            } else if (value != null) {
//                                cell.setCellValue(value.toString());
//                            } else {
//                                cell.setCellValue("");
//                            }
//                        }
//                    }
//
//                    page++;
//                }
//
//                workbook.write(outputStream);
//
//                workbook.close();
//                workbook.dispose();
//
//            } catch (IOException e) {
//                throw new RuntimeException("Lỗi streaming file Excel", e);
//            }
//        };
        return null;
    }
}
