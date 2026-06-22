package pl.tomaszko.s02e04.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Hub hub = new Hub();
    private Llm llm = new Llm();
    private String systemPrompt;

    public Hub getHub() {
        return hub;
    }

    public void setHub(Hub hub) {
        this.hub = hub;
    }

    public Llm getLlm() {
        return llm;
    }

    public void setLlm(Llm llm) {
        this.llm = llm;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public static class Hub {
        private String apiKey;
        private String zmailUrl;
        private String verifyUrl;
        private int verificationLimit = 10;
        private int explorationRefetchLimit = 10;
        private String listAction = "list";

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getZmailUrl() {
            return zmailUrl;
        }

        public void setZmailUrl(String zmailUrl) {
            this.zmailUrl = zmailUrl;
        }

        public String getVerifyUrl() {
            return verifyUrl;
        }

        public void setVerifyUrl(String verifyUrl) {
            this.verifyUrl = verifyUrl;
        }

        public int getVerificationLimit() {
            return verificationLimit;
        }

        public void setVerificationLimit(int verificationLimit) {
            this.verificationLimit = verificationLimit;
        }

        public int getExplorationRefetchLimit() {
            return explorationRefetchLimit;
        }

        public void setExplorationRefetchLimit(int explorationRefetchLimit) {
            this.explorationRefetchLimit = explorationRefetchLimit;
        }

        public String getListAction() {
            return listAction;
        }

        public void setListAction(String listAction) {
            this.listAction = listAction;
        }
    }

    public static class Llm {
        private String model;

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }
    }
}
