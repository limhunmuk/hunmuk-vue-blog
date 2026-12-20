package home.hmvueblog.domain.common.enums;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

public enum StatusCode {

    ACTIVE("A", "정상"),
    DELETED("D", "삭제"),
    HIDDEN("H", "숨김");

    private final String code;
    private final String label;

    StatusCode(String code, String label) {
        this.code = code;
        this.label = label;
    }

    public String getCode() { return code; }
    public String getLabel() { return label; }

    public static StatusCode fromCode(String code) {
        for (StatusCode status : values()) {
            if (status.code.equals(code)) return status;
        }
        throw new IllegalArgumentException("유효하지 않은 코드 값: " + code);
    }

    @Converter(autoApply = false) // 필요 시 true
    public static class ConverterImpl implements AttributeConverter<StatusCode, String> {

        @Override
        public String convertToDatabaseColumn(StatusCode attribute) {
            return attribute != null ? attribute.getCode() : null;
        }

        @Override
        public StatusCode convertToEntityAttribute(String dbData) {
            if (dbData == null || dbData.isBlank()) {
                return null;
            }
            // 변환기 없이 저장된 예전 데이터는 순번("0","1","2")으로 들어가 있음 → 순번으로도 읽어줌
            if (dbData.chars().allMatch(Character::isDigit)) {
                int ordinal = Integer.parseInt(dbData);
                return ordinal < values().length ? values()[ordinal] : null;
            }
            return StatusCode.fromCode(dbData);
        }
    }
}