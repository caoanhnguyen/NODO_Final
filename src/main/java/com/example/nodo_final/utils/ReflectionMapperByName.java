package com.example.nodo_final.utils;

import com.example.nodo_final.dto.response.ResourceResponseDTO;
import jakarta.persistence.Tuple;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ReflectionMapperByName {

    public static <T> List<T> map(List<Tuple> rows, Class<T> clazz) {
        List<T> result = new ArrayList<>();
        if (rows == null || rows.isEmpty()) return result;

        try {
            // Lấy danh sách các field trong DTO
            Field[] fields = clazz.getDeclaredFields();

            for (Tuple row : rows) {
                T dto = clazz.getDeclaredConstructor().newInstance();

                for (Field field : fields) {
                    field.setAccessible(true);
                    String fieldName = field.getName(); // Lấy tên biến (VD: categoryCode)
                    Object value = null;

                    try {
                        // --- MAGIC STEP: Lấy giá trị theo TÊN ---
                        // Nếu SQL không có cột này -> Ném lỗi IllegalArgument -> Catch bên dưới
                        value = row.get(fieldName);
                    } catch (IllegalArgumentException e) {
                        // SQL không select cột này thì bỏ qua, đi tiếp field khác
                        continue;
                    }

                    // --- ÉP KIỂU AN TOÀN (Dùng DataUtils) ---
                    Class<?> type = field.getType();

                    if (type.equals(Long.class) || type.equals(long.class)) {
                        field.set(dto, DataUtils.safeToLong(value));
                    }
                    else if (type.equals(String.class)) {
                        field.set(dto, DataUtils.safeToString(value));
                    }
                    else if (type.equals(Integer.class) || type.equals(int.class)) {
                        field.set(dto, DataUtils.safeToInt(value));
                    }
                    else if (type.equals(Double.class) || type.equals(double.class)) {
                        field.set(dto, DataUtils.safeToDouble(value));
                    }
                    else if (type.equals(Boolean.class) || type.equals(boolean.class)) {
                        field.set(dto, DataUtils.safeToBoolean(value));
                    }
                    else if (type.equals(LocalDate.class)) {
                        field.set(dto, DataUtils.safeToLocalDate(value));
                    }
                    // --- XỬ LÝ LIST ẢNH ---
                    else if (type.equals(List.class)) {
                        // 1. Lấy thông tin Generic của biến (cái nằm trong dấu <...>)
                        // Ví dụ: private List<ImageResponseDTO> images; -> Lấy được ImageResponseDTO
                        Type genericType = field.getGenericType();

                        // Kiểm tra xem nó có đúng là loại có tham số không (ParameterizedType)
                        if (genericType instanceof ParameterizedType) {
                            ParameterizedType pt = (ParameterizedType) genericType;

                            // 2. Lấy tham số đầu tiên trong dấu <> (Vì List chỉ có 1 tham số T)
                            // getActualTypeArguments()[0] sẽ trả về Class<?> của phần tử trong List
                            Class<?> listElementType = (Class<?>) pt.getActualTypeArguments()[0];

                            // 3. Gọi DataUtils truyền cái Class động này vào
                            // Lúc này safeToList sẽ biết cần parse JSON thành list của loại nào
                            field.set(dto, DataUtils.safeToList(value, listElementType));
                        } else {
                            // Trường hợp bro khai báo List trọc (List images;) không có <T>
                            // Thì không biết map vào đâu -> Bỏ qua hoặc log cảnh báo
                            System.err.println("Cảnh báo: Field '" + fieldName + "' là List nhưng thiếu Generic Type (<T>). Không thể map dữ liệu.");
                        }
                    }
                    // Các kiểu khác gán thẳng
                    else {
                        if (value != null) field.set(dto, value);
                    }
                }
                result.add(dto);
            }
        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Lỗi Mapping Tuple: " + e.getMessage());
        }

        return result;
    }
}
