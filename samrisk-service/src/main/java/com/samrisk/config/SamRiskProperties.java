package com.samrisk.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import com.samrisk.api.ScoringMode;

@ConfigurationProperties(prefix = "samrisk")
public class SamRiskProperties {

    private boolean enabled = true;
    private Api api = new Api();
    private Scoring scoring = new Scoring();
    private Formula formula = new Formula();
    private Lms lms = new Lms();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Api getApi() {
        return api;
    }

    public void setApi(Api api) {
        this.api = api;
    }

    public Scoring getScoring() {
        return scoring;
    }

    public void setScoring(Scoring scoring) {
        this.scoring = scoring;
    }

    public Formula getFormula() {
        return formula;
    }

    public void setFormula(Formula formula) {
        this.formula = formula;
    }

    public Lms getLms() {
        return lms;
    }

    public void setLms(Lms lms) {
        this.lms = lms;
    }

    public static class Api {
        private boolean enabled = true;
        private String basePath = "/lms/v2/risk";

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public String getBasePath() {
            return basePath;
        }

        public void setBasePath(String basePath) {
            this.basePath = basePath;
        }
    }

    public static class Scoring {
        private ScoringMode mode = ScoringMode.FORMULA;
        private boolean mlEnabled = false;
        private String baseUrl = "http://127.0.0.1:8765";
        private Hybrid hybrid = new Hybrid();

        public ScoringMode getMode() {
            return mode;
        }

        public void setMode(ScoringMode mode) {
            this.mode = mode;
        }

        @Deprecated
        public boolean isEnabled() {
            return mlEnabled;
        }

        @Deprecated
        public void setEnabled(boolean enabled) {
            this.mlEnabled = enabled;
        }

        public boolean isMlEnabled() {
            return mlEnabled;
        }

        public void setMlEnabled(boolean mlEnabled) {
            this.mlEnabled = mlEnabled;
        }

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public Hybrid getHybrid() {
            return hybrid;
        }

        public void setHybrid(Hybrid hybrid) {
            this.hybrid = hybrid;
        }
    }

    public static class Hybrid {
        private double mlWeight = 0.4;
        private double formulaWeight = 0.6;

        public double getMlWeight() {
            return mlWeight;
        }

        public void setMlWeight(double mlWeight) {
            this.mlWeight = mlWeight;
        }

        public double getFormulaWeight() {
            return formulaWeight;
        }

        public void setFormulaWeight(double formulaWeight) {
            this.formulaWeight = formulaWeight;
        }
    }

    public static class Formula {
        private boolean enabled = true;
        private List<ParameterRule> parameters = defaultParameters();

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public List<ParameterRule> getParameters() {
            return parameters;
        }

        public void setParameters(List<ParameterRule> parameters) {
            this.parameters = parameters;
        }

        private static List<ParameterRule> defaultParameters() {
            List<ParameterRule> rules = new ArrayList<>();
            rules.add(ParameterRule.annualIncomeDefault());
            rules.add(ParameterRule.debtToIncomeDefault());
            rules.add(ParameterRule.creditMonthsDefault());
            rules.add(ParameterRule.delinquenciesDefault());
            rules.add(ParameterRule.employmentYearsDefault());
            return rules;
        }
    }

    public static class ParameterRule {
        private String feature;
        private double weight = 0.2;
        private List<Band> bands = new ArrayList<>();

        public String getFeature() {
            return feature;
        }

        public void setFeature(String feature) {
            this.feature = feature;
        }

        public double getWeight() {
            return weight;
        }

        public void setWeight(double weight) {
            this.weight = weight;
        }

        public List<Band> getBands() {
            return bands;
        }

        public void setBands(List<Band> bands) {
            this.bands = bands;
        }

        static ParameterRule annualIncomeDefault() {
            ParameterRule r = new ParameterRule();
            r.setFeature("annualIncome");
            r.setWeight(0.20);
            r.setBands(List.of(
                    band(25_000, 88),
                    band(50_000, 58),
                    band(100_000, 35),
                    band(Double.MAX_VALUE, 18)));
            return r;
        }

        static ParameterRule debtToIncomeDefault() {
            ParameterRule r = new ParameterRule();
            r.setFeature("debtToIncome");
            r.setWeight(0.25);
            r.setBands(List.of(
                    band(0.30, 15),
                    band(0.45, 42),
                    band(0.60, 68),
                    band(Double.MAX_VALUE, 90)));
            return r;
        }

        static ParameterRule creditMonthsDefault() {
            ParameterRule r = new ParameterRule();
            r.setFeature("creditMonths");
            r.setWeight(0.15);
            r.setBands(List.of(
                    band(12, 82),
                    band(36, 55),
                    band(72, 32),
                    band(Double.MAX_VALUE, 15)));
            return r;
        }

        static ParameterRule delinquenciesDefault() {
            ParameterRule r = new ParameterRule();
            r.setFeature("numDelinquencies24m");
            r.setWeight(0.25);
            r.setBands(List.of(
                    band(0, 10),
                    band(1, 45),
                    band(2, 72),
                    band(Double.MAX_VALUE, 95)));
            return r;
        }

        static ParameterRule employmentYearsDefault() {
            ParameterRule r = new ParameterRule();
            r.setFeature("employmentYears");
            r.setWeight(0.15);
            r.setBands(List.of(
                    band(1, 85),
                    band(3, 52),
                    band(5, 30),
                    band(Double.MAX_VALUE, 12)));
            return r;
        }

        private static Band band(double maxValue, double riskPoints) {
            Band b = new Band();
            b.setMaxValue(maxValue);
            b.setRiskPoints(riskPoints);
            return b;
        }
    }

    public static class Band {
        private double maxValue;
        private double riskPoints;

        public double getMaxValue() {
            return maxValue;
        }

        public void setMaxValue(double maxValue) {
            this.maxValue = maxValue;
        }

        public double getRiskPoints() {
            return riskPoints;
        }

        public void setRiskPoints(double riskPoints) {
            this.riskPoints = riskPoints;
        }
    }

    public static class Lms {
        private String customersTable = "customers";
        private String customerIdColumn = "customer_id";
        private String annualIncomeColumn = "annual_income";

        public String getCustomersTable() {
            return customersTable;
        }

        public void setCustomersTable(String customersTable) {
            this.customersTable = customersTable;
        }

        public String getCustomerIdColumn() {
            return customerIdColumn;
        }

        public void setCustomerIdColumn(String customerIdColumn) {
            this.customerIdColumn = customerIdColumn;
        }

        public String getAnnualIncomeColumn() {
            return annualIncomeColumn;
        }

        public void setAnnualIncomeColumn(String annualIncomeColumn) {
            this.annualIncomeColumn = annualIncomeColumn;
        }
    }
}
