package jp.satoclinic.backend.appointment;

public enum AppointmentType {
    INTERNAL_MEDICINE("内科診療（一般／生活習慣病／消化器系／呼吸器系）"),
    CHECKUP_AND_TESTS("健康診断・各種検査"),
    SMOKING_CESSATION("禁煙外来"),
    VACCINATION("予防接種");

    private final String label;

    AppointmentType(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }
}
