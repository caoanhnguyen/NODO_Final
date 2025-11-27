package com.example.nodo_final.utils;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.security.Timestamp;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class DataUtils {

    private static final ObjectMapper objectMapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    /**
     * 1. Ép kiểu sang Long an toàn
         */
    public static Long safeToLong(Object obj) {
        if (obj == null) return 0L;
        if (obj instanceof Number) {
            return ((Number) obj).longValue();
        }
        try {
            return Long.parseLong(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 2. Ép kiểu sang Double an toàn
     */
    public static Double safeToDouble(Object obj) {
        if (obj == null) return 0.0;
        if (obj instanceof Number) {
            return ((Number) obj).doubleValue();
        }
        try {
            return Double.parseDouble(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 3. Ép kiểu sang Integer an toàn
     */
    public static Integer safeToInt(Object obj) {
        if (obj == null) return 0;
        if (obj instanceof Number) {
            return ((Number) obj).intValue();
        }
        try {
            return Integer.parseInt(obj.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * 4. Ép kiểu sang String an toàn (Chặn null pointer)
     */
    public static String safeToString(Object obj) {
        if (obj == null) return "";
        return obj.toString().trim();
    }

    /**
     * 5. Ép kiểu sang Boolean an toàn
     * DB thường trả về: 1/0, "true"/"false"
     */
    public static Boolean safeToBoolean(Object obj) {
        if (obj == null) return false;
        if (obj instanceof Boolean) return (Boolean) obj;
        if (obj instanceof Number) return ((Number) obj).intValue() == 1;
        if (obj instanceof String) return Boolean.parseBoolean((String) obj);
        return false;
    }

    /**
     * 6. Ép kiểu sang Date an toàn
     * Xử lý java.sql.Timestamp và java.util.Date
     */
    public static Date safeToDate(Object obj) {
        if (obj == null) return null;
        if (obj instanceof Date) {
            return (Date) obj;
        }
        if (obj instanceof Timestamp) {
            return ((Timestamp) obj).getTimestamp();
        }
        return null;
    }

    public static LocalDate safeToLocalDate(Object obj) {
        if (obj == null) return null;
        if (obj instanceof LocalDate) {
            return (LocalDate) obj;
        }
        if (obj instanceof Timestamp) {
            return LocalDate.ofInstant(((Timestamp) obj).getTimestamp().toInstant(), java.time.ZoneId.systemDefault());
        }
        return null;
    }

    /**
     * 7. HÀM ĐẶC BIỆT: Parse JSON String sang List Object
     * @param jsonStr: Chuỗi JSON từ DB (ví dụ: '[{"url":"a.jpg"}]')
     * @param elementClass: Class của đối tượng bên trong List (ví dụ: ResourceResponseDTO.class)
     */
    public static <T> List<T> safeToList(Object jsonStr, Class<T> elementClass) {
        if (jsonStr == null) return Collections.emptyList();

        String json = jsonStr.toString().trim();
        if (json.isEmpty() || json.equals("[]") || json.equals("[null]")) return Collections.emptyList();

        try {
            return objectMapper.readValue(
                    json,
                    objectMapper.getTypeFactory().constructCollectionType(List.class, elementClass)
            );
        } catch (Exception e) {
            System.err.println("DataUtils Error - Không parse được JSON: " + json + " -> Lỗi: " + e.getMessage());
            return Collections.emptyList();
        }
    }
}
