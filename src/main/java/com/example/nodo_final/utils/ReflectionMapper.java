package com.example.nodo_final.utils;

import com.example.nodo_final.dto.response.ResourceResponseDTO;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class ReflectionMapper {

    public static <T> List<T> map(List<Object[]> rows, Class<T> clazz) {
        List<T> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) return result;

        try {
            // 1. Lấy danh sách tất cả các biến (fields) được khai báo trong DTO
            Field[] fields = clazz.getDeclaredFields();

            // 2. Duyệt qua từng dòng dữ liệu thô
            for (Object[] row : rows) {
                // Tạo một object DTO mới (giống toán tử new)
                T dto = clazz.getDeclaredConstructor().newInstance();

                // 3. Duyệt qua từng cột dữ liệu trong dòng đó
                for (int i = 0; i < row.length; i++) {
                    // Nếu số lượng cột DB trả về nhiều hơn số biến trong DTO thì dừng
                    if (i >= fields.length) break;

                    Field field = fields[i];
                    field.setAccessible(true); // Cho phép ghi vào biến private
                    Object value = row[i];     // Giá trị tại cột i
                    Class<?> fieldType = field.getType(); // Kiểu dữ liệu của biến (Long, String...)

                    // 4. Dùng DataUtils để ép kiểu an toàn
                    if (fieldType.equals(Long.class)) {
                        field.set(dto, DataUtils.safeToLong(value));
                    }
                    else if (fieldType.equals(String.class)) {
                        field.set(dto, DataUtils.safeToString(value));
                    }
                    else if (fieldType.equals(Double.class)) {
                        field.set(dto, DataUtils.safeToDouble(value));
                    }
                    else if (fieldType.equals(Integer.class)) {
                        field.set(dto, DataUtils.safeToInt(value));
                    }
                    else if (fieldType.equals(Date.class)) {
                        field.set(dto, DataUtils.safeToDate(value));
                    }
                    else if (fieldType.equals(Boolean.class)) {
                        field.set(dto, DataUtils.safeToBoolean(value));
                    }
                    // --- XỬ LÝ ĐẶC BIỆT CHO LIST ẢNH ---
                    else if (fieldType.equals(List.class)) {
                        // Nếu tên biến là "images", ta hiểu ngầm nó chứa ImageResponseDTO
                        if (field.getName().equals("images")) {
                            field.set(dto, DataUtils.safeToList(value, ResourceResponseDTO.class));
                        }
                        // Nếu sau này có List khác, thêm else if vào đây
                    }
                    // Các kiểu khác nếu không biết thì gán thẳng (có thể null)
                    else {
                        if (value != null) field.set(dto, value);
                    }
                }
                result.add(dto);
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi Reflection Mapper: " + e.getMessage());
        }

        return result;
    }
}
