package me.thanhtnt2.nrcompat.api;

public enum CompatStatus {
    NOT_INITIALIZED("not initialized yet"),
    ACTIVE("active"),
    DISABLED_BY_CONFIG("switched off in the config"),
    MISSING_MOD("a required mod is not installed"),
    DEPENDENCY_OFF("a module it depends on is off"),
    VERSION_UNSUPPORTED("target mod version is outside the supported window"),
    NATIVE_COMPAT("the original mod already ships this compat"),
    API_MISMATCH("the target mod changed, expected code was not found"),
    MIXIN_MISSING("a required mixin was not applied"),
    AUTO_DISABLED("switched off after repeated errors");

    private final String description;

    CompatStatus(String description) {
        this.description = description;
    }

    public String description() {
        return description;
    }
}
