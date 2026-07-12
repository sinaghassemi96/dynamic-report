package com.sinasys.core.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the dynamic-report library, under the {@code dynamic-report} prefix.
 */
@ConfigurationProperties(prefix = "dynamic-report")
public class DynamicReportProperties {

    private final Export export = new Export();
    private final Web web = new Web();
    private final Websocket websocket = new Websocket();

    public Export getExport() {
        return export;
    }

    public Web getWeb() {
        return web;
    }

    public Websocket getWebsocket() {
        return websocket;
    }

    /** CSV export settings. */
    public static class Export {
        /** Directory the generated CSV files are written to. */
        private String directory = "exports";

        public String getDirectory() {
            return directory;
        }

        public void setDirectory(String directory) {
            this.directory = directory;
        }
    }

    /** REST endpoint settings. */
    public static class Web {
        /** Whether to expose the /report, /metadata and /report/export controllers. */
        private boolean enabled = true;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }

    /** STOMP websocket progress-push settings (opt-in). */
    public static class Websocket {
        /** Whether to push export progress over a STOMP websocket. Off by default. */
        private boolean enabled = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }
    }
}
