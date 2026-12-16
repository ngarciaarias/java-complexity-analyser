package com.example.analyzer.config;

//Controls thresholds and scoring weights used during analysis
public class AnalysisConfig {

    private int loopHeavyThreshold = 3;

    private int branchHeavyThreshold = 5;

    private int nestingDeepThreshold = 4;

    private double extractionComplexityThreshold = 0.4;
    private double extractionParentReductionRatio = 0.2;

    //Scoring caps
    private double ccCap = 20.0;
    private double depthCap = 6.0;
    private double locCap = 100.0;

    //Scoring weights
    private double ccWeight = 0.5;
    private double depthWeight = 0.3;
    private double locWeight = 0.2;

    //Class score weights
    private double classMaxWeight = 0.6;
    private double classAvgWeight = 0.4;

    //Path estimation cap
    private long pathCap = 1_000_000L;

    public AnalysisConfig() {}

    // Builder-style fluent setters

    public AnalysisConfig withLoopHeavyThreshold(int threshold) {
        this.loopHeavyThreshold = threshold;
        return this;
    }

    public AnalysisConfig withBranchHeavyThreshold(int threshold) {
        this.branchHeavyThreshold = threshold;
        return this;
    }

    public AnalysisConfig withNestingDeepThreshold(int threshold) {
        this.nestingDeepThreshold = threshold;
        return this;
    }

    public AnalysisConfig withExtractionComplexityThreshold(double threshold) {
        this.extractionComplexityThreshold = threshold;
        return this;
    }

    public AnalysisConfig withExtractionParentReductionRatio(double ratio) {
        this.extractionParentReductionRatio = ratio;
        return this;
    }

    public AnalysisConfig withCcCap(double cap) {
        this.ccCap = cap;
        return this;
    }

    public AnalysisConfig withDepthCap(double cap) {
        this.depthCap = cap;
        return this;
    }

    public AnalysisConfig withLocCap(double cap) {
        this.locCap = cap;
        return this;
    }

    public AnalysisConfig withScoringWeights(double ccWeight, double depthWeight, double locWeight) {
        if (Math.abs(ccWeight + depthWeight + locWeight - 1.0) > 0.001) {
            throw new IllegalArgumentException("Scoring weights must sum to 1.0");
        }
        this.ccWeight = ccWeight;
        this.depthWeight = depthWeight;
        this.locWeight = locWeight;
        return this;
    }

    public AnalysisConfig withClassScoreWeights(double maxWeight, double avgWeight) {
        if (Math.abs(maxWeight + avgWeight - 1.0) > 0.001) {
            throw new IllegalArgumentException("Class score weights must sum to 1.0");
        }
        this.classMaxWeight = maxWeight;
        this.classAvgWeight = avgWeight;
        return this;
    }

    public AnalysisConfig withPathCap(long pathCap) {
        this.pathCap = pathCap;
        return this;
    }

    //getters

    public int getLoopHeavyThreshold() { return loopHeavyThreshold; }

    public int getBranchHeavyThreshold() { return branchHeavyThreshold; }

    public int getNestingDeepThreshold() { return nestingDeepThreshold; }

    public double getExtractionComplexityThreshold() { return extractionComplexityThreshold; }

    public double getExtractionParentReductionRatio() { return extractionParentReductionRatio; }

    public double getCcCap() { return ccCap; }

    public double getDepthCap() { return depthCap; }

    public double getLocCap() { return locCap; }

    public double getCcWeight() { return ccWeight; }

    public double getDepthWeight() { return depthWeight; }

    public double getLocWeight() { return locWeight; }

    public double getClassMaxWeight() { return classMaxWeight; }

    public double getClassAvgWeight() { return classAvgWeight; }

    public long getPathCap() { return pathCap; }
}
