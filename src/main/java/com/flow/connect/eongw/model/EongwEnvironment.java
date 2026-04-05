package com.flow.connect.eongw.model;

/**
 * Represents EONGW environment options.
 */
public enum EongwEnvironment {
    ACCEPTANCE("acc"),
    PRODUCTION("prod");
    
    private final String value;
    
    EongwEnvironment(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
}
